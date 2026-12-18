<script setup lang="ts">
/**
 * P-06 投稿页
 * 提交：POST /submissions（Header X-Idempotency-Key）
 * 约束：作品必选、坐标必填（地图落点或手动输入）、理由必填、佐证图 1~5 张；
 *       422 / code 3001 疑似重复 → 二次确认后带 confirmDuplicate 重提；
 *       失败保留全部内容与图片，重试复用同一幂等键；表单内容本地自动存草稿。
 */
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Crosshair, Loader2, MapPin, PenLine } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import ImageUploader from '@/components/common/ImageUploader.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import LocationPickerMap from '@/components/map/LocationPickerMap.vue'
import { createSubmission } from '@/api/submissions'
import { fetchWorks } from '@/api/works'
import { ApiError } from '@/api/http'
import { showToast } from '@/composables/useToast'
import type { SimilarPoint, WorkSummary } from '@/types'

const DRAFT_KEY = 'scriptwander_submit_draft'
const NAME_MAX = 64
const REASON_MAX = 500
const DESC_MAX = 2000

interface SubmitDraft {
  name: string
  workId: number | null
  latitude: string
  longitude: string
  reason: string
  description: string
  images: string[]
  savedAt: string
}

const route = useRoute()
const router = useRouter()

const form = reactive({
  name: '',
  workId: null as number | null,
  latitude: '',
  longitude: '',
  reason: '',
  description: '',
})
const images = ref<string[]>([])
const works = ref<WorkSummary[]>([])
const worksLoading = ref(false)

const submitting = ref(false)
const errors = reactive({ name: '', workId: '', coords: '', reason: '', images: '' })

const mapRef = ref<InstanceType<typeof LocationPickerMap> | null>(null)
const similarDialog = ref(false)
const similarList = ref<SimilarPoint[]>([])

/** 草稿恢复询问：决定前不写入草稿，避免覆盖用户尚未确认的旧内容 */
const draftPrompt = ref(false)
const draftSnapshot = ref<SubmitDraft | null>(null)
let draftWritable = false
let saveTimer: number | undefined

const latitudeNum = computed(() => Number(form.latitude))
const longitudeNum = computed(() => Number(form.longitude))
const hasCoords = computed(
  () =>
    form.latitude.trim() !== '' &&
    form.longitude.trim() !== '' &&
    Number.isFinite(latitudeNum.value) &&
    Number.isFinite(longitudeNum.value),
)
const coordsText = computed(() =>
  hasCoords.value ? `${latitudeNum.value.toFixed(6)}, ${longitudeNum.value.toFixed(6)}` : '尚未落点',
)

/** 每次进入页面生成一个幂等键；失败重试复用，避免重复落库 */
function newIdempotencyKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `sw-${Date.now()}-${Math.random().toString(16).slice(2, 10)}`
}
let idempotencyKey = newIdempotencyKey()

async function loadWorks() {
  worksLoading.value = true
  try {
    const result = await fetchWorks({ page: 1, size: 50, sort: 'latest' })
    works.value = result.list
    const preset = Number(route.query.workId)
    if (form.workId == null && Number.isFinite(preset) && preset > 0) {
      form.workId = preset
    }
  } catch {
    showToast('作品列表加载失败，请稍后刷新', 'error')
  } finally {
    worksLoading.value = false
  }
}

function onPick(coords: { latitude: number; longitude: number }) {
  form.latitude = String(coords.latitude)
  form.longitude = String(coords.longitude)
  errors.coords = ''
}

/** 手动输入坐标后定位到地图 */
function locateOnMap() {
  if (!hasCoords.value) {
    errors.coords = '请先输入有效的经纬度'
    return
  }
  mapRef.value?.flyTo(latitudeNum.value, longitudeNum.value, 13)
}

function validate(): boolean {
  errors.name = ''
  errors.workId = ''
  errors.coords = ''
  errors.reason = ''
  errors.images = ''

  if (!form.name.trim()) errors.name = '请填写点位名称'
  else if (form.name.trim().length > NAME_MAX) errors.name = `点位名称不能超过 ${NAME_MAX} 字`

  if (form.workId == null) errors.workId = '请选择所属作品'

  if (form.latitude.trim() === '' || form.longitude.trim() === '') {
    errors.coords = '请在地图上落点，或手动输入经纬度'
  } else if (!Number.isFinite(latitudeNum.value) || latitudeNum.value < -90 || latitudeNum.value > 90) {
    errors.coords = '纬度范围应为 -90 ~ 90'
  } else if (!Number.isFinite(longitudeNum.value) || longitudeNum.value < -180 || longitudeNum.value > 180) {
    errors.coords = '经度范围应为 -180 ~ 180'
  }

  if (!form.reason.trim()) errors.reason = '请填写投稿理由，说明书中场景与现实的对应关系'
  else if (form.reason.trim().length > REASON_MAX) errors.reason = `投稿理由不能超过 ${REASON_MAX} 字`

  if (!images.value.length) errors.images = '请至少上传一张佐证图片'

  return !errors.name && !errors.workId && !errors.coords && !errors.reason && !errors.images
}

