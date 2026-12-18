<script setup lang="ts">
/**
 * A-03 作品管理：列表 + 搜索 + 新建 / 编辑抽屉 + 上下架
 */
import { onMounted, reactive, ref } from 'vue'
import { Plus, Search } from 'lucide-vue-next'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminDrawer from '@/components/admin/AdminDrawer.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import ImageUploader from '@/components/common/ImageUploader.vue'
import {
  createAdminWork,
  fetchAdminWorks,
  updateAdminWork,
  updateAdminWorkStatus,
} from '@/api/admin'
import { showToast } from '@/composables/useToast'
import { formatDate } from '@/utils/datetime'
import type { AdminWork } from '@/types'

const list = ref<AdminWork[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const status = ref<'' | '1' | '0'>('')
const loading = ref(false)

const drawerOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ title: '', author: '', summary: '', coverUrl: [] as string[] })

const confirmOpen = ref(false)
const pendingRow = ref<AdminWork | null>(null)
const updating = ref(false)

async function load() {
  loading.value = true
  try {
    const result = await fetchAdminWorks({
      keyword: keyword.value.trim() || undefined,
      status: status.value === '' ? undefined : (Number(status.value) as 0 | 1),
      page: page.value,
      size: 10,
    })
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '作品列表加载失败', 'error')
  } finally {
    loading.value = false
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

function openCreate() {
  editingId.value = null
  form.title = ''
  form.author = ''
  form.summary = ''
  form.coverUrl = []
  drawerOpen.value = true
}

function openEdit(row: AdminWork) {
  editingId.value = row.id
  form.title = row.title
  form.author = row.author
  form.summary = row.summary ?? ''
  form.coverUrl = row.coverUrl ? [row.coverUrl] : []
  drawerOpen.value = true
}

async function save() {
  if (!form.title.trim()) {
    showToast('请填写书名', 'error')
    return
  }
  if (!form.author.trim()) {
    showToast('请填写作者', 'error')
    return
  }
  saving.value = true
  const payload = {
    title: form.title.trim(),
    author: form.author.trim(),
    summary: form.summary.trim() || null,
    coverUrl: form.coverUrl[0] ?? null,
  }
  try {
    if (editingId.value == null) {
      await createAdminWork(payload)
      showToast('作品已创建', 'success')
      page.value = 1
    } else {
      await updateAdminWork(editingId.value, payload)
      showToast('作品已更新', 'success')
    }
    drawerOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '保存失败', 'error')
  } finally {
    saving.value = false
  }
}

function askToggle(row: AdminWork) {
  pendingRow.value = row
  confirmOpen.value = true
}

