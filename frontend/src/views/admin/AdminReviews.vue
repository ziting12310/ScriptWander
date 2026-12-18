<script setup lang="ts">
/**
 * A-04 投稿审核列表：待审队列、状态筛选、批量通过 / 拒绝
 */
import { computed, onMounted, ref } from 'vue'
import { Search } from 'lucide-vue-next'
import { useRouter } from 'vue-router'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import { batchReviewAdminSubmissions, fetchAdminSubmissions } from '@/api/admin'
import { showToast } from '@/composables/useToast'
import { formatDateTime } from '@/utils/datetime'
import type { AdminSubmission, SubmissionStatus } from '@/types'

const router = useRouter()

const STATUS_TABS: { value: SubmissionStatus; label: string }[] = [
  { value: 0, label: '待审核' },
  { value: 1, label: '已通过' },
  { value: 2, label: '已拒绝' },
  { value: 3, label: '已撤回' },
]

const list = ref<AdminSubmission[]>([])
const total = ref(0)
const page = ref(1)
const status = ref<SubmissionStatus>(0)
const keyword = ref('')
const loading = ref(false)
const selected = ref<number[]>([])

const batchOpen = ref(false)
const batchAction = ref<'approve' | 'reject'>('approve')
const batchComment = ref('')
const batchRunning = ref(false)

const allChecked = computed(() => list.value.length > 0 && selected.value.length === list.value.length)
const pendingMode = computed(() => status.value === 0)

async function load() {
  loading.value = true
  selected.value = []
  try {
    const result = await fetchAdminSubmissions({
      status: status.value,
      keyword: keyword.value.trim() || undefined,
      page: page.value,
      size: 10,
    })
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '投稿列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function switchStatus(next: SubmissionStatus) {
  status.value = next
  page.value = 1
  void load()
}

function search() {
  page.value = 1
  void load()
}

function changePage(next: number) {
  page.value = next
  void load()
}

function toggleAll() {
  selected.value = allChecked.value ? [] : list.value.map((item) => item.id)
}

function toggleOne(id: number) {
  selected.value = selected.value.includes(id)
    ? selected.value.filter((item) => item !== id)
    : [...selected.value, id]
}

function openDetail(id: number) {
  void router.push(`/admin/reviews/${id}`)
}

function openBatch(action: 'approve' | 'reject') {
  if (selected.value.length === 0) {
    showToast('请先勾选要审核的投稿', 'error')
    return
  }
  batchAction.value = action
  batchComment.value = ''
  batchOpen.value = true
}

async function submitBatch() {
  if (batchAction.value === 'reject' && !batchComment.value.trim()) {
    showToast('拒绝时请填写审核意见', 'error')
    return
  }
  batchRunning.value = true
  try {
    const result = await batchReviewAdminSubmissions({
      ids: selected.value,
      action: batchAction.value,
      comment: batchComment.value.trim() || undefined,
    })
    showToast(
      `批量审核完成：成功 ${result.successCount} 条${result.failIds.length ? `，失败 ${result.failIds.length} 条` : ''}`,
      result.failIds.length ? 'info' : 'success',
    )
    batchOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '批量审核失败', 'error')
  } finally {
    batchRunning.value = false
  }
}

