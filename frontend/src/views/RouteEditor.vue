<script setup lang="ts">
/**
 * P-12 自建路线草稿页（SHOULD）
 * 数据：POST /me/routes/drafts 保存、PUT /me/routes/drafts/{id} 修改、
 *      GET /me/routes/drafts/{id} 回填、POST .../submit 提交审核
 * 约束：成员只能从已上线点位中选择；有效成员 ≥2 才允许提交发布；
 *       保存草稿不校验成员数；已下架成员需先移除才能保存。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  ArrowUp,
  Info,
  Loader2,
  MapPin,
  Plus,
  Save,
  Search,
  Trash2,
} from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import {
  createRouteDraft,
  fetchRouteDraftDetail,
  submitRouteDraft,
  updateRouteDraft,
} from '@/api/routes'
import { fetchLocations } from '@/api/locations'
import { fetchWorks } from '@/api/works'
import { ApiError } from '@/api/http'
import { showToast } from '@/composables/useToast'
import type { LocationBrief, RouteStatus, WorkSummary } from '@/types'

const NAME_MAX = 128
const SUMMARY_MAX = 500
const NOTE_MAX = 255
const MIN_STOPS = 2
const MAX_STOPS = 20

interface EditorStop {
  key: number
  locationId: number
  name: string
  note: string
  offline: boolean
}

const route = useRoute()
const router = useRouter()

const editingId = ref<number | null>(null)
const draftStatus = ref<RouteStatus | null>(null)
const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const submitting = ref(false)

const form = reactive({
  name: '',
  workId: null as number | null,
  summary: '',
})
const stops = ref<EditorStop[]>([])
const errors = reactive({ name: '', workId: '', stops: '' })

const works = ref<WorkSummary[]>([])
const keyword = ref('')
const searching = ref(false)
const candidates = ref<LocationBrief[]>([])
const showCandidates = ref(false)

let seq = 0
const readOnly = computed(() => draftStatus.value !== null && draftStatus.value !== 0)
const hasOfflineStop = computed(() => stops.value.some((stop) => stop.offline))
const addedIds = computed(() => new Set(stops.value.map((stop) => stop.locationId)))

async function loadWorks() {
  try {
    const result = await fetchWorks({ page: 1, size: 50 })
    works.value = result.list
  } catch {
    showToast('作品列表加载失败，可稍后重试', 'error')
  }
}

/** 搜索已上线点位（后端列表接口只返回上线点位） */
async function searchLocations() {
  searching.value = true
  showCandidates.value = true
  try {
    const result = await fetchLocations({ keyword: keyword.value.trim() || undefined, page: 1, size: 8 })
    candidates.value = result.list
  } catch (error) {
    candidates.value = []
    showToast(error instanceof Error ? error.message : '点位搜索失败', 'error')
  } finally {
    searching.value = false
  }
}

function addStop(location: LocationBrief) {
  if (addedIds.value.has(location.id)) {
    showToast('该点位已在路线中', 'info')
    return
  }
  if (stops.value.length >= MAX_STOPS) {
    showToast(`一条路线最多 ${MAX_STOPS} 个站点`, 'error')
    return
  }
  stops.value = [
    ...stops.value,
    { key: ++seq, locationId: location.id, name: location.name, note: '', offline: false },
  ]
  errors.stops = ''
}

function removeStop(key: number) {
  stops.value = stops.value.filter((stop) => stop.key !== key)
}

function moveStop(index: number, delta: number) {
  const target = index + delta
  if (target < 0 || target >= stops.value.length) return
  const next = [...stops.value]
  const [item] = next.splice(index, 1)
  next.splice(target, 0, item)
  stops.value = next
}

function validate(strict: boolean): boolean {
  errors.name = ''
  errors.workId = ''
  errors.stops = ''

  if (!form.name.trim()) errors.name = '请填写路线名称'
  else if (form.name.trim().length > NAME_MAX) errors.name = `路线名称不能超过 ${NAME_MAX} 字`

  if (form.workId == null) errors.workId = '请选择所属作品'

  if (!stops.value.length) errors.stops = '请至少添加 1 个成员点位'
  else if (hasOfflineStop.value) errors.stops = '请先移除已下架的点位'
  else if (strict && stops.value.length < MIN_STOPS) {
    errors.stops = `提交审核至少需要 ${MIN_STOPS} 个有效成员点位`
  }

  return !errors.name && !errors.workId && !errors.stops
}

function buildPayload() {
  return {
    name: form.name.trim(),
    workId: form.workId as number,
    summary: form.summary.trim() || undefined,
    stops: stops.value.map((stop, index) => ({
      locationId: stop.locationId,
      order: index + 1,
      note: stop.note.trim() || undefined,
    })),
  }
}

