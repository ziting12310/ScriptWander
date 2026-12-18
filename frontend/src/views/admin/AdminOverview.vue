<script setup lang="ts">
/**
 * A-02 数据概览：概览卡片 + 近 6 月打卡趋势
 */
import { computed, onMounted, ref } from 'vue'
import {
  BookOpen,
  ClipboardCheck,
  MapPin,
  Route as RouteIcon,
  Stamp,
  Users,
} from 'lucide-vue-next'
import { fetchAdminCheckinTrend, fetchAdminOverview } from '@/api/admin'
import { showToast } from '@/composables/useToast'
import type { AdminStatsOverview, CheckinTrendPoint } from '@/types'

const overview = ref<AdminStatsOverview | null>(null)
const trend = ref<CheckinTrendPoint[]>([])
const loading = ref(true)

const cards = computed(() => [
  {
    key: 'works',
    label: '作品数',
    value: overview.value?.workCount ?? 0,
    icon: BookOpen,
    to: '/admin/works',
    hint: '含已下架作品',
  },
  {
    key: 'locations',
    label: '上线点位数',
    value: overview.value?.locationCount ?? 0,
    icon: MapPin,
    to: '/admin/locations',
    hint: '当前可打卡点位',
  },
  {
    key: 'users',
    label: '用户数',
    value: overview.value?.userCount ?? 0,
    icon: Users,
    to: '/admin/users',
    hint: '注册账号总数',
  },
  {
    key: 'checkins',
    label: '打卡总数',
    value: overview.value?.checkinCount ?? 0,
    icon: Stamp,
    hint: '全部有效打卡',
  },
  {
    key: 'pending',
    label: '待审核数',
    value: overview.value?.pendingCount ?? 0,
    icon: ClipboardCheck,
    to: '/admin/reviews',
    hint: `投稿 ${overview.value?.pendingSubmissionCount ?? 0} · 路线 ${overview.value?.pendingRouteCount ?? 0}`,
  },
  {
    key: 'routes',
    label: '已发布路线数',
    value: overview.value?.routeCount ?? 0,
    icon: RouteIcon,
    to: '/admin/routes',
    hint: '官方与自建已发布',
  },
])

const maxTrend = computed(() => Math.max(1, ...trend.value.map((item) => item.count)))

function monthLabel(month: string): string {
  const part = month.split('-')[1]
  return part ? `${Number(part)}月` : month
}

onMounted(async () => {
  try {
    const [stats, points] = await Promise.all([fetchAdminOverview(), fetchAdminCheckinTrend(6)])
    overview.value = stats
    trend.value = points
  } catch (error) {
    showToast(error instanceof Error ? error.message : '概览数据加载失败', 'error')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="space-y-5">
    <header>
      <h1 class="text-lg font-semibold text-[#1F2937]">数据概览</h1>
      <p class="mt-1 text-sm text-[#6B7280]">平台内容与活跃度总览，点击卡片进入对应管理页。</p>
    </header>

    <div v-if="loading" class="rounded-xl border border-[#E3E5E8] bg-white px-5 py-16 text-center text-sm text-[#6B7280]">
      正在加载概览数据…
    </div>

    <template v-else>
      <div class="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
        <component
          :is="card.to ? 'RouterLink' : 'div'"
          v-for="card in cards"
          :key="card.key"
          :to="card.to"
          class="flex items-center gap-4 rounded-xl border border-[#E3E5E8] bg-white px-5 py-4 no-underline transition-colors"
          :class="card.to ? 'hover:border-[#C9BDA6] hover:bg-[#FCFAF7]' : ''"
        >
          <span class="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-[#F3EDE4] text-[#8C5E38]">
            <component :is="card.icon" class="h-5 w-5" />
          </span>
          <div class="min-w-0">
            <p class="text-sm text-[#6B7280]">{{ card.label }}</p>
            <p class="mt-0.5 text-2xl font-semibold text-[#1F2937]">{{ card.value }}</p>
            <p class="mt-0.5 truncate text-xs text-[#9CA3AF]">{{ card.hint }}</p>
          </div>
        </component>
      </div>

      <section class="rounded-xl border border-[#E3E5E8] bg-white p-5">
        <div class="flex flex-wrap items-baseline justify-between gap-2">
          <h2 class="text-sm font-semibold text-[#1F2937]">近 6 月打卡趋势</h2>
          <p class="text-xs text-[#6B7280]">按月统计有效打卡记录</p>
        </div>

        <div class="mt-6 flex h-44 items-end gap-3">
          <div v-for="item in trend" :key="item.month" class="flex h-full flex-1 flex-col items-center justify-end gap-2">
            <span class="text-xs text-[#6B7280]">{{ item.count }}</span>
            <div
              class="w-full max-w-[56px] rounded-t-md bg-[#C9A87C] transition-all"
              :style="{ height: `${Math.max(4, Math.round((item.count / maxTrend) * 100))}%` }"
              :title="`${item.month}：${item.count} 次`"
            ></div>
            <span class="text-xs text-[#4B5563]">{{ monthLabel(item.month) }}</span>
          </div>
        </div>
      </section>

      <section class="flex flex-wrap gap-3">
        <RouterLink
          to="/admin/reviews"
          class="rounded-lg bg-[#8C5E38] px-4 py-2 text-sm text-white no-underline transition-colors hover:bg-[#7A4F2E]"
        >
          处理投稿审核
        </RouterLink>
        <RouterLink
          to="/admin/routes/pending"
          class="rounded-lg border border-[#E3E5E8] bg-white px-4 py-2 text-sm text-[#374151] no-underline transition-colors hover:bg-[#F7F8F9]"
        >
          审核自建路线
        </RouterLink>
        <RouterLink
          to="/admin/works"
          class="rounded-lg border border-[#E3E5E8] bg-white px-4 py-2 text-sm text-[#374151] no-underline transition-colors hover:bg-[#F7F8F9]"
        >
          新建作品
        </RouterLink>
      </section>
    </template>
  </div>
</template>
