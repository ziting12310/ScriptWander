<script setup lang="ts">
/**
 * A-07 自建路线审核：待审队列 + 成员查看 + 通过 / 拒绝
 */
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft } from 'lucide-vue-next'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminDrawer from '@/components/admin/AdminDrawer.vue'
import AdminPagination from '@/components/admin/AdminPagination.vue'
import {
  approvePendingRoute,
  fetchAdminRouteDetail,
  fetchPendingRoutes,
  rejectPendingRoute,
} from '@/api/admin'
import { showToast } from '@/composables/useToast'
import { formatDateTime } from '@/utils/datetime'
import type { AdminRouteBrief, AdminRouteDetail } from '@/types'

const list = ref<AdminRouteBrief[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)

const drawerOpen = ref(false)
const detail = ref<AdminRouteDetail | null>(null)
const detailLoading = ref(false)
const activeId = ref<number | null>(null)

const actOpen = ref(false)
const actMode = ref<'approve' | 'reject'>('approve')
const actComment = ref('')
const actRunning = ref(false)

const actTitle = computed(() => (actMode.value === 'approve' ? '通过自建路线' : '拒绝自建路线'))

async function load() {
  loading.value = true
  try {
    const result = await fetchPendingRoutes(page.value, 10)
    list.value = result.list
    total.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '待审路线加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function changePage(next: number) {
  page.value = next
  void load()
}

async function openDetail(row: AdminRouteBrief) {
  activeId.value = row.id
  detail.value = null
  drawerOpen.value = true
  detailLoading.value = true
  try {
    detail.value = await fetchAdminRouteDetail(row.id)
  } catch (error) {
    showToast(error instanceof Error ? error.message : '路线详情加载失败', 'error')
  } finally {
    detailLoading.value = false
  }
}

function openAction(id: number, mode: 'approve' | 'reject') {
  activeId.value = id
  actMode.value = mode
  actComment.value = ''
  actOpen.value = true
}

async function submitAction() {
  if (activeId.value == null) return
  if (actMode.value === 'reject' && !actComment.value.trim()) {
    showToast('拒绝时请填写审核意见', 'error')
    return
  }
  actRunning.value = true
  try {
    if (actMode.value === 'approve') {
      await approvePendingRoute(activeId.value, actComment.value.trim() || undefined)
      showToast('自建路线已通过并发布', 'success')
    } else {
      await rejectPendingRoute(activeId.value, actComment.value.trim())
      showToast('已拒绝该自建路线', 'success')
    }
    actOpen.value = false
    drawerOpen.value = false
    await load()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '审核失败', 'error')
  } finally {
    actRunning.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <RouterLink
      to="/admin/routes"
      class="inline-flex items-center gap-1.5 text-sm text-[#6B7280] no-underline transition-colors hover:text-[#8C5E38]"
    >
      <ArrowLeft class="h-4 w-4" />
      返回路线管理
    </RouterLink>

    <header>
      <h1 class="text-lg font-semibold text-[#1F2937]">自建路线审核</h1>
      <p class="mt-1 text-sm text-[#6B7280]">书友提交的自建路线，有效成员 ≥2 才可通过；拒绝需填写意见。</p>
    </header>

    <section class="rounded-xl border border-[#E3E5E8] bg-white">
      <div class="overflow-x-auto">
        <table class="w-full min-w-[760px] text-sm">
          <thead class="bg-[#FAFBFC] text-left text-xs text-[#6B7280]">
            <tr>
              <th class="px-4 py-2.5 font-medium">路线名称</th>
              <th class="px-4 py-2.5 font-medium">所属作品</th>
              <th class="px-4 py-2.5 font-medium">提交人</th>
              <th class="px-4 py-2.5 font-medium">成员数</th>
              <th class="px-4 py-2.5 font-medium">提交时间</th>
              <th class="px-4 py-2.5 text-right font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in list" :key="row.id" class="border-t border-[#EFF1F3]">
              <td class="px-4 py-3 font-medium text-[#1F2937]">{{ row.name }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.workTitle ?? '—' }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.creatorName ?? '—' }}</td>
              <td class="px-4 py-3 text-[#4B5563]">{{ row.stopCount }}</td>
              <td class="px-4 py-3 text-[#6B7280]">{{ formatDateTime(row.createdAt) }}</td>
              <td class="px-4 py-3 text-right whitespace-nowrap">
                <button class="cursor-pointer border-none bg-transparent text-sm text-[#8C5E38] hover:underline" @click="openDetail(row)">
                  查看
                </button>
                <button class="ml-3 cursor-pointer border-none bg-transparent text-sm text-[#2F6B45] hover:underline" @click="openAction(row.id, 'approve')">
                  通过
                </button>
                <button class="ml-3 cursor-pointer border-none bg-transparent text-sm text-[#A84334] hover:underline" @click="openAction(row.id, 'reject')">
                  拒绝
                </button>
              </td>
            </tr>
            <tr v-if="!loading && list.length === 0">
              <td colspan="6" class="px-4 py-14 text-center text-sm text-[#6B7280]">当前没有待审核的自建路线。</td>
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

    <AdminDrawer v-model:open="drawerOpen" title="路线详情" description="审核时可核对成员顺序与站点备注。">
      <div v-if="detailLoading" class="py-12 text-center text-sm text-[#6B7280]">正在加载路线详情…</div>

      <div v-else-if="detail" class="space-y-4">
        <div>
          <h3 class="text-base font-semibold text-[#1F2937]">{{ detail.name }}</h3>
          <p class="mt-1 text-sm text-[#6B7280]">
            {{ detail.workTitle ?? '未知作品' }} · 共 {{ detail.stops.length }} 站
          </p>
          <p v-if="detail.summary" class="mt-2 rounded-lg bg-[#F7F8F9] px-3 py-2 text-sm leading-6 text-[#4B5563]">
            {{ detail.summary }}
          </p>
        </div>

        <ol class="space-y-2">
          <li
            v-for="(stop, index) in detail.stops"
            :key="stop.locationId"
            class="rounded-lg border border-[#E3E5E8] px-3 py-2.5"
          >
            <div class="flex items-center gap-2">
              <span class="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#F3EDE4] text-xs font-medium text-[#8C5E38]">
                {{ index + 1 }}
              </span>
              <span class="min-w-0 flex-1 truncate text-sm text-[#1F2937]">{{ stop.name ?? `点位 #${stop.locationId}` }}</span>
              <span v-if="stop.offline" class="rounded-full bg-[#FBEAE8] px-2 py-0.5 text-xs text-[#A84334]">已下架</span>
            </div>
            <p v-if="stop.note" class="mt-1.5 text-xs text-[#6B7280]">备注：{{ stop.note }}</p>
          </li>
        </ol>

        <div v-if="detail.reviewComment" class="rounded-lg bg-[#F7F8F9] px-3 py-2 text-sm text-[#4B5563]">
          审核意见：{{ detail.reviewComment }}
        </div>
      </div>

      <template #footer>
        <button
          class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9]"
          @click="drawerOpen = false"
        >
          关闭
        </button>
        <button
          class="h-9 cursor-pointer rounded-lg bg-[#A84334] px-4 text-sm text-white transition-colors hover:bg-[#8F3626]"
          @click="detail && openAction(detail.id, 'reject')"
        >
          拒绝
        </button>
        <button
          class="h-9 cursor-pointer rounded-lg bg-[#2F6B45] px-4 text-sm text-white transition-colors hover:bg-[#265738]"
          @click="detail && openAction(detail.id, 'approve')"
        >
          通过
        </button>
      </template>
    </AdminDrawer>

    <AdminConfirmDialog
      v-model:open="actOpen"
      :title="actTitle"
      :message="actMode === 'approve' ? '通过后路线立即发布，书友可在路线库中看到。' : '拒绝后书友可在「我的路线」中看到审核意见并重新编辑提交。'"
      :danger="actMode === 'reject'"
      :loading="actRunning"
      :confirm-text="actMode === 'approve' ? '确认通过' : '确认拒绝'"
      @confirm="submitAction"
    >
      <label class="mt-4 block">
        <span class="mb-1 block text-sm text-[#374151]">
          审核意见
          <em v-if="actMode === 'reject'" class="text-[#A84334] not-italic">*</em>
          <span v-else class="text-xs text-[#9CA3AF]">（选填）</span>
        </span>
        <textarea
          v-model="actComment"
          rows="3"
          maxlength="500"
          class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
          :placeholder="actMode === 'reject' ? '请说明拒绝原因，将展示给路线创建者' : '可填写通过备注'"
        ></textarea>
      </label>
    </AdminConfirmDialog>
  </div>
</template>