function statusBadge(item: AdminSubmission): { label: string; tone: 'amber' | 'green' | 'red' | 'gray' } {
  if (item.status === 0) return { label: '待审核', tone: 'amber' }
  if (item.status === 1) return { label: '已通过', tone: 'green' }
  if (item.status === 2) return { label: '已拒绝', tone: 'red' }
  return { label: '已撤回', tone: 'gray' }
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <header>
      <h1 class="text-lg font-semibold text-[#1F2937]">投稿审核</h1>
      <p class="mt-1 text-sm text-[#6B7280]">审核书友提交的点位线索，通过后自动生成上线点位。</p>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="flex flex-wrap items-center justify-between gap-3 border-b border-[#E3E5E8] px-4 py-3">
        <div class="flex flex-wrap gap-1">
          <button
            v-for="tab in STATUS_TABS"
            :key="tab.value"
            class="cursor-pointer rounded-lg px-3 py-1.5 text-sm transition-colors"
            :class="
              status === tab.value
                ? 'bg-[#F3EDE4] font-medium text-[#8C5E38]'
                : 'bg-transparent text-[#4B5563] hover:bg-[#F7F8F9]'
            "
            @click="switchStatus(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>

        <div class="flex items-center gap-2">
          <div class="relative">
            <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
            <input
              v-model="keyword"
              class="h-9 w-52 rounded-lg border border-[#E3E5E8] bg-white pr-3 pl-9 text-sm outline-none placeholder:text-[#9CA3AF] focus:border-[#8C5E38]"
              placeholder="搜索点位名称"
              @keyup.enter="search"
            />
          </div>
          <button
            class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
            @click="search"
          >
            查询
          </button>
        </div>
      </div>

      <div v-if="pendingMode" class="flex flex-wrap items-center gap-3 border-b border-[#EFF1F3] bg-[#FCFAF7] px-4 py-2 text-sm text-[#4B5563]">
        <span>已选 {{ selected.length }} 条</span>
        <button
          class="cursor-pointer rounded-lg bg-[#2F6B45] px-3 py-1 text-xs text-white transition-colors hover:bg-[#265738] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="selected.length === 0"
          @click="openBatch('approve')"
        >
          批量通过
        </button>
        <button
          class="cursor-pointer rounded-lg bg-[#A84334] px-3 py-1 text-xs text-white transition-colors hover:bg-[#8F3626] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="selected.length === 0"
          @click="openBatch('reject')"
        >
          批量拒绝
        </button>
        <span class="text-xs text-[#9CA3AF]">拒绝需填写审核意见；单条审核请进入详情页。</span>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full min-w-[760px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th v-if="pendingMode" class="w-10 px-4 py-2.5">
                <input
                  type="checkbox"
                  class="h-4 w-4 cursor-pointer accent-[#8C5E38]"
                  :checked="allChecked"
                  aria-label="全选"
                  @change="toggleAll"
                />
              </th>
              <th class="px-4 py-2.5 font-medium">点位名称</th>
              <th class="px-4 py-2.5 font-medium">所属作品</th>
              <th class="px-4 py-2.5 font-medium">投稿人</th>
              <th class="px-4 py-2.5 font-medium">提交时间</th>
              <th class="px-4 py-2.5 font-medium">状态</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="row in list"
              :key="row.id"
              class="cursor-pointer border-t border-[#EFF1F3] transition-colors hover:bg-[#FCFAF7]"
              @click="openDetail(row.id)"
            >
              <td v-if="pendingMode" class="px-4 py-3" @click.stop>
                <input
                  type="checkbox"
                  class="h-4 w-4 cursor-pointer accent-[#8C5E38]"
                  :checked="selected.includes(row.id)"
                  :aria-label="`选择 ${row.name}`"
                  @change="toggleOne(row.id)"
                />
              </td>
              <td class="px-4 py-3 font-medium text-[#1F2937]">{{ row.name }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.workTitle ?? '—' }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.submitterName ?? '—' }}</td>
              <td class="px-4 py-3 text-[#6B7280]">{{ formatDateTime(row.createdAt) }}</td>
              <td class="px-4 py-3">
                <AdminStatusBadge :label="statusBadge(row).label" :tone="statusBadge(row).tone" />
              </td>
              <td class="px-4 py-3 text-right">
                <button class="cursor-pointer border-none bg-transparent text-sm text-[#8C5E38] hover:underline" @click.stop="openDetail(row.id)">
                  查看详情
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td :colspan="pendingMode ? 7 : 6" class="px-4 py-14 text-center text-sm text-[#6B7280]">
                暂无投稿记录。
              </td>
            </tr>
            <tr v-if="loading">
              <td :colspan="pendingMode ? 7 : 6" class="px-4 py-14 text-center text-sm text-[#6B7280]">加载中…</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="border-t border-[#E3E5E8] px-4 py-3">
        <AdminPagination :page="page" :size="10" :total="total" @update:page="changePage" />
      </div>
    </section>

    <AdminConfirmDialog
      v-model:open="batchOpen"
      :title="batchAction === 'approve' ? '批量通过投稿' : '批量拒绝投稿'"
      :message="`将对已选 ${selected.length} 条投稿执行${batchAction === 'approve' ? '通过' : '拒绝'}操作，结果逐条返回。`"
      :danger="batchAction === 'reject'"
      :loading="batchRunning"
      :confirm-text="batchAction === 'approve' ? '确认通过' : '确认拒绝'"
      @confirm="submitBatch"
    >
      <label class="mt-4 block">
        <span class="mb-1 block text-sm text-[#374151]">
          审核意见
          <em v-if="batchAction === 'reject'" class="text-[#A84334] not-italic">*</em>
          <span v-else class="text-xs text-[#9CA3AF]">（选填）</span>
        </span>
        <textarea
          v-model="batchComment"
          rows="3"
          maxlength="500"
          class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
          :placeholder="batchAction === 'reject' ? '请说明拒绝原因，将展示给投稿人' : '可填写通过备注'"
        ></textarea>
      </label>
    </AdminConfirmDialog>
  </div>
</template>
