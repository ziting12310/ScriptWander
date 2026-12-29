<script setup lang="ts">
/**
 * P-03 点位详情页
 * 数据：GET /locations/{id} + GET /locations/{id}/checkins（分页）
 * 约束：打卡入口仅「点位已上线 + 已登录」展示；下架点位由后端返回 404
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Camera, ChevronLeft, ChevronRight, Copy, Crosshair, Loader2, MapPin, Route as RouteIcon } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import MiniMap from '@/components/map/MiniMap.vue'
import LikeButton from '@/components/common/LikeButton.vue'
import { fetchLocationCheckins, fetchLocationDetail } from '@/api/locations'
import { fetchRouteDetail } from '@/api/routes'
import { ApiError } from '@/api/http'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'
import type { Checkin, LocationDetail, RouteDetail, RouteStop } from '@/types'

const PAGE_SIZE = 5

const route = useRoute()
const router = useRouter()
const { isLoggedIn, isAdmin } = useAuth()

const detail = ref<LocationDetail | null>(null)
const loading = ref(true)
const errorMessage = ref('')

const checkins = ref<Checkin[]>([])
const totalCheckins = ref(0)
const page = ref(1)
const loadingMore = ref(false)
const copied = ref(false)

const id = computed(() => Number(route.params.id))
const tags = computed(() => detail.value?.tags ?? [])
const works = computed(() => detail.value?.works ?? [])
const hasMore = computed(() => checkins.value.length < totalCheckins.value)

/** 路线走访上下文：从路线进入点位时 URL 带 routeId，用于展示上一站 / 下一站导航 */
const routeId = computed(() => {
  const value = Number(route.query.routeId)
  return Number.isFinite(value) && value > 0 ? value : null
})
const routeContext = ref<RouteDetail | null>(null)
const routeStops = computed<RouteStop[]>(() =>
  (routeContext.value?.stops ?? [])
    .filter((s) => !s.offline && s.latitude != null && s.longitude != null)
    .slice()
    .sort((a, b) => a.order - b.order),
)
const currentStopIndex = computed(() => routeStops.value.findIndex((s) => s.locationId === id.value))
const currentStop = computed(() => (currentStopIndex.value >= 0 ? routeStops.value[currentStopIndex.value] : null))
const prevStop = computed<RouteStop | null>(() =>
  currentStopIndex.value > 0 ? routeStops.value[currentStopIndex.value - 1] : null,
)
const nextStop = computed<RouteStop | null>(() =>
  currentStopIndex.value >= 0 && currentStopIndex.value < routeStops.value.length - 1
    ? routeStops.value[currentStopIndex.value + 1]
    : null,
)

async function loadRouteContext() {
  const rid = routeId.value
  if (rid == null) {
    routeContext.value = null
    return
  }
  try {
    const res = await fetchRouteDetail(rid)
    if (routeId.value === rid) routeContext.value = res
  } catch {
    if (routeId.value === rid) routeContext.value = null
  }
}

function stopName(stop: RouteStop): string {
  return stop.name || `第 ${stop.order} 站`
}

/** 同一条路线内跳转到相邻站点（保留路线上下文，详情页继续显示上一站 / 下一站） */
function goStop(stop: RouteStop) {
  if (routeId.value == null || stop.locationId === id.value) return
  void router.push({ path: `/locations/${stop.locationId}`, query: { routeId: String(routeId.value) } })
}

function backToRoute() {
  if (routeId.value == null) return
  void router.push(`/routes/${routeId.value}`)
}

/** 点赞结果回写到对应打卡记录（后端已返回最新计数） */
function applyLike(record: Checkin, state: { liked: boolean; likeCount: number }) {
  record.liked = state.liked
  record.likeCount = state.likeCount
}

