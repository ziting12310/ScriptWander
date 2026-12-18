<script setup lang="ts">
/**
 * A-07 路线管理：官方路线列表 + 新建 / 编辑（成员顺序编辑器）+ 上下架
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ArrowDown, ArrowUp, Plus, Search, Trash2 } from 'lucide-vue-next'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminDrawer from '@/components/admin/AdminDrawer.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import ImageUploader from '@/components/common/ImageUploader.vue'
import {
  createOfficialRoute,
  fetchAdminLocations,
  fetchAdminRouteDetail,
  fetchAdminRoutes,
  fetchAdminWorks,
  updateOfficialRoute,
  updateOfficialRouteStatus,
} from '@/api/admin'
import { showToast } from '@/composables/useToast'
import { formatDate } from '@/utils/datetime'
import type { AdminLocation, AdminRouteBrief, AdminWork } from '@/types'

interface StopItem {
  locationId: number
  name: string
  note: string
}

const list = ref<AdminRouteBrief[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const status = ref<'' | '2' | '5'>('')
const loading = ref(false)
const works = ref<AdminWork[]>([])

const drawerOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  name: '',
  workId: '' as '' | number,
  summary: '',
  coverUrl: [] as string[],
})
const stops = ref<StopItem[]>([])
const locationKeyword = ref('')
const locationOptions = ref<AdminLocation[]>([])
const locationLoading = ref(false)

const confirmOpen = ref(false)
const pendingRow = ref<AdminRouteBrief | null>(null)
const updating = ref(false)

const drawerTitle = computed(() => (editingId.value == null ? '新建官方路线' : '编辑官方路线'))

async function load() {
  loading.value = true
  try {
    const result = await fetchAdminRoutes({
      keyword: keyword.value.trim() || undefined,
      status: status.value === '' ? undefined : (Number(status.value) as 2 | 5),
      page: page.value,
      size: 10,
    })
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '路线列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

async function loadWorks() {
  try {
    const result = await fetchAdminWorks({ status: 1, page: 1, size: 50 })
    works.value = result.list
  } catch {
    /* 下拉数据失败不阻断主流程 */
  }
}

function search() {
  page.value = 1
  void load()
}

function changePage(next: number) {
  page.value = next
  void load()
}

async function loadLocationOptions() {
  locationLoading.value = true
  try {
    const result = await fetchAdminLocations({
      keyword: locationKeyword.value.trim() || undefined,
      status: 1,
      page: 1,
      size: 20,
    })
    const chosen = new Set(stops.value.map((stop) => stop.locationId))
    locationOptions.value = result.list.filter((item) => !chosen.has(item.id))
  } catch (error) {
    showToast(error instanceof Error ? error.message : '候选点位加载失败', 'error')
  } finally {
    locationLoading.value = false
  }
}

function resetForm() {
  editingId.value = null
  form.name = ''
  form.workId = ''
  form.summary = ''
  form.coverUrl = []
  stops.value = []
  locationKeyword.value = ''
}

async function openCreate() {
  resetForm()
  drawerOpen.value = true
  await loadLocationOptions()
}

async function openEdit(row: AdminRouteBrief) {
  resetForm()
  try {
    const detail = await fetchAdminRouteDetail(row.id)
    editingId.value = detail.id
    form.name = detail.name
    form.workId = detail.workId
    form.summary = detail.summary ?? ''
    form.coverUrl = detail.coverUrl ? [detail.coverUrl] : []
    stops.value = detail.stops.map((stop) => ({
      locationId: stop.locationId,
      name: stop.name ?? `点位 #${stop.locationId}`,
      note: stop.note ?? '',
    }))
    drawerOpen.value = true
    await loadLocationOptions()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '路线详情加载失败', 'error')
  }
}

function addStop(location: AdminLocation) {
  stops.value = [...stops.value, { locationId: location.id, name: location.name, note: '' }]
  locationOptions.value = locationOptions.value.filter((item) => item.id !== location.id)
}

function removeStop(index: number) {
  const [removed] = stops.value.splice(index, 1)
  stops.value = [...stops.value]
  if (removed) void loadLocationOptions()
}