async function submit(confirmDuplicate = false) {
  if (submitting.value) return
  if (!validate()) {
    showToast('请先补全必填内容', 'error')
    return
  }
  submitting.value = true
  try {
    await createSubmission(
      {
        workId: form.workId as number,
        name: form.name.trim(),
        latitude: latitudeNum.value,
        longitude: longitudeNum.value,
        reason: form.reason.trim(),
        description: form.description.trim() || undefined,
        images: images.value,
        confirmDuplicate: confirmDuplicate || undefined,
      },
      idempotencyKey,
    )
    clearDraft()
    showToast('投稿已提交，等待审核', 'success')
    await router.push({ path: '/profile', query: { tab: 'submissions' } })
  } catch (error) {
    if (error instanceof ApiError && error.code === 3001) {
      const data = error.data as { similar?: SimilarPoint[] } | null
      similarList.value = data?.similar ?? []
      similarDialog.value = true
    } else if (error instanceof ApiError && error.code === 4003) {
      // 幂等重复：本次提交的服务端结果已存在，按成功处理
      clearDraft()
      showToast('该投稿此前已提交，无需重复操作', 'success')
      await router.push({ path: '/profile', query: { tab: 'submissions' } })
    } else {
      showToast(error instanceof Error ? error.message : '提交失败，请稍后重试', 'error')
    }
  } finally {
    submitting.value = false
  }
}

function confirmSubmitAnyway() {
  void submit(true)
}

/* ── 草稿：离开自动保存，再次进入询问是否恢复 ───────────── */

