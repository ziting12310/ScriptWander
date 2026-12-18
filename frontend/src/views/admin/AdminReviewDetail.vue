<script setup lang="ts">
/**
 * A-04 投稿审核详情：完整信息 + 相似点位 + 通过 / 拒绝
 */
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft, MapPin } from 'lucide-vue-next'
import { useRoute, useRouter } from 'vue-router'
import AdminConfirmDialog from '@/components/admin/AdminConfirmDialog.vue'
import AdminStatusBadge from '@/components/admin/AdminStatusBadge.vue'
import MiniMap from '@/components/map/MiniMap.vue'
import { approveAdminSubmission, fetchAdminSubmission, rejectAdminSubmission } from '@/api/admin'
import { showToast } from '@/composables/useToast'
import { formatDateTime } from '@/utils/datetime'
import type { AdminSubmissionDetail } from '@/types'

const route = useRoute()
const router = useRouter()

const detail = ref<AdminSubmissionDetail | null>(null)
const loading = ref(true)
const comment = ref('')
const confirmOpen = ref(false)
const action = ref<'approve' | 'reject'>('approve')
const submitting = ref(false)

const submissionId = computed(() => Number(route.params.id))

const statusMeta = computed(() => {
  const status = detail.value?.status
  if (status === 0) return { label: '待审核', tone: 'amber' as const }
  if (status === 1) return { label: '已通过', tone: 'green' as const }
  if (status === 2) return { label: '已拒绝', tone: 'red' as const }
  return { label: '已撤回', tone: 'gray' as const }
})