async function load() {
  if (!Number.isFinite(id.value)) return
  loading.value = true
  errorMessage.value = ''
  try {
    detail.value = await fetchLocationDetail(id.value)
    const result = await fetchLocationCheckins(id.value, 1, PAGE_SIZE)
    page.value = 1
    checkins.value = result.list
    totalCheckins.value = result.total
  } catch (error) {
    detail.value = null
    checkins.value = []
    errorMessage.value = error instanceof ApiError ? error.message : '点位加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (loadingMore.value || !hasMore.value) return
  loadingMore.value = true
  try {
    const next = page.value + 1
    const result = await fetchLocationCheckins(id.value, next, PAGE_SIZE)
    page.value = next
    checkins.value = [...checkins.value, ...result.list]
    totalCheckins.value = result.total
  } catch (error) {
    showToast(error instanceof Error ? error.message : '加载失败', 'error')
  } finally {
    loadingMore.value = false
  }
}

function checkinRedirect(): string {
  const base = `/locations/${id.value}/checkin`
  return routeId.value != null ? `${base}?routeId=${routeId.value}` : base
}

function goCheckin() {
  if (!isLoggedIn.value) {
    void router.push({ path: '/login', query: { redirect: checkinRedirect() } })
    return
  }
  void router.push(checkinRedirect())
}

/** 在地图中查看：路线模式下带 routeId，首页只显示该路线站点并画出整条连线 */
function showOnMap() {
  if (!detail.value) return
  const query: Record<string, string> = {
    focus: String(id.value),
    lat: String(detail.value.latitude),
    lng: String(detail.value.longitude),
  }
  if (routeId.value != null) query.routeId = String(routeId.value)
  void router.push({ path: '/', query })
}

function toWork(workId: number) {
  void router.push(`/works/${workId}`)
}

function toTag(tagId: number) {
  void router.push({ path: '/', query: { tagId: String(tagId) } })
}

async function copyCoords() {
  if (!detail.value) return
  const text = `${detail.value.latitude}, ${detail.value.longitude}`
  try {
    await navigator.clipboard.writeText(text)
    copied.value = true
    window.setTimeout(() => (copied.value = false), 1600)
  } catch {
    showToast('复制失败，可手动选中坐标', 'error')
  }
}

function formatTime(value: string): string {
  return value?.replace('T', ' ').slice(0, 16) ?? ''
}

onMounted(() => {
  void load()
  void loadRouteContext()
})
watch(id, load)
watch(routeId, loadRouteContext)
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <!-- 加载中 -->
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在翻开这一页…
    </div>

    <!-- 点位不存在 / 已下架 -->
    <EmptyState
      v-else-if="!detail"
      title="点位不存在或已下架"
      :description="errorMessage"
    >
      <RouterLink
        to="/"
        class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        回到地图
      </RouterLink>
    </EmptyState>

    <template v-else>
      <!-- 路线走访条：从路线进入时显示所在站点与上一站 / 下一站导航 -->
      <section
        v-if="routeContext && currentStop"
        class="mb-4 rounded-2xl border border-[#D9D0BE] bg-[#FBF8F1] px-5 py-3.5 md:px-6"
      >
        <div class="flex flex-wrap items-center gap-x-2 gap-y-1 text-[12px] text-[#7C746A]">
          <RouteIcon class="h-3.5 w-3.5 shrink-0 text-[#B0472F]" />
          <span class="truncate text-[#3B342C]">所在路线：{{ routeContext.name }}</span>
          <span class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]">
            第 {{ currentStop.order }} 站 / 共 {{ routeStops.length }} 站
          </span>
          <button
            class="ml-auto shrink-0 cursor-pointer text-[12px] text-[#8C5E38] underline-offset-2 transition-opacity hover:underline"
            @click="backToRoute"
          >
            返回路线
          </button>
        </div>

        <div class="mt-3 flex flex-wrap items-center gap-2">
          <button
            v-if="prevStop"
            class="inline-flex cursor-pointer items-center gap-1 rounded-full border border-[#D9D0BE] bg-[#F8F4EC] px-3.5 py-1.5 text-[12px] text-[#3B342C] transition-colors hover:border-[#8C5E38]"
            @click="goStop(prevStop)"
          >
            <ChevronLeft class="h-3.5 w-3.5" />
            上一站：{{ stopName(prevStop) }}
          </button>
          <button
            v-if="nextStop"
            class="inline-flex cursor-pointer items-center gap-1 rounded-full bg-[#B0472F] px-4 py-1.5 text-[12px] text-[#F8F4EC] transition-colors hover:bg-[#9C3D27]"
            @click="goStop(nextStop)"
          >
            下一站：{{ stopName(nextStop) }}
            <ChevronRight class="h-3.5 w-3.5" />
          </button>
          <span v-else class="text-[12px] text-[#4F7A5A]">已到路线终点，感谢走完全程</span>
        </div>
      </section>

      <!-- 头部：名称 / 状态 / 文脉标签 -->
      <header class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <div class="flex flex-wrap items-center gap-2">
          <h1 class="font-display text-[26px] leading-tight text-[#2C2620]">{{ detail.name }}</h1>
          <span
            v-if="detail.sourceType === 2"
            class="rounded-[2px] bg-[#B0472F]/10 px-1.5 py-0.5 text-[11px] text-[#B0472F]"
          >
            官方点位
          </span>
          <span v-else class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]">
            书友投稿
          </span>
          <span class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]">已上线</span>
          <span
            v-if="detail.city"
            class="rounded-[2px] bg-[#8C5E38]/10 px-1.5 py-0.5 text-[11px] text-[#8C5E38]"
          >
            {{ detail.city }}
          </span>
        </div>

        <div v-if="tags.length" class="mt-3 flex flex-wrap items-center gap-1.5">
          <span class="text-[11px] text-[#7C746A]">文脉</span>
          <button
            v-for="tag in tags"
            :key="tag.id"
            class="rounded-[2px] border border-[#D9D0BE] bg-[#EFE9DC] px-2 py-0.5 text-[11px] text-[#5A625F] transition-colors hover:border-[#3C4F4E] hover:text-[#2C2620]"
            @click="toTag(tag.id)"
          >
            {{ tag.name }}
          </button>
        </div>

        <div v-if="works.length" class="mt-3 flex flex-wrap items-center gap-1.5">
          <span class="text-[11px] text-[#7C746A]">关联作品</span>
          <button
            v-for="work in works"
            :key="work.id"
            class="rounded-[2px] border border-[#3C4F4E]/40 px-2 py-0.5 text-[12px] text-[#3C4F4E] transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
            @click="toWork(work.id)"
          >
            《{{ work.title }}》
          </button>
        </div>
      </header>

      <div class="mt-5 grid gap-5 md:grid-cols-[minmax(0,1fr)_280px]">
        <!-- 左：地域简介 / 投稿理由 / 打卡记录 -->
        <div class="min-w-0 space-y-5">
          <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4 md:px-6">
            <h2 class="font-display text-[15px] text-[#2C2620]">地域简介</h2>
            <p class="mt-2 text-[14px] leading-[26px] text-[#3B342C]">
              {{ detail.description || '暂无详细描述' }}
            </p>

            <h2 class="font-display mt-4 text-[15px] text-[#2C2620]">投稿理由</h2>
            <p class="mt-2 border-l-2 border-[#B0472F]/40 pl-3 text-[14px] leading-[26px] text-[#5A625F]">
              {{ detail.reason }}
            </p>
          </section>

          <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4 md:px-6">
            <div class="flex items-baseline justify-between">
              <h2 class="font-display text-[15px] text-[#2C2620]">打卡记录</h2>
              <span class="text-[11px] text-[#9AA29C]">共 {{ totalCheckins }} 条 · 时间倒序</span>
            </div>

            <ul v-if="checkins.length" class="mt-3 space-y-4">
              <li v-for="record in checkins" :key="record.id" class="flex gap-3">
                <div
                  class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-[#3C4F4E] text-[12px] text-[#F8F4EC]"
                >
                  {{ (record.user?.username ?? '书').slice(0, 1) }}
                </div>
                <div class="min-w-0 flex-1 border-b border-dashed border-[#E8E0CF] pb-3">
                  <div class="flex items-baseline justify-between gap-2">
                    <RouterLink
                      v-if="record.user"
                      :to="`/users/${record.user.id}`"
                      class="text-[13px] font-medium text-[#2C2620] no-underline transition-opacity hover:opacity-70"
                    >
                      {{ record.user.username }}
                    </RouterLink>
                    <span v-else class="text-[13px] font-medium text-[#2C2620]">匿名书友</span>
                    <time class="shrink-0 text-[11px] text-[#9AA29C]">{{ formatTime(record.checkinTime) }}</time>
                  </div>
                  <p class="mt-1 text-[13px] leading-[22px] text-[#3B342C]">
                    {{ record.content || '这位书友只留下了照片。' }}
                  </p>
                  <div v-if="record.images.length" class="mt-2 flex flex-wrap gap-2">
                    <a
                      v-for="image in record.images"
                      :key="image"
                      :href="image"
                      target="_blank"
                      rel="noopener"
                      class="h-16 w-16 overflow-hidden rounded-[4px] border border-[#E8E0CF]"
                    >
                      <img :src="image" alt="打卡现场图" class="h-full w-full object-cover" />
                    </a>
                  </div>
                  <div class="mt-2 flex items-center gap-3">
                    <LikeButton
                      :checkin-id="record.id"
                      :like-count="record.likeCount ?? 0"
                      :liked="record.liked ?? false"
                      @change="(state) => applyLike(record, state)"
                    />
                  </div>
                </div>
              </li>
            </ul>

            <p v-else class="mt-3 flex items-center gap-2 text-[13px] text-[#9AA29C]">
              <Camera class="h-4 w-4" />
              还没有书友在此打卡，来做第一个吧。
            </p>

            <button
              v-if="hasMore"
              class="mt-3 w-full cursor-pointer rounded-full border border-[#D9D0BE] py-2 text-[12px] text-[#5A625F] transition-colors hover:bg-[#EFE9DC] disabled:cursor-not-allowed disabled:opacity-60"
              :disabled="loadingMore"
              @click="loadMore"
            >
              {{ loadingMore ? '加载中…' : '加载更多打卡' }}
            </button>
          </section>
        </div>

        <!-- 右：定位缩略图 / 坐标 / 打卡入口 -->
        <aside class="space-y-4">
          <button
            class="group relative block h-[180px] w-full cursor-pointer overflow-hidden rounded-2xl border border-[#E4DCCB]"
            aria-label="在地图中查看该点位"
            @click="showOnMap"
          >
            <MiniMap :latitude="detail.latitude" :longitude="detail.longitude" />
            <span
              class="absolute inset-x-0 bottom-0 flex items-center justify-center gap-1 bg-[#2C2620]/60 py-1.5 text-[11px] text-[#F8F4EC] opacity-0 transition-opacity group-hover:opacity-100"
            >
              <Crosshair class="h-3 w-3" />
              在地图中查看
            </span>
          </button>

          <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4">
            <h2 class="font-display text-[15px] text-[#2C2620]">地点坐标</h2>
            <p class="mt-1.5 font-mono text-[12px] text-[#5A625F]">
              {{ detail.latitude.toFixed(4) }}, {{ detail.longitude.toFixed(4) }}
            </p>
            <button
              class="mt-1 flex items-center gap-1 text-[12px] text-[#3C4F4E] transition-opacity hover:opacity-70"
              @click="copyCoords"
            >
              <Copy class="h-3 w-3" />
              {{ copied ? '已复制坐标' : '复制坐标' }}
            </button>

            <p class="mt-3 text-[13px] text-[#5A625F]">
              累计 <b class="text-[#B0472F]">{{ detail.checkinCount }}</b> 人次到访
            </p>

            <button
              v-if="!isAdmin"
              class="mt-4 flex w-full cursor-pointer items-center justify-center gap-1.5 rounded-full bg-[#B0472F] px-4 py-2.5 text-[13px] text-[#F8F4EC] transition-all hover:bg-[#9A3C27] active:scale-95"
              @click="goCheckin"
            >
              <MapPin class="h-3.5 w-3.5" />
              {{ isLoggedIn ? '去打卡' : '登录后打卡' }}
            </button>
            <p v-if="!isAdmin" class="mt-2 text-[11px] leading-4 text-[#9AA29C]">
              打卡需上传至少 1 张现场图片，记录将展示在本页。
            </p>
            <p v-else class="mt-4 rounded-lg bg-[#EFE9DC] px-3 py-2 text-[11px] leading-4 text-[#7C746A]">
              管理员账号不参与打卡，可在此查看书友留下的记录。
            </p>
          </div>
        </aside>
      </div>
    </template>
  </PageLayout>
</template>