function readDraft(): SubmitDraft | null {
  try {
    const raw = localStorage.getItem(DRAFT_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as SubmitDraft
    const hasSomething =
      Boolean(parsed.name?.trim() || parsed.reason?.trim() || parsed.description?.trim()) ||
      Boolean(parsed.images?.length) ||
      Boolean(parsed.latitude && parsed.longitude)
    return hasSomething ? parsed : null
  } catch {
    return null
  }
}

function saveDraft() {
  if (!draftWritable) return
  const snapshot: SubmitDraft = {
    name: form.name,
    workId: form.workId,
    latitude: form.latitude,
    longitude: form.longitude,
    reason: form.reason,
    description: form.description,
    images: images.value,
    savedAt: new Date().toISOString(),
  }
  try {
    localStorage.setItem(DRAFT_KEY, JSON.stringify(snapshot))
  } catch {
    /* 隐私模式下不可写，忽略即可 */
  }
}

function scheduleSave() {
  if (!draftWritable) return
  window.clearTimeout(saveTimer)
  saveTimer = window.setTimeout(saveDraft, 600)
}

function clearDraft() {
  window.clearTimeout(saveTimer)
  // 提交成功或丢弃草稿后不再回写，避免离开页面时把旧内容又存回去
  draftWritable = false
  try {
    localStorage.removeItem(DRAFT_KEY)
  } catch {
    /* 忽略 */
  }
}

function applyDraft(draft: SubmitDraft) {
  form.name = draft.name ?? ''
  form.workId = draft.workId ?? form.workId
  form.latitude = draft.latitude ?? ''
  form.longitude = draft.longitude ?? ''
  form.reason = draft.reason ?? ''
  form.description = draft.description ?? ''
  images.value = draft.images ?? []
}

function restoreDraft() {
  if (draftSnapshot.value) {
    applyDraft(draftSnapshot.value)
    showToast('已恢复上次未提交的内容', 'success')
  }
  draftSnapshot.value = null
  draftWritable = true
}

function discardDraft() {
  clearDraft()
  draftSnapshot.value = null
  draftWritable = true
}

watch(form, scheduleSave, { deep: true })
watch(images, scheduleSave, { deep: true })

onMounted(() => {
  const draft = readDraft()
  if (draft) {
    draftSnapshot.value = draft
    draftPrompt.value = true
  } else {
    draftWritable = true
  }
  void loadWorks()
})

onBeforeUnmount(() => {
  window.clearTimeout(saveTimer)
  saveDraft()
})
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <header class="mb-5">
      <p class="text-[12px] tracking-[0.18em] text-[#8C5E38] uppercase">Contribute</p>
      <h1 class="font-display mt-1 text-[24px] leading-tight text-[#2C2620]">投稿一枚新的文学书签</h1>
      <p class="mt-1.5 text-[13px] text-[#7C746A]">
        在地图上点出书中的地点，写明它与你所读之书的对应关系，审核通过后会出现在文学地图上。
      </p>
    </header>

    <div class="grid grid-cols-1 gap-5 md:grid-cols-[minmax(0,1fr)_420px]">
      <!-- 左：选点地图 -->
      <section class="order-1 space-y-3">
        <div class="relative h-[280px] overflow-hidden rounded-2xl border border-[#E4DCCB] md:h-[520px]">
          <LocationPickerMap
            ref="mapRef"
            :latitude="hasCoords ? latitudeNum : null"
            :longitude="hasCoords ? longitudeNum : null"
            @pick="onPick"
          />
          <div
            class="pointer-events-none absolute inset-x-3 top-3 flex items-center gap-1.5 rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/90 px-3 py-1.5 text-[11px] text-[#5A625F] backdrop-blur-[6px]"
          >
            <Crosshair class="h-3.5 w-3.5 text-[#B0472F]" />
            点击地图落点，自动回填经纬度（WGS84）
          </div>
        </div>

        <div class="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[#E4DCCB] bg-[#FBF8F1] px-4 py-2.5">
          <span class="font-mono text-[12px] text-[#5A625F]">{{ coordsText }}</span>
          <button
            v-if="hasCoords"
            class="cursor-pointer border-none bg-transparent text-[12px] text-[#3C4F4E] transition-opacity hover:opacity-70"
            @click="locateOnMap"
          >
            定位到该坐标
          </button>
        </div>
        <p v-if="errors.coords" class="text-[12px] text-[#8F3626]">{{ errors.coords }}</p>
      </section>

      <!-- 右：表单 -->
      <section class="order-2 space-y-4">
        <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
          <h2 class="font-display flex items-center gap-1.5 text-[15px] text-[#2C2620]">
            <PenLine class="h-4 w-4 text-[#B0472F]" />
            基本信息
          </h2>

          <label class="mt-4 block text-[12px] text-[#5A625F]">
            点位名称 <i class="text-[#8F3626] not-italic">*</i>
            <input
              v-model="form.name"
              type="text"
              :maxlength="NAME_MAX"
              placeholder="例如：老城茶馆"
              class="mt-1 w-full rounded-xl border bg-[#FDFBF6] px-3 py-2 text-[13px] text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
              :class="errors.name ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
            />
          </label>
          <p v-if="errors.name" class="mt-1 text-[12px] text-[#8F3626]">{{ errors.name }}</p>

          <label class="mt-3 block text-[12px] text-[#5A625F]">
            所属作品 <i class="text-[#8F3626] not-italic">*</i>
            <select
              v-model="form.workId"
              class="mt-1 w-full cursor-pointer rounded-xl border bg-[#FDFBF6] px-3 py-2 text-[13px] text-[#3B342C] outline-none transition-colors focus:border-[#3C4F4E]"
              :class="errors.workId ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
            >
              <option :value="null" disabled>{{ worksLoading ? '作品加载中…' : '请选择关联作品' }}</option>
              <option v-for="work in works" :key="work.id" :value="work.id">
                《{{ work.title }}》{{ work.author ? ` · ${work.author}` : '' }}
              </option>
            </select>
          </label>
          <p v-if="errors.workId" class="mt-1 text-[12px] text-[#8F3626]">{{ errors.workId }}</p>

          <div class="mt-3 grid grid-cols-2 gap-3">
            <label class="block text-[12px] text-[#5A625F]">
              纬度
              <input
                v-model="form.latitude"
                inputmode="decimal"
                placeholder="30.259600"
                class="mt-1 w-full rounded-xl border bg-[#FDFBF6] px-3 py-2 font-mono text-[12px] text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
                :class="errors.coords ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
              />
            </label>
            <label class="block text-[12px] text-[#5A625F]">
              经度
              <input
                v-model="form.longitude"
                inputmode="decimal"
                placeholder="120.130200"
                class="mt-1 w-full rounded-xl border bg-[#FDFBF6] px-3 py-2 font-mono text-[12px] text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
                :class="errors.coords ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
              />
            </label>
          </div>
          <p class="mt-1.5 flex items-center gap-1 text-[11px] text-[#9AA29C]">
            <MapPin class="h-3 w-3" />
            可点击地图落点，也可手动微调经纬度
          </p>
        </div>

        <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
          <div class="flex items-baseline justify-between">
            <h2 class="font-display text-[15px] text-[#2C2620]">
              投稿理由 <i class="text-[12px] text-[#8F3626] not-italic">*</i>
            </h2>
            <span class="text-[11px]" :class="form.reason.length > REASON_MAX ? 'text-[#8F3626]' : 'text-[#9AA29C]'">
              {{ form.reason.length }} / {{ REASON_MAX }}
            </span>
          </div>
          <textarea
            v-model="form.reason"
            :maxlength="REASON_MAX"
            rows="4"
            placeholder="说明书中哪一章、哪一段写到了这里，现实中的对应物是什么。"
            class="mt-2 w-full resize-y rounded-xl border bg-[#FDFBF6] px-3 py-2.5 text-[13px] leading-6 text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
            :class="errors.reason ? 'border-[#8F3626]' : 'border-[#D9D0BE]'"
          ></textarea>
          <p v-if="errors.reason" class="mt-1 text-[12px] text-[#8F3626]">{{ errors.reason }}</p>

          <div class="mt-3 flex items-baseline justify-between">
            <h2 class="font-display text-[15px] text-[#2C2620]">详细描述</h2>
            <span class="text-[11px] text-[#9AA29C]">{{ form.description.length }} / {{ DESC_MAX }}</span>
          </div>
          <textarea
            v-model="form.description"
            :maxlength="DESC_MAX"
            rows="3"
            placeholder="选填：现场环境、建筑特征、交通提示等。"
            class="mt-2 w-full resize-y rounded-xl border border-[#D9D0BE] bg-[#FDFBF6] px-3 py-2.5 text-[13px] leading-6 text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
          ></textarea>
        </div>

        <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
          <div class="flex items-baseline justify-between">
            <h2 class="font-display text-[15px] text-[#2C2620]">
              佐证图片 <i class="text-[12px] text-[#8F3626] not-italic">*</i>
            </h2>
            <span class="text-[11px] text-[#9AA29C]">1~5 张</span>
          </div>
          <div class="mt-3">
            <ImageUploader v-model="images" :max="5" />
          </div>
          <p v-if="errors.images" class="mt-2 text-[12px] text-[#8F3626]">{{ errors.images }}</p>
        </div>

        <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <p class="text-[11px] leading-4 text-[#9AA29C]">
            提交后进入待审核，可在我的主页「投稿」查看状态与拒绝理由；内容会自动存为草稿。
          </p>
          <button
            class="flex shrink-0 cursor-pointer items-center justify-center gap-1.5 rounded-full bg-[#B0472F] px-7 py-2.5 text-[13px] text-[#F8F4EC] transition-all hover:bg-[#9A3C27] active:scale-95 disabled:cursor-not-allowed disabled:opacity-50"
            :disabled="submitting"
            @click="submit(false)"
          >
            <Loader2 v-if="submitting" class="h-3.5 w-3.5 animate-spin" />
            {{ submitting ? '提交中…' : '提交投稿' }}
          </button>
        </div>
      </section>
    </div>

    <!-- 疑似重复点位二次确认 -->
    <ConfirmDialog
      v-model:open="similarDialog"
      title="检测到疑似重复点位"
      message="以下点位与你要投稿的位置接近或名称相似，请确认是否继续提交："
      confirm-text="确认继续投稿"
      cancel-text="放弃投稿"
      @confirm="confirmSubmitAnyway"
    >
      <ul class="mt-3 max-h-[180px] space-y-2 overflow-y-auto">
        <li
          v-for="item in similarList"
          :key="item.id"
          class="flex items-center justify-between rounded-lg border border-[#E4DCCB] bg-[#F8F4EC] px-3 py-2 text-[12px]"
        >
          <span class="text-[#2C2620]">{{ item.name }}</span>
          <span class="text-[11px] text-[#9AA29C]">约 {{ item.distance }} 米</span>
        </li>
      </ul>
    </ConfirmDialog>

    <!-- 草稿恢复 -->
    <ConfirmDialog
      v-model:open="draftPrompt"
      title="发现未提交的投稿草稿"
      :message="`上次编辑时间：${draftSnapshot?.savedAt?.replace('T', ' ').slice(0, 16) ?? ''}，是否恢复内容？`"
      confirm-text="恢复草稿"
      cancel-text="重新填写"
      @confirm="restoreDraft"
      @cancel="discardDraft"
    />
  </PageLayout>
</template>