function moveStop(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= stops.value.length) return
  const next = [...stops.value]
  const [item] = next.splice(index, 1)
  next.splice(target, 0, item)
  stops.value = next
}

async function save() {
  if (!form.name.trim()) {
    showToast('请填写路线名称', 'error')
    return
  }
  if (form.workId === '') {
    showToast('请选择所属作品', 'error')
    return
  }
  if (stops.value.length < 2) {
    showToast('官方路线至少需要 2 个成员点位', 'error')
    return
  }
  saving.value = true
  const payload = {
    name: form.name.trim(),
    workId: Number(form.workId),
    summary: form.summary.trim() || null,
    coverUrl: form.coverUrl[0] ?? null,
    stops: stops.value.map((stop, index) => ({
      locationId: stop.locationId,
      order: index + 1,
      note: stop.note.trim() || undefined,
    })),
  }
  try {
    if (editingId.value == null) {
      await createOfficialRoute(payload)
      showToast('官方路线已创建并发布', 'success')
      page.value = 1
    } else {
      await updateOfficialRoute(editingId.value, payload)
      showToast('官方路线已更新', 'success')
    }
    drawerOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '保存失败', 'error')
  } finally {
    saving.value = false
  }
}

function askToggle(row: AdminRouteBrief) {
  pendingRow.value = row
  confirmOpen.value = true
}

async function confirmToggle() {
  const row = pendingRow.value
  if (!row) return
  updating.value = true
  const next = row.status === 2 ? 5 : 2
  try {
    await updateOfficialRouteStatus(row.id, next)
    showToast(next === 5 ? '路线已下架' : '路线已发布', 'success')
    confirmOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '操作失败', 'error')
  } finally {
    updating.value = false
  }
}

onMounted(() => {
  void loadWorks()
  void load()
})
</script>

