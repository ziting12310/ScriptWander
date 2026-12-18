<script setup lang="ts">
/**
 * A-06 用户管理：列表、封禁 / 解禁（二次确认）
 */
import { onMounted, ref } from 'vue'
import { Search } from 'lucide-vue-next'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import { fetchAdminUsers, updateAdminUserStatus } from '@/api/admin'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'
import { formatDateTime } from '@/utils/datetime'
import type { AdminUser } from '@/types'

const { user } = useAuth()

const list = ref<AdminUser[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const status = ref<'' | '1' | '0'>('')
const loading = ref(false)

const confirmOpen = ref(false)
const pendingRow = ref<AdminUser | null>(null)
const updating = ref(false)

async function load() {
  loading.value = true
  try {
    const result = await fetchAdminUsers({
      keyword: keyword.value.trim() || undefined,
      status: status.value === '' ? undefined : (Number(status.value) as 0 | 1),
      page: page.value,
      size: 10,
    })
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '用户列表加载失败', 'error')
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

function askToggle(row: AdminUser) {
  if (row.id === user.value?.id) {
    showToast('不能封禁当前登录的管理员账号', 'error')
    return
  }
  pendingRow.value = row
  confirmOpen.value = true
}

async function confirmToggle() {
  const row = pendingRow.value
  if (!row) return
  updating.value = true
  try {
    const next = row.status === 1 ? 0 : 1
    await updateAdminUserStatus(row.id, next as 0 | 1)
    showToast(next === 0 ? `已封禁 ${row.username}` : `已解禁 ${row.username}`, 'success')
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
    <header>
      <h1 class="text-lg font-semibold text-[#1F2937]">用户管理</h1>
      <p class="mt-1 text-sm text-[#6B7280]">查看注册用户与活跃数据，封禁后该用户已登录会话立即失效。</p>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="flex flex-wrap items-center gap-2 border-b border-[#E3E5E8] px-4 py-3">
        <div class="relative">
          <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
          <input
            v-model="keyword"
            class="h-9 w-56 rounded-lg border border-[#E3E5E8] bg-white pr-3 pl-9 text-sm outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
            placeholder="搜索用户名 / 邮箱"
            @keyup.enter="search"
          />
        </div>
        <select
          v-model="status"
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-3 text-sm outline-none focus:border-[#8C5E38]"
          @change="search"
        >
          <option value="">全部状态</option>
          <option value="1">正常</option>
          <option value="0">已封禁</option>
        </select>
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="search"
        >
          查询
        </button>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full min-w-[860px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th class="px-4 py-2.5 font-medium">用户名</th>
              <th class="px-4 py-2.5 font-medium">邮箱</th>
              <th class="px-4 py-2.5 font-medium">角色</th>
              <th class="px-4 py-2.5 font-medium">状态</th>
              <th class="px-4 py-2.5 font-medium">投稿数</th>
              <th class="px-4 py-2.5 font-medium">打卡数</th>
              <th class="px-4 py-2.5 font-medium">注册时间</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in list" :key="row.id" class="border-t border-[#EFF1F3]">
              <td class="px-4 py-3 font-medium text-[#1F2937]">
                {{ row.username }}
                <span v-if="row.id === user?.id" class="ml-1 text-xs text-[#9CA3AF]">（当前账号）</span>
              </td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.email }}</td>
              <td class="px-4 py-3">
                <AdminStatusBadge :label="row.role === 'ADMIN' ? '管理员' : '书友'" :tone="row.role === 'ADMIN' ? 'blue' : 'gray'" />
              </td>
              <td class="px-4 py-3">
                <AdminStatusBadge :label="row.status === 1 ? '正常' : '已封禁'" :tone="row.status === 1 ? 'green' : 'red'" />
              </td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.submissionCount }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.checkinCount }}</td>
              <td class="px-4 py-3 text-[#6B7280]">{{ formatDateTime(row.createdAt) }}</td>
              <td class="px-4 py-3 text-right">
                <button
                  class="cursor-pointer border-none bg-transparent text-sm hover:underline disabled:cursor-not-allowed disabled:opacity-40"
                  :class="row.status === 1 ? 'text-[#A84334]' : 'text-[#2F6B45]'"
                  :disabled="row.id === user?.id"
                  @click="askToggle(row)"
                >
                  {{ row.status === 1 ? '封禁' : '解禁' }}
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td colspan="8" class="px-4 py-14 text-center text-sm text-[#6B7280]">暂无符合条件的用户。</td>
            </tr>
            <tr v-if="loading">
              <td colspan="8" class="px-4 py-14 text-center text-sm text-[#6B7280]">加载中…</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="border-t border-[#E3E5E8] px-4 py-3">
        <AdminPagination :page="page" :size="10" :total="total" @update:page="changePage" />
      </div>
    </section>

    <AdminConfirmDialog
      v-model:open="confirmOpen"
      :title="pendingRow?.status === 1 ? '确认封禁该用户？' : '确认解禁该用户？'"
      :message="
        pendingRow?.status === 1
          ? `封禁「${pendingRow?.username}」后，其登录会话立即失效，且无法再次登录与投稿、打卡。`
          : `解禁「${pendingRow?.username}」后，该用户可重新登录使用平台功能。`
      "
      :danger="pendingRow?.status === 1"
      :loading="updating"
      :confirm-text="pendingRow?.status === 1 ? '确认封禁' : '确认解禁'"
      @confirm="confirmToggle"
    />
  </div>
</template>
