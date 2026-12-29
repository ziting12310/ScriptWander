<script setup lang="ts">
/**
 * P-11 路线详情页
 * 数据：GET /routes/{id}（游客可访问，登录后返回 checked）
 * 约束：路线不是打卡对象，页面不提供「对路线打卡」；完成度由各站打卡实时聚合。
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CheckCircle2, ChevronDown, ChevronUp, Loader2, MapPin, Navigation, Route as RouteIcon } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FavoriteButton from '@/components/common/FavoriteButton.vue'
import { fetchRouteDetail } from '@/api/routes'
import { ApiError } from '@/api/http'
import { useAuth } from '@/composables/useAuth'
import type { RouteDetail } from '@/types'

const route = useRoute()
const router = useRouter()
const { isLoggedIn } = useAuth()

const detail = ref<RouteDetail | null>(null)
const loading = ref(true)
const errorMessage = ref('')
const summaryExpanded = ref(false)

const id = computed(() => Number(route.params.id))
const stops = computed(() => detail.value?.stops ?? [])
const totalStops = computed(() => stops.value.length)
const completedStops = computed(() => stops.value.filter((stop) => stop.checked).length)
const percent = computed(() =>
  totalStops.value ? Math.round((completedStops.value / totalStops.value) * 100) : 0,
)
const summaryLong = computed(() => (detail.value?.summary?.length ?? 0) > 80)
const firstStop = computed(() => stops.value[0] ?? null)

async function load() {
  if (!Number.isFinite(id.value)) return
  loading.value = true
  errorMessage.value = ''
  summaryExpanded.value = false
  try {
    detail.value = await fetchRouteDetail(id.value)
  } catch (error) {
    detail.value = null
    errorMessage.value = error instanceof ApiError ? error.message : '路线加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

/** 进入站点详情：带上当前路线 id，详情页可展示上一站 / 下一站并保持路线上下文 */
function openLocation(locationId: number) {
  const query = Number.isFinite(id.value) && id.value > 0 ? { routeId: String(id.value) } : undefined
  void router.push({ path: `/locations/${locationId}`, query })
}

/** 收藏结果回写详情（后端返回最新计数） */
function applyFavorite(state: { favorited: boolean; favoriteCount: number }) {
  if (!detail.value) return
  detail.value.favorited = state.favorited
  detail.value.favoriteCount = state.favoriteCount
}

/** 前往地图：把整条路线的成员点位串联成一条轨迹展示 */
function goMap() {
  if (!stops.value.length) {
    void router.push('/')
    return
  }
  void router.push({ path: '/', query: { routeId: String(id.value) } })
}

function startRoute() {
  const target = firstStop.value
  if (!target) return
  openLocation(target.locationId)
}

function formatCoord(value: number | null): string {
  return value == null ? '—' : value.toFixed(4)
}

onMounted(load)
watch(id, load)
</script>

