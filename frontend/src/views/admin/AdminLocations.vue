<script setup lang="ts">
/**
 * A-05 点位管理：列表、状态筛选、编辑、上下架、标记官方
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { Search } from 'lucide-vue-next'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminDrawer from '@/components/admin/AdminDrawer.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import ImageUploader from '@/components/common/ImageUploader.vue'
import {
  fetchAdminLocations,
  fetchAdminWorks,
  updateAdminLocation,
  updateAdminLocationSource,
  updateAdminLocationStatus,
} from '@/api/admin'
import { showToast } from '@/composables/useToast'
import type { AdminLocation, AdminWork } from '@/types'

const list = ref<AdminLocation[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const status = ref<'' | '1' | '0'>('')
const workId = ref<'' | number>('')
const loading = ref(false)
const works = ref<AdminWork[]>([])

const drawerOpen = ref(false)
const saving = ref(false)
const editing = ref<AdminLocation | null>(null)
const form = reactive({
  name: '',
  latitude: 0,
  longitude: 0,
  reason: '',
  description: '',
  coverUrl: [] as string[],
})

const confirmOpen = ref(false)
const confirmType = ref<'status' | 'source'>('status')
const pendingRow = ref<AdminLocation | null>(null)
const updating = ref(false)

const confirmTitle = computed(() => {
  const row = pendingRow.value
  if (!row) return '确认操作'
  if (confirmType.value === 'status') return row.status === 1 ? '确认下架点位？' : '确认上线点位？'
  return row.sourceType === 2 ? '取消官方标记？' : '标记为官方点位？'
})

const confirmMessage = computed(() => {
  const row = pendingRow.value
  if (!row) return ''
  if (confirmType.value === 'status') {
    return row.status === 1
      ? `下架「${row.name}」后，地图、作品页与路线中将不再展示该点位。`
      : `上线「${row.name}」后，前台将重新展示并允许打卡。`
  }
  return row.sourceType === 2
    ? `「${row.name}」将恢复为普通用户投稿点位样式。`
    : `「${row.name}」将使用官方书签样式展示。`
})

async function load() {
  loading.value = true
  try {
    const result = await fetchAdminLocations({
      keyword: keyword.value.trim() || undefined,
      status: status.value === '' ? undefined : (Number(status.value) as 0 | 1),
      workId: workId.value === '' ? undefined : Number(workId.value),
      page: page.value,
      size: 10,
    })
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '点位列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

async function loadWorks() {
  try {
    const result = await fetchAdminWorks({ status: 1, page: 1, size: 50 })
    works.value = result.list
  } catch {
    /* 作品下拉失败不影响列表主流程 */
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

function openEdit(row: AdminLocation) {
  editing.value = row
  form.name = row.name
  form.latitude = row.latitude
  form.longitude = row.longitude
  form.reason = row.reason
  form.description = row.description ?? ''
  form.coverUrl = row.coverUrl ? [row.coverUrl] : []
  drawerOpen.value = true
}

async function save() {
  if (!editing.value) return
  if (!form.name.trim()) {
    showToast('请填写点位名称', 'error')
    return
  }
  if (!form.reason.trim()) {
    showToast('请填写书中依据', 'error')
    return
  }
  saving.value = true
  try {
    await updateAdminLocation(editing.value.id, {
      name: form.name.trim(),
      latitude: Number(form.latitude),
      longitude: Number(form.longitude),
      reason: form.reason.trim(),
      description: form.description.trim() || null,
      coverUrl: form.coverUrl[0] ?? null,
    })
    showToast('点位信息已更新', 'success')
    drawerOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '保存失败', 'error')
  } finally {
    saving.value = false
  }
}

function askStatus(row: AdminLocation) {
  pendingRow.value = row
  confirmType.value = 'status'
  confirmOpen.value = true
}

function askSource(row: AdminLocation) {
  pendingRow.value = row
  confirmType.value = 'source'
  confirmOpen.value = true
}

