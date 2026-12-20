<script setup lang="ts">
/**
 * A-23 打卡管理：打卡不设前置审核，违规内容在这里事后隐藏 / 恢复
 *
 * 隐藏后该打卡不再出现在点位「近期打卡」、个人中心与路线进度聚合中，
 * 同时点位打卡数 -1、热度 -3；恢复时对称回补。
 */
import { onMounted, ref } from 'vue'
import { Search } from 'lucide-vue-next'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import { fetchAdminCheckins, updateAdminCheckinStatus } from '@/api/admin'
import { showToast } from '@/composables/useToast'
import { formatDateTime } from '@/utils/datetime'
import type { AdminCheckin } from '@/types'

const list = ref<AdminCheckin[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const status = ref<'' | '1' | '0'>('')
const loading = ref(false)

const confirmOpen = ref(false)
const pendingRow = ref<AdminCheckin | null>(null)
const updating = ref(false)

async function load() {
  loading.value = true
  try {
    const result = await fetchAdminCheckins({
      keyword: keyword.value.trim() || undefined,
      status: status.value === '' ? undefined : (Number(status.value) as 0 | 1),
      page: page.value,
      size: 10,
    })
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '打卡列表加载失败', 'error')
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

function askToggle(row: AdminCheckin) {
  pendingRow.value = row
  confirmOpen.value = true
}

async function confirmToggle() {
  const row = pendingRow.value
  if (!row) return
  updating.value = true
  try {
    const next = row.status === 1 ? 0 : 1
    await updateAdminCheckinStatus(row.id, next as 0 | 1)
    showToast(next === 0 ? '已隐藏该打卡' : '已恢复该打卡', 'success')
    confirmOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '操作失败', 'error')
  } finally {
    updating.value = false
  }
}

/** 表格里只展示内容摘要，避免长文撑开行高 */
function summary(content: string | null): string {
  if (!content) return '—'
  const text = content.trim()
  return text.length > 42 ? `${text.slice(0, 42)}…` : text
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <header>
      <h1 class="text-lg font-semibold text-[#1F2937]">打卡管理</h1>
      <p class="mt-1 text-sm text-[#6B7280]">
        打卡采用「先发后审」：正常展示，发现违规内容时在此隐藏；隐藏会同步扣减点位打卡数与热度。
      </p>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="flex flex-wrap items-center gap-2 border-b border-[#E3E5E8] px-4 py-3">
        <div class="relative">
          <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
          <input
            v-model="keyword"
            class="h-9 w-64 rounded-lg border border-[#E3E5E8] bg-white pr-3 pl-9 text-sm outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
            placeholder="搜索打卡内容 / 用户名"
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
          <option value="0">已隐藏</option>
        </select>
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="search"
        >
          查询
        </button>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full min-w-[960px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th class="px-4 py-2.5 font-medium">打卡内容</th>
              <th class="px-4 py-2.5 font-medium">作者</th>
              <th class="px-4 py-2.5 font-medium">点位</th>
              <th class="px-4 py-2.5 font-medium">打卡时间</th>
              <th class="px-4 py-2.5 font-medium">点赞</th>
              <th class="px-4 py-2.5 font-medium">状态</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in list" :key="row.id" class="border-t border-[#EFF1F3]">
              <td class="px-4 py-3">
                <div class="flex items-start gap-3">
                  <img
                    v-if="row.images.length"
                    :src="row.images[0]"
                    alt="打卡图片"
                    class="h-10 w-10 shrink-0 rounded object-cover"
                  />
                  <div class="min-w-0">
                    <p class="text-[#1F2937]" :class="row.status === 0 ? 'text-[#9CA3AF]' : ''">
                      {{ summary(row.content) }}
                    </p>
                    <p v-if="row.images.length > 1" class="mt-0.5 text-xs text-[#9CA3AF]">
                      共 {{ row.images.length }} 张图片
                    </p>
                  </div>
                </div>
              </td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.username || '—' }}</td>
              <td class="px-4 py-3">
                <p class="text-[#4B5563]">{{ row.locationName || '—' }}</p>
                <p v-if="row.workTitle" class="mt-0.5 text-xs text-[#9CA3AF]">《{{ row.workTitle }}》</p>
              </td>
              <td class="px-4 py-3 text-[#6B7280]">{{ formatDateTime(row.checkinTime) }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.likeCount }}</td>
              <td class="px-4 py-3">
                <AdminStatusBadge
                  :label="row.status === 1 ? '正常' : '已隐藏'"
                  :tone="row.status === 1 ? 'green' : 'red'"
                />
              </td>
              <td class="px-4 py-3 text-right">
                <button
                  class="cursor-pointer border-none bg-transparent text-sm hover:underline disabled:cursor-not-allowed disabled:opacity-40"
                  :class="row.status === 1 ? 'text-[#A84334]' : 'text-[#2F6B45]'"
                  @click="askToggle(row)"
                >
                  {{ row.status === 1 ? '隐藏' : '恢复' }}
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td colspan="7" class="px-4 py-14 text-center text-sm text-[#6B7280]">暂无符合条件的打卡记录。</td>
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

    <AdminConfirmDialog
      v-model:open="confirmOpen"
      :title="pendingRow?.status === 1 ? '确认隐藏该打卡？' : '确认恢复该打卡？'"
      :message="
        pendingRow?.status === 1
          ? `隐藏后，该打卡将从点位「近期打卡」、作者个人主页与路线进度中移除，点位打卡数 -1。`
          : `恢复后，该打卡重新对外展示，点位打卡数 +1。`
      "
      :danger="pendingRow?.status === 1"
      :loading="updating"
      :confirm-text="pendingRow?.status === 1 ? '确认隐藏' : '确认恢复'"
      @confirm="confirmToggle"
    />
  </div>
</template>