<template>
  <PageLayout back-to="/routes" show-tabbar>
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在展开路线…
    </div>

    <EmptyState v-else-if="!detail" title="路线不存在或未发布" :description="errorMessage">
      <RouterLink
        to="/routes"
        class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        返回路线列表
      </RouterLink>
    </EmptyState>

    <template v-else>
      <!-- 顶部 -->
      <header class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <div class="flex flex-wrap items-center gap-2">
          <h1 class="font-display text-[24px] leading-tight text-[#2C2620]">{{ detail.name }}</h1>
          <span
            class="rounded-[2px] px-1.5 py-0.5 text-[11px]"
            :class="detail.sourceType === 1 ? 'bg-[#B0472F]/10 text-[#B0472F]' : 'bg-[#3C4F4E]/10 text-[#3C4F4E]'"
          >
            {{ detail.sourceType === 1 ? '官方路线' : '书友自建' }}
          </span>
          <span class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]">
            {{ totalStops }} 个站点
          </span>
        </div>

        <p v-if="detail.workTitle" class="mt-2 text-[13px] text-[#7C746A]">
          关联作品：
          <RouterLink
            :to="`/works/${detail.workId}`"
            class="text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
          >
            《{{ detail.workTitle }}》
          </RouterLink>
        </p>

        <p v-if="detail.creatorId" class="mt-2 text-[13px] text-[#7C746A]">
          编排者：
          <RouterLink
            :to="`/users/${detail.creatorId}`"
            class="text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
          >
            {{ detail.creatorName || '这位书友' }}
          </RouterLink>
        </p>

        <p
          v-if="detail.summary"
          class="mt-3 border-l-2 border-[#B0472F]/40 pl-3 text-[13px] leading-[24px] text-[#5A625F]"
          :class="summaryExpanded ? '' : 'line-clamp-2'"
        >
          {{ detail.summary }}
        </p>
        <button
          v-if="summaryLong"
          class="mt-1 flex items-center gap-0.5 text-[12px] text-[#3C4F4E] transition-opacity hover:opacity-70"
          @click="summaryExpanded = !summaryExpanded"
        >
          <component :is="summaryExpanded ? ChevronUp : ChevronDown" class="h-3.5 w-3.5" />
          {{ summaryExpanded ? '收起介绍' : '展开介绍' }}
        </button>

        <!-- 收藏 + 完成度 -->
        <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
          <FavoriteButton
            variant="solid"
            :route-id="detail.id"
            :favorite-count="detail.favoriteCount ?? 0"
            :favorited="detail.favorited ?? false"
            @change="applyFavorite"
          />
          <span class="text-[11px] text-[#9AA29C]">收藏后可在你的主页「收藏」查看</span>
        </div>

        <!-- 完成度 -->
        <div class="mt-4 rounded-xl border border-[#E4DCCB] bg-[#F8F4EC] px-4 py-3">
          <template v-if="isLoggedIn">
            <div class="flex items-center justify-between text-[12px] text-[#5A625F]">
              <span>我的完成度</span>
              <span class="text-[#B0472F]">已完成 {{ completedStops }} / {{ totalStops }}</span>
            </div>
            <div class="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-[#E8E0CF]">
              <div
                class="h-full rounded-full bg-[#B0472F] transition-all"
                :style="{ width: `${percent}%` }"
              ></div>
            </div>
          </template>
          <p v-else class="flex items-center justify-between gap-3 text-[12px] text-[#7C746A]">
            <span>本路线共 {{ totalStops }} 站</span>
            <RouterLink
              :to="{ path: '/login', query: { redirect: `/routes/${id}` } }"
              class="text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
            >
              登录后查看我的完成度
            </RouterLink>
          </p>
        </div>

        <div class="mt-4 flex flex-wrap gap-2">
          <button
            class="flex cursor-pointer items-center gap-1.5 rounded-full bg-[#2C2620] px-5 py-2 text-[13px] text-[#F8F4EC] transition-colors hover:bg-[#443C32] disabled:cursor-not-allowed disabled:opacity-40"
            :disabled="!firstStop"
            @click="startRoute"
          >
            <RouteIcon class="h-3.5 w-3.5" />
            从第一站开始
          </button>
          <button
            class="flex cursor-pointer items-center gap-1.5 rounded-full border border-[#D9D0BE] px-5 py-2 text-[13px] text-[#3B342C] transition-colors hover:bg-[#EFE9DC] disabled:cursor-not-allowed disabled:opacity-40"
            :disabled="!firstStop"
            @click="goMap"
          >
            <Navigation class="h-3.5 w-3.5" />
            前往地图
          </button>
        </div>
      </header>

      <!-- 成员序列 -->
      <section class="mt-5">
        <div class="mb-3 flex items-baseline justify-between">
          <h2 class="font-display text-[17px] text-[#2C2620]">成员序列</h2>
          <span class="text-[11px] text-[#9AA29C]">按顺序走访，逐站打卡</span>
        </div>

        <ol v-if="stops.length" class="relative space-y-3 border-l border-dashed border-[#D9D0BE] pl-5">
          <li v-for="stop in stops" :key="stop.locationId" class="relative">
            <span
              class="absolute top-4 -left-[31px] flex h-6 w-6 items-center justify-center rounded-full border text-[11px]"
              :class="
                stop.checked
                  ? 'border-[#4F7A5A] bg-[#4F7A5A] text-[#F8F4EC]'
                  : 'border-[#D9D0BE] bg-[#F8F4EC] text-[#7C746A]'
              "
            >
              {{ stop.order }}
            </span>

            <button
              class="w-full cursor-pointer rounded-xl border px-4 py-3 text-left transition-colors"
              :class="
                stop.offline
                  ? 'cursor-not-allowed border-[#E4DCCB] bg-[#F3EEE4] opacity-70'
                  : 'border-[#E4DCCB] bg-[#FBF8F1] hover:border-[#3C4F4E]'
              "
              :disabled="Boolean(stop.offline)"
              @click="openLocation(stop.locationId)"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="font-display text-[15px] text-[#2C2620]">
                  {{ stop.name || '点位已下架' }}
                </span>
                <span
                  v-if="stop.offline"
                  class="rounded-[2px] bg-[#9AA29C]/15 px-1.5 py-0.5 text-[11px] text-[#7C746A]"
                >
                  已暂取下架
                </span>
                <span
                  v-else-if="isLoggedIn"
                  class="flex items-center gap-0.5 rounded-[2px] px-1.5 py-0.5 text-[11px]"
                  :class="
                    stop.checked
                      ? 'bg-[#4F7A5A]/12 text-[#4F7A5A]'
                      : 'bg-[#9AA29C]/15 text-[#7C746A]'
                  "
                >
                  <CheckCircle2 v-if="stop.checked" class="h-3 w-3" />
                  {{ stop.checked ? '已打卡' : '未打卡' }}
                </span>
                <span class="ml-auto flex items-center gap-1 font-mono text-[11px] text-[#9AA29C]">
                  <MapPin class="h-3 w-3" />
                  {{ formatCoord(stop.latitude) }}, {{ formatCoord(stop.longitude) }}
                </span>
              </div>
              <p v-if="stop.note" class="mt-1 text-[12px] leading-5 text-[#5A625F]">{{ stop.note }}</p>
            </button>
          </li>
        </ol>

        <EmptyState
          v-else
          title="该路线暂无有效站点"
          description="路线成员点位可能已全部下架，先去地图看看其他地点吧。"
        >
          <RouterLink
            to="/"
            class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
          >
            回到地图
          </RouterLink>
        </EmptyState>
      </section>
    </template>
  </PageLayout>
</template>