async function load() {
  loading.value = true
  try {
    detail.value = await fetchAdminSubmission(submissionId.value)
  } catch (error) {
    showToast(error instanceof Error ? error.message : '投稿详情加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function openConfirm(next: 'approve' | 'reject') {
  if (next === 'reject' && !comment.value.trim()) {
    showToast('拒绝时请填写审核意见', 'error')
    return
  }
  action.value = next
  confirmOpen.value = true
}

async function submit() {
  submitting.value = true
  try {
    if (action.value === 'approve') {
      const result = await approveAdminSubmission(submissionId.value, comment.value.trim() || undefined)
      showToast(`审核通过，已生成点位 #${result.locationId}`, 'success')
    } else {
      await rejectAdminSubmission(submissionId.value, comment.value.trim())
      showToast('已拒绝该投稿', 'success')
    }
    confirmOpen.value = false
    await router.push('/admin/reviews')
  } catch (error) {
    showToast(error instanceof Error ? error.message : '审核失败', 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <RouterLink
      to="/admin/reviews"
      class="inline-flex items-center gap-1.5 text-sm text-[#6B7280] no-underline transition-colors hover:text-[#8C5E38]"
    >
      <ArrowLeft class="h-4 w-4" />
      返回审核列表
    </RouterLink>

    <div v-if="loading" class="rounded-xl border border-[#E3E5E8] bg-white px-5 py-16 text-center text-sm text-[#6B7280]">
      正在加载投稿详情…
    </div>

    <div v-else-if="detail" class="grid gap-4 lg:grid-cols-[minmax(0,1fr)_320px]">
      <div class="space-y-4">
        <section class="rounded-xl border border-[#E3E5E8] bg-white p-5">
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h1 class="text-lg font-semibold text-[#1F2937]">{{ detail.name }}</h1>
              <p class="mt-1 text-sm text-[#6B7280]">
                {{ detail.workTitle ?? '未知作品' }} · 投稿人 {{ detail.submitterName ?? '—' }}
              </p>
            </div>
            <AdminStatusBadge :label="statusMeta.label" :tone="statusMeta.tone" />
          </div>

          <dl class="mt-5 grid gap-x-6 gap-y-3 text-sm sm:grid-cols-2">
            <div>
              <dt class="text-xs text-[#9CA3AF]">提交时间</dt>
              <dd class="mt-0.5 text-[#374151]">{{ formatDateTime(detail.createdAt) }}</dd>
            </div>
            <div>
              <dt class="text-xs text-[#9CA3AF]">坐标</dt>
              <dd class="mt-0.5 flex items-center gap-1 text-[#374151]">
                <MapPin class="h-3.5 w-3.5 text-[#8C5E38]" />
                {{ detail.latitude }}, {{ detail.longitude }}
              </dd>
            </div>
            <div v-if="detail.reviewerName">
              <dt class="text-xs text-[#9CA3AF]">审核人</dt>
              <dd class="mt-0.5 text-[#374151]">{{ detail.reviewerName }} · {{ formatDateTime(detail.reviewedAt) }}</dd>
            </div>
          </dl>

          <div class="mt-5 h-48 overflow-hidden rounded-lg border border-[#E3E5E8]">
            <MiniMap :latitude="detail.latitude" :longitude="detail.longitude" />
          </div>
        </section>

        <section class="rounded-xl border border-[#E3E5E8] bg-white p-5">
          <h2 class="text-sm font-semibold text-[#1F2937]">书中依据</h2>
          <p class="mt-2 text-sm leading-6 whitespace-pre-line text-[#374151]">{{ detail.reason }}</p>

          <template v-if="detail.description">
            <h2 class="mt-5 text-sm font-semibold text-[#1F2937]">补充描述</h2>
            <p class="mt-2 text-sm leading-6 whitespace-pre-line text-[#4B5563]">{{ detail.description }}</p>
          </template>

          <h2 class="mt-5 text-sm font-semibold text-[#1F2937]">佐证图片</h2>
          <div v-if="detail.images.length" class="mt-2 grid grid-cols-3 gap-3 sm:grid-cols-4">
            <a
              v-for="url in detail.images"
              :key="url"
              :href="url"
              target="_blank"
              rel="noreferrer"
              class="aspect-square overflow-hidden rounded-lg border border-[#E3E5E8] bg-[#F3F4F6]"
            >
              <img :src="url" alt="佐证图片" class="h-full w-full object-cover" />
            </a>
          </div>
          <p v-else class="mt-2 text-sm text-[#9CA3AF]">投稿人未上传图片。</p>
        </section>

        <section class="rounded-xl border border-[#E3E5E8] bg-white p-5">
          <h2 class="text-sm font-semibold text-[#1F2937]">附近已有点位</h2>
          <ul v-if="detail.similar.length" class="mt-3 divide-y divide-[#EFF1F3] text-sm">
            <li v-for="item in detail.similar" :key="item.id" class="flex items-center justify-between py-2">
              <span class="text-[#374151]">{{ item.name }}</span>
              <span class="text-[#6B7280]">约 {{ Math.round(item.distance) }} 米</span>
            </li>
          </ul>
          <p v-else class="mt-2 text-sm text-[#9CA3AF]">附近暂无已有点位。</p>
        </section>
      </div>

      <aside class="space-y-4">
        <section v-if="detail.status === 0" class="rounded-xl border border-[#E3E5E8] bg-white p-5">
          <h2 class="text-sm font-semibold text-[#1F2937]">审核操作</h2>
          <p class="mt-1 text-xs text-[#6B7280]">通过后将自动生成上线点位并关联作品。</p>

          <label class="mt-4 block">
            <span class="mb-1 block text-sm text-[#374151]">审核意见</span>
            <textarea
              v-model="comment"
              rows="4"
              maxlength="500"
              class="w-full resize-y rounded-lg border border-[#E3E5E8] px-3 py-2 text-sm outline-none focus:border-[#8C5E38]"
              placeholder="通过时选填；拒绝时必填"
            ></textarea>
          </label>

          <div class="mt-4 flex gap-3">
            <button
              class="h-9 flex-1 cursor-pointer rounded-lg bg-[#2F6B45] text-sm text-white transition-colors hover:bg-[#265738]"
              @click="openConfirm('approve')"
            >
              通过
            </button>
            <button
              class="h-9 flex-1 cursor-pointer rounded-lg bg-[#A84334] text-sm text-white transition-colors hover:bg-[#8F3626]"
              @click="openConfirm('reject')"
            >
              拒绝
            </button>
          </div>
        </section>

        <section v-else class="rounded-xl border border-[#E3E5E8] bg-white p-5">
          <h2 class="text-sm font-semibold text-[#1F2937]">审核结果</h2>
          <p class="mt-2 text-sm text-[#374151]">该投稿{{ statusMeta.label }}，无需再次处理。</p>
          <p v-if="detail.reviewComment" class="mt-3 rounded-lg bg-[#F7F8F9] px-3 py-2 text-sm text-[#4B5563]">
            意见：{{ detail.reviewComment }}
          </p>
        </section>
      </aside>
    </div>

    <AdminConfirmDialog
      v-model:open="confirmOpen"
      :title="action === 'approve' ? '确认通过该投稿？' : '确认拒绝该投稿？'"
      :message="action === 'approve' ? '通过后将立即生成上线点位，前台地图与作品页可见。' : '拒绝后投稿人可在「我的投稿」中看到审核意见。'"
      :danger="action === 'reject'"
      :loading="submitting"
      :confirm-text="action === 'approve' ? '确认通过' : '确认拒绝'"
      @confirm="submit"
    />
  </div>
</template>