/** 保存草稿：新建后把地址切到编辑态，后续保存走 PUT */
async function saveDraft(): Promise<boolean> {
  if (!validate(false)) {
    showToast('请先补全必填内容', 'error')
    return false
  }
  saving.value = true
  try {
    if (editingId.value == null) {
      const created = await createRouteDraft(buildPayload())
      editingId.value = created.id
      draftStatus.value = created.status
      void router.replace(`/routes/${created.id}/edit`)
      showToast('草稿已保存，可继续编辑', 'success')
    } else {
      await updateRouteDraft(editingId.value, buildPayload())
      showToast('草稿已更新', 'success')
    }
    return true
  } catch (error) {
    showToast(error instanceof Error ? error.message : '草稿保存失败', 'error')
    return false
  } finally {
    saving.value = false
  }
}

/** 提交审核：先落库，再提交；有效成员不足 2 时由前端与后端双重拦截 */
async function submitForReview() {
  if (readOnly.value || submitting.value) return
  if (!validate(true)) {
    showToast('请先补全必填内容', 'error')
    return
  }
  submitting.value = true
  try {
    let id = editingId.value
    if (id == null) {
      const created = await createRouteDraft(buildPayload())
      id = created.id
      editingId.value = id
      draftStatus.value = created.status
    } else {
      await updateRouteDraft(id, buildPayload())
    }
    await submitRouteDraft(id)
    showToast('已提交审核，可在我的主页查看进度', 'success')
    await router.push({ path: '/profile', query: { tab: 'routes' } })
  } catch (error) {
    showToast(error instanceof Error ? error.message : '提交失败，请稍后重试', 'error')
  } finally {
    submitting.value = false
  }
}

async function loadDraft(id: number) {
  loading.value = true
  loadError.value = ''
  try {
    const draft = await fetchRouteDraftDetail(id)
    editingId.value = draft.id
    draftStatus.value = draft.status
    form.name = draft.name
    form.workId = draft.workId
    form.summary = draft.summary ?? ''
    stops.value = draft.stops.map((stop) => ({
      key: ++seq,
      locationId: stop.locationId,
      name: stop.name ?? '点位已下架',
      note: stop.note ?? '',
      offline: Boolean(stop.offline),
    }))
  } catch (error) {
    loadError.value = error instanceof ApiError ? error.message : '草稿加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  void loadWorks()
  const id = Number(route.params.id)
  if (Number.isFinite(id) && id > 0) await loadDraft(id)
})
</script>