async function confirmToggle() {
  const row = pendingRow.value
  if (!row) return
  updating.value = true
  try {
    await updateAdminWorkStatus(row.id, row.status === 1 ? 0 : 1)
    showToast(row.status === 1 ? '作品已下架' : '作品已上架', 'success')
    confirmOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '操作失败', 'error')
  } finally {
    updating.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <header class="flex flex-wrap items-end justify-between gap-3">
      <div>
        <h1 class="text-lg font-semibold text-[#1F2937]">作品管理</h1>
        <p class="mt-1 text-sm text-[#6B7280]">维护平台收录的文学作品，下架后前台不可见。</p>
      </div>
      <button
        class="flex h-9 cursor-pointer items-center gap-1.5 rounded-lg bg-[#8C5E38] px-4 text-sm text-white transition-colors hover:bg-[#7A4F2E]"
        @click="openCreate"
      >
        <Plus class="h-4 w-4" />
        新建作品
      </button>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="flex flex-wrap items-center gap-2 border-b border-[#E3E5E8] px-4 py-3">
        <div class="relative">
          <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
          <input
            v-model="keyword"
            class="h-9 w-56 rounded-lg border border-[#E3E5E8] bg-white pr-3 pl-9 text-sm outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
            placeholder="搜索书名 / 作者"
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
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="search"
        >
          查询
        </button>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full min-w-[720px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th class="px-4 py-2.5 font-medium">书名</th>
              <th class="px-4 py-2.5 font-medium">作者</th>
              <th class="px-4 py-2.5 font-medium">点位数</th>
              <th class="px-4 py-2.5 font-medium">状态</th>
              <th class="px-4 py-2.5 font-medium">创建时间</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in list" :key="row.id" class="border-t border-[#EFF1F3]">
              <td class="px-4 py-3">
                <div class="flex items-center gap-3">
                  <div class="h-11 w-8 shrink-0 overflow-hidden rounded border border-[#E3E5E8] bg-[#F3F4F6]">
                    <img v-if="row.coverUrl" :src="row.coverUrl" :alt="row.title" class="h-full w-full object-cover" />
                  </div>
                  <span class="font-medium text-[#1F2937]">{{ row.title }}</span>
                </div>
              </td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.author }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.locationCount }}</td>
              <td class="px-4 py-3">
                <AdminStatusBadge
                  :label="row.status === 1 ? '已上线' : '已下架'"
                  :tone="row.status === 1 ? 'green' : 'gray'"
                />
              </td>
              <td class="px-4 py-3 text-[#6B7280]">{{ formatDate(row.createdAt) }}</td>
              <td class="px-4 py-3 text-right whitespace-nowrap">
                <button class="cursor-pointer border-none bg-transparent text-sm text-[#8C5E38] hover:underline" @click="openEdit(row)">
                  编辑
                </button>
                <button
                  class="ml-3 cursor-pointer border-none bg-transparent text-sm hover:underline"
                  :class="row.status === 1 ? 'text-[#A84334]' : 'text-[#2F6B45]'"
                  @click="askToggle(row)"
                >
                  {{ row.status === 1 ? '下架' : '上架' }}
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td colspan="6" class="px-4 py-14 text-center text-sm text-[#6B7280]">暂无作品，点击右上角「新建作品」添加。</td>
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

    <AdminDrawer
      v-model:open="drawerOpen"
      :title="editingId == null ? '新建作品' : '编辑作品'"
      description="作品下架后，前台作品库与作品详情不可访问。"
    >
      <div class="space-y-4">
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">书名 <em class="text-[#A84334] not-italic">*</em></span>
          <input
            v-model="form.title"
            class="h-9 w-full rounded-lg border border-[#E3E5E8] px-3 text-sm outline-none focus:border-[#8C5E38]"
            maxlength="128"
            placeholder="如：江南旧事"
          />
        </label>
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">作者 <em class="text-[#A84334] not-italic">*</em></span>
          <input
            v-model="form.author"
            class="h-9 w-full rounded-lg border border-[#E3E5E8] px-3 text-sm outline-none focus:border-[#8C5E38]"
            maxlength="64"
            placeholder="如：沈砚"
          />
        </label>
        <div>
          <span class="mb-1 block text-sm text-[#374151]">封面</span>
          <ImageUploader v-model="form.coverUrl" :max="1" />
        </div>
        <label class="block">
          <span class="mb-1 block text-sm text-[#374151]">简介</span>
          <textarea
            v-model="form.summary"
            rows="4"
            maxlength="2000"
            class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
            placeholder="作品简介，选填"
          ></textarea>
        </label>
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
      :title="pendingRow?.status === 1 ? '确认下架作品？' : '确认上架作品？'"
      :message="pendingRow?.status === 1 ? `下架「${pendingRow?.title}」后，前台将无法访问该作品及其详情。` : `上架「${pendingRow?.title}」后，前台作品库将重新展示。`"
      :danger="pendingRow?.status === 1"
      :confirm-text="pendingRow?.status === 1 ? '确认下架' : '确认上架'"
      :loading="updating"
      @confirm="confirmToggle"
    />
  </div>
</template>