<template>
  <div class="space-y-4">
    <header class="flex flex-wrap items-end justify-between gap-3">
      <div>
        <h1 class="text-lg font-semibold text-[#1F2937]">路线管理</h1>
        <p class="mt-1 text-sm text-[#6B7280]">官方路线直接发布；自建路线需在待审队列中审核。</p>
      </div>
      <div class="flex gap-2">
        <RouterLink
          to="/admin/routes/pending"
          class="flex h-9 items-center rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] no-underline transition-colors hover:bg-[#F7F8F9]"
        >
          自建路线审核
        </RouterLink>
        <button
          class="flex h-9 cursor-pointer items-center gap-1.5 rounded-lg bg-[#8C5E38] px-4 text-sm text-white transition-colors hover:bg-[#7A4F2E]"
          @click="openCreate"
        >
          <Plus class="h-4 w-4" />
          新建路线
        </button>
      </div>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="flex flex-wrap items-center gap-2 border-b border-[#E3E5E8] px-4 py-3">
        <div class="relative">
          <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
          <input
            v-model="keyword"
            class="h-9 w-56 rounded-lg border border-[#E3E5E8] bg-white pr-3 pl-9 text-sm outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
            placeholder="搜索路线名称"
            @keyup.enter="search"
          />
        </div>
        <select
          v-model="status"
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-3 text-sm outline-none focus:border-[#8C5E38]"
          @change="search"
        >
          <option value="">全部状态</option>
          <option value="2">已发布</option>
          <option value="5">已下架</option>
        </select>
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="search"
        >
          查询
        </button>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full min-w-[820px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th class="px-4 py-2.5 font-medium">路线名称</th>
              <th class="px-4 py-2.5 font-medium">所属作品</th>
              <th class="px-4 py-2.5 font-medium">成员数</th>
              <th class="px-4 py-2.5 font-medium">状态</th>
              <th class="px-4 py-2.5 font-medium">创建时间</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in list" :key="row.id" class="border-t border-[#EFF1F3]">
              <td class="px-4 py-3">
                <p class="font-medium text-[#1F2937]">{{ row.name }}</p>
                <p v-if="row.summary" class="mt-0.5 max-w-[420px] truncate text-xs text-[#9CA3AF]">{{ row.summary }}</p>
              </td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.workTitle ?? '—' }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.stopCount }}</td>
              <td class="px-4 py-3">
                <AdminStatusBadge
                  :label="row.status === 2 ? '已发布' : '已下架'"
                  :tone="row.status === 2 ? 'green' : 'gray'"
                />
              </td>
              <td class="px-4 py-3 text-[#6B7280]">{{ formatDate(row.createdAt) }}</td>
              <td class="px-4 py-3 text-right whitespace-nowrap">
                <button class="cursor-pointer border-none bg-transparent text-sm text-[#8C5E38] hover:underline" @click="openEdit(row)">
                  编辑
                </button>
                <button
                  class="ml-3 cursor-pointer border-none bg-transparent text-sm hover:underline"
                  :class="row.status === 2 ? 'text-[#A84334]' : 'text-[#2F6B45]'"
                  @click="askToggle(row)"
                >
                  {{ row.status === 2 ? '下架' : '发布' }}
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td colspan="6" class="px-4 py-14 text-center text-sm text-[#6B7280]">暂无官方路线，点击右上角「新建路线」创建。</td>
            </tr>
            <tr v-if="loading">
              <td colspan="6" class="px-4 py-14 text-center text-sm text-[#6B7280]">加载中…</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="border-t border-[#E3E5E8] px-4 py-3">
        <AdminPagination :page="page" :size="10" :total="total" @update:page="changePage" />
      </div>
    </section>

    <AdminDrawer v-model:open="drawerOpen" :title="drawerTitle" description="按顺序编排成员点位，至少 2 个有效点位。" width="max-w-[680px]">
      <div class="space-y-4">
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">路线名称 <em class="text-[#A84334] not-italic">*</em></span>
          <input
            v-model="form.name"
            class="h-9 w-full rounded-lg border border-[#E3E5E8] px-3 text-sm outline-none focus:border-[#8C5E38]"
            maxlength="128"
            placeholder="如：西湖边的《江南旧事》一日游走线"
          />
        </label>

        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">所属作品 <em class="text-[#A84334] not-italic">*</em></span>
          <select
            v-model="form.workId"
            class="h-9 w-full cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-3 text-sm outline-none focus:border-[#8C5E38]"
          >
            <option value="">请选择作品</option>
            <option v-for="work in works" :key="work.id" :value="work.id">{{ work.title }}</option>
          </select>
        </label>

        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">路线简介</span>
          <textarea
            v-model="form.summary"
            rows="2"
            maxlength="500"
            class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
          ></textarea>
        </label>

        <div>
          <span class="mb-1 block text-sm text-[#374151]">封面</span>
          <ImageUploader v-model="form.coverUrl" :max="1" />
        </div>

        <div class="rounded-lg border border-[#E3E5E8]">
          <div class="flex items-center justify-between border-b border-[#E3E5E8] px-3 py-2">
            <span class="text-sm font-medium text-[#1F2937]">成员点位（{{ stops.length }}）</span>
            <span class="text-xs text-[#9CA3AF]">按顺序探访，可上下调整</span>
          </div>

          <ul v-if="stops.length" class="divide-y divide-[#EFF1F3]">
            <li v-for="(stop, index) in stops" :key="stop.locationId" class="px-3 py-2.5">
              <div class="flex items-center gap-2">
                <span class="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#F3EDE4] text-xs font-medium text-[#8C5E38]">
                  {{ index + 1 }}
                </span>
                <span class="min-w-0 flex-1 truncate text-sm text-[#1F2937]">{{ stop.name }}</span>
                <button
                  class="cursor-pointer rounded border-none bg-transparent p-1 text-[#6B7280] hover:bg-[#F7F8F9] disabled:cursor-not-allowed disabled:opacity-30"
                  :disabled="index === 0"
                  aria-label="上移"
                  @click="moveStop(index, -1)"
                >
                  <ArrowUp class="h-3.5 w-3.5" />
                </button>
                <button
                  class="cursor-pointer rounded border-none bg-transparent p-1 text-[#6B7280] hover:bg-[#F7F8F9] disabled:cursor-not-allowed disabled:opacity-30"
                  :disabled="index === stops.length - 1"
                  aria-label="下移"
                  @click="moveStop(index, 1)"
                >
                  <ArrowDown class="h-3.5 w-3.5" />
                </button>
                <button
                  class="cursor-pointer rounded border-none bg-transparent p-1 text-[#A84334] hover:bg-[#FBEAE8]"
                  aria-label="移除"
                  @click="removeStop(index)"
                >
                  <Trash2 class="h-3.5 w-3.5" />
                </button>
              </div>
              <input
                v-model="stop.note"
                class="mt-2 h-8 w-full rounded border border-[#E3E5E8] px-2 text-xs outline-none focus:border-[#8C5E38]"
                maxlength="200"
                placeholder="该站备注（选填），如：建议上午前往"
              />
            </li>
          </ul>
          <p v-else class="px-3 py-6 text-center text-sm text-[#6B7280]">尚未添加成员点位。</p>

          <div class="border-t border-[#E3E5E8] px-3 py-2.5">
            <div class="flex items-center gap-2">
              <div class="relative flex-1">
                <Search class="pointer-events-none absolute top-1/2 left-2.5 h-3.5 w-3.5 -translate-y-1/2 text-[#9CA3AF]" />
                <input
                  v-model="locationKeyword"
                  class="h-8 w-full rounded border border-[#E3E5E8] pr-2 pl-8 text-xs outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
                  placeholder="搜索已上线点位后添加"
                  @keyup.enter="loadLocationOptions"
                />
              </div>
              <button
                class="h-8 cursor-pointer rounded border border-[#E3E5E8] bg-white px-3 text-xs text-[#374151] transition-colors hover:bg-[#F7F8F9] disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="locationLoading"
                @click="loadLocationOptions"
              >
                {{ locationLoading ? '查询中…' : '查询' }}
              </button>
            </div>

            <ul v-if="locationOptions.length" class="mt-2 max-h-44 overflow-y-auto rounded border border-[#EFF1F3]">
              <li v-for="option in locationOptions" :key="option.id" class="border-b border-[#EFF1F3] last:border-b-0">
                <button
                  class="flex w-full cursor-pointer items-center justify-between gap-2 border-none bg-white px-2.5 py-1.5 text-left text-xs transition-colors hover:bg-[#FCFAF7]"
                  @click="addStop(option)"
                >
                  <span class="min-w-0 truncate text-[#374151]">{{ option.name }}</span>
                  <span class="shrink-0 text-[#9CA3AF]">{{ option.workTitle ?? '—' }} · 添加</span>
                </button>
              </li>
            </ul>
            <p v-else class="mt-2 text-xs text-[#9CA3AF]">输入关键字查询可添加的上线点位。</p>
          </div>
        </div>
      </div>

      <template #footer>
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="drawerOpen = false"
        >
          取消
        </button>
        <button
          class="h-9 cursor-pointer rounded-lg bg-[#8C5E38] px-4 text-sm text-white transition-colors hover:bg-[#7A4F2E] disabled:cursor-not-allowed disabled:opacity-60"
          :disabled="saving"
          @click="save"
        >
          {{ saving ? '保存中…' : editingId == null ? '创建并发布' : '保存修改' }}
        </button>
      </template>
    </AdminDrawer>

    <AdminConfirmDialog
      v-model:open="confirmOpen"
      :title="pendingRow?.status === 2 ? '确认下架该路线？' : '确认发布该路线？'"
      :message="
        pendingRow?.status === 2
          ? `下架「${pendingRow?.name}」后，前台路线库与详情页将不再展示。`
          : `发布「${pendingRow?.name}」后，前台路线库将展示该路线。`
      "
      :danger="pendingRow?.status === 2"
      :loading="updating"
      :confirm-text="pendingRow?.status === 2 ? '确认下架' : '确认发布'"
      @confirm="confirmToggle"
    />
  </div>
</template>