async function confirmAction() {
  const row = pendingRow.value
  if (!row) return
  updating.value = true
  try {
    if (confirmType.value === 'status') {
      await updateAdminLocationStatus(row.id, row.status === 1 ? 0 : 1)
      showToast(row.status === 1 ? '点位已下架' : '点位已上线', 'success')
    } else {
      await updateAdminLocationSource(row.id, row.sourceType === 2 ? 1 : 2)
      showToast(row.sourceType === 2 ? '已取消官方标记' : '已标记为官方点位', 'success')
    }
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
    <header>
      <h1 class="text-lg font-semibold text-[#1F2937]">点位管理</h1>
      <p class="mt-1 text-sm text-[#6B7280]">维护点位基础信息与上下架状态，官方点位使用品牌书签样式。</p>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="flex flex-wrap items-center gap-2 border-b border-[#E3E5E8] px-4 py-3">
        <div class="relative">
          <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
          <input
            v-model="keyword"
            class="h-9 w-52 rounded-lg border border-[#E3E5E8] bg-white pr-3 pl-9 text-sm outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
            placeholder="搜索点位名称"
            @keyup.enter="search"
          />
        </div>
        <select
          v-model="status"
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-3 text-sm outline-none focus:border-[#8C5E38]"
          @change="search"
        >
          <option value="">全部状态</option>
          <option value="1">已上线</option>
          <option value="0">已下架</option>
        </select>
        <select
          v-model="workId"
          class="h-9 max-w-[200px] cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-3 text-sm outline-none focus:border-[#8C5E38]"
          @change="search"
        >
          <option value="">全部作品</option>
          <option v-for="work in works" :key="work.id" :value="work.id">{{ work.title }}</option>
        </select>
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="search"
        >
          查询
        </button>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full min-w-[900px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th class="px-4 py-2.5 font-medium">点位名称</th>
              <th class="px-4 py-2.5 font-medium">所属作品</th>
              <th class="px-4 py-2.5 font-medium">坐标</th>
              <th class="px-4 py-2.5 font-medium">来源</th>
              <th class="px-4 py-2.5 font-medium">状态</th>
              <th class="px-4 py-2.5 font-medium">打卡数</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in list" :key="row.id" class="border-t border-[#EFF1F3]">
              <td class="px-4 py-3 font-medium text-[#1F2937]">{{ row.name }}</td>
              <td class="px-4 py-3 text-[#4B5563]">
                {{ row.workTitle ?? '—' }}
                <span v-if="row.workCount > 1" class="text-xs text-[#9CA3AF]">等 {{ row.workCount }} 部</span>
              </td>
              <td class="px-4 py-3 font-mono text-xs text-[#6B7280]">
                {{ Number(row.latitude).toFixed(4) }}, {{ Number(row.longitude).toFixed(4) }}
              </td>
              <td class="px-4 py-3">
                <AdminStatusBadge
                  :label="row.sourceType === 2 ? '官方' : '投稿'"
                  :tone="row.sourceType === 2 ? 'blue' : 'gray'"
                />
              </td>
              <td class="px-4 py-3">
                <AdminStatusBadge
                  :label="row.status === 1 ? '已上线' : '已下架'"
                  :tone="row.status === 1 ? 'green' : 'gray'"
                />
              </td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.checkinCount }}</td>
              <td class="px-4 py-3 text-right whitespace-nowrap">
                <button class="cursor-pointer border-none bg-transparent text-sm text-[#8C5E38] hover:underline" @click="openEdit(row)">
                  编辑
                </button>
                <button
                  class="ml-3 cursor-pointer border-none bg-transparent text-sm hover:underline"
                  :class="row.status === 1 ? 'text-[#A84334]' : 'text-[#2F6B45]'"
                  @click="askStatus(row)"
                >
                  {{ row.status === 1 ? '下架' : '上线' }}
                </button>
                <button class="ml-3 cursor-pointer border-none bg-transparent text-sm text-[#2F5C96] hover:underline" @click="askSource(row)">
                  {{ row.sourceType === 2 ? '取消官方' : '标官方' }}
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td colspan="7" class="px-4 py-14 text-center text-sm text-[#6B7280]">暂无符合条件的点位。</td>
            </tr>
            <tr v-if="loading">
              <td colspan="7" class="px-4 py-14 text-center text-sm text-[#6B7280]">加载中…</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="border-t border-[#E3E5E8] px-4 py-3">
        <AdminPagination :page="page" :size="10" :total="total" @update:page="changePage" />
      </div>
    </section>

    <AdminDrawer v-model:open="drawerOpen" title="编辑点位" description="坐标采用 WGS84，保存后前台展示会转换为高德坐标。">
      <div class="space-y-4">
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">点位名称 <em class="text-[#A84334] not-italic">*</em></span>
          <input
            v-model="form.name"
            class="h-9 w-full rounded-lg border border-[#E3E5E8] px-3 text-sm outline-none focus:border-[#8C5E38]"
            maxlength="64"
          />
        </label>
        <div class="grid grid-cols-2 gap-3">
          <label class="block">
            <span class="mb-1 block text-sm text-[#374151]">纬度 <em class="text-[#A84334] not-italic">*</em></span>
            <input
              v-model.number="form.latitude"
              type="number"
              step="0.000001"
              min="-90"
              max="90"
              class="h-9 w-full rounded-lg border border-[#E3E5E8] px-3 text-sm outline-none focus:border-[#8C5E38]"
            />
          </label>
          <label class="block">
            <span class="mb-1 block text-sm text-[#374151]">经度 <em class="text-[#A84334] not-italic">*</em></span>
            <input
              v-model.number="form.longitude"
              type="number"
              step="0.000001"
              min="-180"
              max="180"
              class="h-9 w-full rounded-lg border border-[#E3E5E8] px-3 text-sm outline-none focus:border-[#8C5E38]"
            />
          </label>
        </div>
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">书中依据 <em class="text-[#A84334] not-italic">*</em></span>
          <textarea
            v-model="form.reason"
            rows="3"
            maxlength="500"
            class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
          ></textarea>
        </label>
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">描述</span>
          <textarea
            v-model="form.description"
            rows="3"
            maxlength="2000"
            class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
          ></textarea>
        </label>
        <div>
          <span class="mb-1 block text-sm text-[#374151]">封面</span>
          <ImageUploader v-model="form.coverUrl" :max="1" />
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
          {{ saving ? '保存中…' : '保存' }}
        </button>
      </template>
    </AdminDrawer>

    <AdminConfirmDialog
      v-model:open="confirmOpen"
      :title="confirmTitle"
      :message="confirmMessage"
      :danger="confirmType === 'status' && pendingRow?.status === 1"
      :loading="updating"
      confirm-text="确认"
      @confirm="confirmAction"
    />
  </div>
</template>