<template>
  <PageLayout back-to="/routes" :show-tabbar="false">
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在打开草稿…
    </div>

    <EmptyState v-else-if="loadError" title="草稿加载失败" :description="loadError">
      <RouterLink
        to="/profile?tab=routes"
        class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        返回我的路线
      </RouterLink>
    </EmptyState>

    <template v-else>
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[12px] tracking-[0.18em] text-[#8C5E38] uppercase">Draft route</p>
          <h1 class="font-display mt-1 text-[24px] leading-tight text-[#2C2620]">
            {{ editingId ? '编辑路线草稿' : '编排一条新的探访路线' }}
          </h1>
          <p class="mt-1.5 text-[13px] text-[#7C746A]">
            按阅读顺序挑选已上线点位，逐站补充备注；有效成员不少于 2 个即可提交审核。
          </p>
        </div>
        <RouterLink
          to="/profile?tab=routes"
          class="rounded-full border border-[#D9D0BE] px-4 py-1.5 text-[12px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
        >
          我的路线
        </RouterLink>
      </header>

      <!-- 非草稿状态提示 -->
      <p
        v-if="readOnly"
        class="mt-4 flex items-start gap-2 rounded-xl border border-[#E0C6A8] bg-[#F7EEDF] px-4 py-3 text-[12px] leading-5 text-[#8C5E38]"
      >
        <Info class="mt-0.5 h-4 w-4 shrink-0" />
        该路线已不在草稿状态（待审核 / 已发布 / 已拒绝 / 已撤回），仅可查看，无法继续编辑。
      </p>

      <div class="mt-4 grid gap-4 lg:grid-cols-[minmax(0,1fr)_360px]">
        <!-- 左：基本信息 + 成员编辑 -->
        <div class="space-y-4">
          <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
            <h2 class="font-display text-[15px] text-[#2C2620]">基本信息</h2>

            <label class="mt-3 block text-[12px] text-[#5A625F]">
              路线名称 <i class="text-[#8F3626] not-italic">*</i>
              <input
                v-model="form.name"
                type="text"
                :maxlength="NAME_MAX"
                :disabled="readOnly"
                placeholder="例如：边城水岸三站"
                class="mt-1 w-full rounded-xl border bg-[#FDFBF6] px-3 py-2 text-[13px] text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E] disabled:opacity-60"
                :class="errors.name ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
              />
            </label>
            <p v-if="errors.name" class="mt-1 text-[12px] text-[#8F3626]">{{ errors.name }}</p>

            <label class="mt-3 block text-[12px] text-[#5A625F]">
              所属作品 <i class="text-[#8F3626] not-italic">*</i>
              <select
                v-model="form.workId"
                :disabled="readOnly"
                class="mt-1 w-full cursor-pointer rounded-xl border bg-[#FDFBF6] px-3 py-2 text-[13px] text-[#3B342C] outline-none transition-colors focus:border-[#3C4F4E] disabled:opacity-60"
                :class="errors.workId ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
              >
                <option :value="null" disabled>请选择关联作品</option>
                <option v-for="work in works" :key="work.id" :value="work.id">
                  《{{ work.title }}》{{ work.author ? ` · ${work.author}` : '' }}
                </option>
              </select>
            </label>
            <p v-if="errors.workId" class="mt-1 text-[12px] text-[#8F3626]">{{ errors.workId }}</p>

            <div class="mt-3 flex items-baseline justify-between">
              <span class="text-[12px] text-[#5A625F]">背景介绍</span>
              <span class="text-[11px] text-[#9AA29C]">{{ form.summary.length }} / {{ SUMMARY_MAX }}</span>
            </div>
            <textarea
              v-model="form.summary"
              :maxlength="SUMMARY_MAX"
              rows="3"
              :disabled="readOnly"
              placeholder="选填：这条走线为什么这样安排，适合什么时间走。"
              class="mt-1 w-full resize-y rounded-xl border border-[#D9D0BE] bg-[#FDFBF6] px-3 py-2.5 text-[13px] leading-6 text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E] disabled:opacity-60"
            ></textarea>
          </section>

          <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
            <div class="flex flex-wrap items-baseline justify-between gap-2">
              <h2 class="font-display text-[15px] text-[#2C2620]">
                成员点位 <i class="text-[12px] text-[#8F3626] not-italic">*</i>
              </h2>
              <span class="text-[11px]" :class="stops.length < MIN_STOPS ? 'text-[#8C5E38]' : 'text-[#9AA29C]'">
                已选 {{ stops.length }} 个 · 提交需 ≥{{ MIN_STOPS }} 个
              </span>
            </div>

            <ol v-if="stops.length" class="mt-3 space-y-2">
              <li
                v-for="(stop, index) in stops"
                :key="stop.key"
                class="rounded-xl border px-3 py-2.5"
                :class="stop.offline ? 'border-[#E3C4BC] bg-[#F8ECE8]' : 'border-[#E4DCCB] bg-[#F8F4EC]'"
              >
                <div class="flex flex-wrap items-center gap-2">
                  <span
                    class="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#3C4F4E] text-[11px] text-[#F8F4EC]"
                  >
                    {{ index + 1 }}
                  </span>
                  <span class="text-[13px] text-[#2C2620]">{{ stop.name }}</span>
                  <span
                    v-if="stop.offline"
                    class="rounded-[2px] bg-[#8F3626]/10 px-1.5 py-0.5 text-[11px] text-[#8F3626]"
                  >
                    已下架，请移除
                  </span>

                  <div v-if="!readOnly" class="ml-auto flex items-center gap-1">
                    <button
                      class="flex h-6 w-6 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#FBF8F1] text-[#5A625F] transition-colors enabled:hover:border-[#3C4F4E] disabled:cursor-not-allowed disabled:opacity-40"
                      :disabled="index === 0"
                      aria-label="上移"
                      @click="moveStop(index, -1)"
                    >
                      <ArrowUp class="h-3 w-3" />
                    </button>
                    <button
                      class="flex h-6 w-6 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#FBF8F1] text-[#5A625F] transition-colors enabled:hover:border-[#3C4F4E] disabled:cursor-not-allowed disabled:opacity-40"
                      :disabled="index === stops.length - 1"
                      aria-label="下移"
                      @click="moveStop(index, 1)"
                    >
                      <ArrowDown class="h-3 w-3" />
                    </button>
                    <button
                      class="flex h-6 w-6 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#FBF8F1] text-[#8F3626] transition-colors hover:border-[#8F3626]"
                      aria-label="移除"
                      @click="removeStop(stop.key)"
                    >
                      <Trash2 class="h-3 w-3" />
                    </button>
                  </div>
                </div>

                <input
                  v-model="stop.note"
                  type="text"
                  :maxlength="NOTE_MAX"
                  :disabled="readOnly"
                  placeholder="本站备注（选填），例如：建议上午前往"
                  class="mt-2 w-full rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2.5 py-1.5 text-[12px] text-[#3B342C] outline-none placeholder:text-[#B6AE9F] focus:border-[#3C4F4E] disabled:opacity-60"
                />
              </li>
            </ol>

            <p v-else class="mt-3 rounded-xl border border-dashed border-[#D9D0BE] px-4 py-6 text-center text-[12px] text-[#9AA29C]">
              还没有成员点位，从右侧搜索并添加已上线的点位。
            </p>
            <p v-if="errors.stops" class="mt-2 text-[12px] text-[#8F3626]">{{ errors.stops }}</p>
          </section>
        </div>

        <!-- 右：点位搜索 + 操作 -->
        <aside class="space-y-4">
          <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
            <h2 class="font-display text-[15px] text-[#2C2620]">添加点位</h2>
            <p class="mt-1 text-[11px] text-[#9AA29C]">仅可选择已上线点位</p>

            <div class="mt-3 flex items-center gap-1.5">
              <input
                v-model="keyword"
                type="text"
                :disabled="readOnly"
                placeholder="按名称搜索点位"
                class="w-full rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2.5 py-1.5 text-[12px] text-[#3B342C] outline-none placeholder:text-[#B6AE9F] focus:border-[#3C4F4E] disabled:opacity-60"
                @keyup.enter="searchLocations"
              />
              <button
                class="flex shrink-0 cursor-pointer items-center gap-1 rounded-lg border border-[#D9D0BE] px-2.5 py-1.5 text-[12px] text-[#5A625F] transition-colors hover:border-[#3C4F4E] disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="readOnly || searching"
                @click="searchLocations"
              >
                <Loader2 v-if="searching" class="h-3.5 w-3.5 animate-spin" />
                <Search v-else class="h-3.5 w-3.5" />
                搜索
              </button>
            </div>

            <ul v-if="showCandidates" class="mt-3 max-h-[280px] space-y-1.5 overflow-y-auto">
              <li
                v-for="location in candidates"
                :key="location.id"
                class="flex items-center gap-2 rounded-lg border border-[#E4DCCB] bg-[#F8F4EC] px-2.5 py-2"
              >
                <MapPin class="h-3.5 w-3.5 shrink-0 text-[#B0472F]" />
                <div class="min-w-0 flex-1">
                  <p class="truncate text-[12px] text-[#2C2620]">{{ location.name }}</p>
                  <p class="text-[10px] text-[#9AA29C]">{{ location.checkinCount }} 人打卡</p>
                </div>
                <button
                  class="flex h-6 w-6 shrink-0 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#FBF8F1] text-[#3C4F4E] transition-colors enabled:hover:border-[#3C4F4E] disabled:cursor-not-allowed disabled:opacity-40"
                  :disabled="readOnly || addedIds.has(location.id)"
                  aria-label="添加点位"
                  @click="addStop(location)"
                >
                  <Plus class="h-3 w-3" />
                </button>
              </li>
              <li v-if="!searching && !candidates.length" class="py-6 text-center text-[12px] text-[#9AA29C]">
                没有匹配的已上线点位
              </li>
            </ul>
          </section>

          <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
            <h2 class="font-display text-[15px] text-[#2C2620]">保存与发布</h2>
            <p class="mt-1 text-[11px] leading-4 text-[#9AA29C]">
              保存草稿不校验成员数；提交审核需 ≥{{ MIN_STOPS }} 个有效成员，审核通过后才会出现在路线列表。
            </p>

            <div class="mt-3 flex flex-col gap-2">
              <button
                class="flex cursor-pointer items-center justify-center gap-1.5 rounded-full border border-[#D9D0BE] px-4 py-2 text-[13px] text-[#3B342C] transition-colors hover:bg-[#EFE9DC] disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="readOnly || saving || submitting"
                @click="saveDraft"
              >
                <Loader2 v-if="saving" class="h-3.5 w-3.5 animate-spin" />
                <Save v-else class="h-3.5 w-3.5" />
                {{ saving ? '保存中…' : editingId ? '保存修改' : '保存草稿' }}
              </button>
              <button
                class="flex cursor-pointer items-center justify-center gap-1.5 rounded-full bg-[#B0472F] px-4 py-2 text-[13px] text-[#F8F4EC] transition-colors hover:bg-[#9A3C27] disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="readOnly || saving || submitting"
                @click="submitForReview"
              >
                <Loader2 v-if="submitting" class="h-3.5 w-3.5 animate-spin" />
                {{ submitting ? '提交中…' : '提交审核' }}
              </button>
            </div>

            <p
              v-if="draftStatus === 3"
              class="mt-3 rounded-lg border border-[#E3C4BC] bg-[#F8ECE8] px-3 py-2 text-[11px] leading-5 text-[#8F3626]"
            >
              上次审核未通过，可在「我的路线」查看拒绝理由后重新编排。
            </p>
          </section>
        </aside>
      </div>
    </template>
  </PageLayout>
</template>
