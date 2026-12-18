<script setup lang="ts">
/**
 * Home · 书页疆域 —— P-01 首页（主地图页）
 *
 * 地图是页面绝对主角：全屏中国地图 + 折角书签点位 + 轻量浮卡 + 默认收起的筛选抽屉。
 * 业务约束继承 PRD：游客可漫游浏览；投稿 / 打卡入口仅登录后可见；
 * 业务链路（投稿 → 审核 → 上线 → 打卡）不变，此处仅做 UI 层接线。
 */
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MapPin, RotateCcw, Search } from 'lucide-vue-next'
import ChinaMap from '@/components/map/ChinaMap.vue'
import MapSearch from '@/components/map/MapSearch.vue'
import LocationCard from '@/components/LocationCard.vue'
import FilterDrawer from '@/components/FilterDrawer.vue'
import MobileTabBar from '@/components/common/MobileTabBar.vue'
import { useAuth } from '@/composables/useAuth'
import { fetchLocationDetail, fetchTags } from '@/api/locations'
import { fetchWorks } from '@/api/works'
import type { LocationBrief, LocationDetail, LocationMapPoint, MapFilters, TagItem, WorkBrief } from '@/types'

defineOptions({ name: 'HomeView' })

/**
 * 宣纸纹理背景（public 静态资源）：frontend/public/assets/bg-rice-paper-texture.webp
 * 未放置该文件时，页面自动回退到 body 宣纸底色 #f8f4ec
 */
const BG_TEXTURE_URL = '/assets/bg-rice-paper-texture.webp'

const route = useRoute()
const router = useRouter()
const { isGuest, isAdmin, displayName, logout } = useAuth()

/** 视野与筛选在单次会话内保持（UI 5.3） */
const MAP_STATE_KEY = 'scriptwander_map_state'

const mapRef = ref<InstanceType<typeof ChinaMap> | null>(null)
const drawerOpen = ref(false)
const searchOpen = ref(false)
const loading = ref(false)
const count = ref(0)
const works = ref<WorkBrief[]>([])
const tags = ref<TagItem[]>([])
const filters = ref<MapFilters>({ tagIds: [], workId: undefined })
const selected = ref<{ point: LocationMapPoint; x: number; y: number } | null>(null)
const detail = ref<LocationDetail | null>(null)
const detailLoading = ref(false)
const toast = ref('')
const mapPoints = ref<LocationMapPoint[]>([])
const tileFailed = ref(false)
const lastView = ref<{ lat: number; lng: number; zoom: number } | null>(null)
let workFitDone = false
let toastTimer: number | undefined
let detailSeq = 0

function showLocalToast(message: string) {
  toast.value = message
  window.clearTimeout(toastTimer)
  toastTimer = window.setTimeout(() => (toast.value = ''), 2400)
}

/** 加载筛选选项：作品清单 + 标签字典 */
async function loadOptions() {
  try {
    const [workPage, tagList] = await Promise.all([fetchWorks({ page: 1, size: 50 }), fetchTags()])
    works.value = workPage.list.map((item) => ({ id: item.id, title: item.title, author: item.author }))
    tags.value = tagList
  } catch {
    // 选项加载失败不阻塞地图主体，仅失去筛选项
  }
}

function onSelect(payload: { point: LocationMapPoint; x: number; y: number }) {
  selected.value = payload
  void loadDetail(payload.point.id)
}

/** 地图接口只返回精简字段，浮卡打开时补拉详情（关联作品 / 投稿理由） */
async function loadDetail(id: number) {
  const seq = ++detailSeq
  detail.value = null
  detailLoading.value = true
  try {
    const result = await fetchLocationDetail(id)
    if (seq === detailSeq) detail.value = result
  } catch {
    if (seq === detailSeq) detail.value = null
  } finally {
    if (seq === detailSeq) detailLoading.value = false
  }
}

function closeSelected() {
  detailSeq += 1
  selected.value = null
  detail.value = null
  detailLoading.value = false
}

function onReposition(pos: { x: number; y: number } | null) {
  if (!pos) {
    closeSelected()
    return
  }
  if (selected.value) {
    selected.value.x = pos.x
    selected.value.y = pos.y
  }
}

/** 记录视野，供刷新后恢复 */
function onViewChange(view: { lat: number; lng: number; zoom: number }) {
  lastView.value = view
  saveMapState()
}

/** 地图每次返回点位后同步兜底列表；作品入口首次合适范围自动缩放 */
function onData(points: LocationMapPoint[]) {
  mapPoints.value = points
  const workId = Number(route.query.workId)
  if (!workFitDone && Number.isFinite(workId) && workId > 0 && points.length) {
    workFitDone = true
    mapRef.value?.fitPoints(points)
  }
}

function saveMapState() {
  try {
    sessionStorage.setItem(
      MAP_STATE_KEY,
      JSON.stringify({ view: lastView.value, filters: filters.value }),
    )
  } catch {
    /* 隐私模式下不可写，忽略 */
  }
}

function readMapState(): { view: { lat: number; lng: number; zoom: number } | null; filters: MapFilters } | null {
  try {
    const raw = sessionStorage.getItem(MAP_STATE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as {
      view?: { lat: number; lng: number; zoom: number } | null
      filters?: MapFilters
    }
    const view =
      parsed.view && Number.isFinite(parsed.view.lat) && Number.isFinite(parsed.view.lng)
        ? parsed.view
        : null
    return {
      view,
      filters: { tagIds: parsed.filters?.tagIds ?? [], workId: parsed.filters?.workId },
    }
  } catch {
    return null
  }
}

async function toggleLogin() {
  if (isGuest.value) {
    await router.push('/login')
    return
  }
  await logout()
  showLocalToast('已退出登录')
}

function onSubmitSpot() {
  if (isGuest.value) {
    void router.push({ path: '/login', query: { redirect: '/submit' } })
    return
  }
  void router.push('/submit')
}

function startRoam() {
  showLocalToast('拖拽平移、滚轮缩放，点击书签查看文学内容')
}

/** 浮卡「查看详情」→ P-03 点位详情页；地图视野由 KeepAlive 保留 */
function openPointDetail() {
  const id = selected.value?.point.id
  if (id == null) return
  void router.push(`/locations/${id}`)
}

/** 浮卡 / 详情内「去打卡」 */
function goCheckin() {
  const id = selected.value?.point.id
  if (id == null) return
  closeSelected()
  if (isGuest.value) {
    void router.push({ path: '/login', query: { redirect: `/locations/${id}/checkin` } })
    return
  }
  void router.push(`/locations/${id}/checkin`)
}

function openWork(workId: number) {
  void router.push(`/works/${workId}`)
}

function onPickLocation(point: LocationBrief) {
  closeSelected()
  drawerOpen.value = false
  mapRef.value?.flyTo(point.latitude, point.longitude, 8)
}

function onPickWork(work: WorkBrief) {
  searchOpen.value = false
  filters.value = { ...filters.value, workId: work.id }
  showLocalToast(`已按作品《${work.title}》过滤书签`)
}

/** 支持从详情页 / 作品页带条件回到地图：workId、tagId、focus 坐标 */
function applyQuery() {
  const query = route.query
  const workId = Number(query.workId)
  if (Number.isFinite(workId) && workId > 0) {
    filters.value = { ...filters.value, workId }
    workFitDone = false
  }
  const tagId = Number(query.tagId)
  if (Number.isFinite(tagId) && tagId > 0) {
    filters.value = { ...filters.value, tagIds: [tagId] }
  }
  const lat = Number(query.lat)
  const lng = Number(query.lng)
  if (Number.isFinite(lat) && Number.isFinite(lng) && lat !== 0 && lng !== 0) {
    mapRef.value?.flyTo(lat, lng, 9)
  }
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    if (searchOpen.value) return // 搜索浮层自行处理 Esc
    if (selected.value) closeSelected()
    else drawerOpen.value = false
    return
  }
  // F 展开 / 收起筛选抽屉（UI 5.4）
  if (e.key === 'f' || e.key === 'F') {
    const el = document.activeElement
    const typing =
      el instanceof HTMLElement && ['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName)
    if (typing || searchOpen.value || e.metaKey || e.ctrlKey || e.altKey) return
    drawerOpen.value = !drawerOpen.value
  }
}

watch(() => route.query, applyQuery, { deep: true })
watch(filters, saveMapState, { deep: true })

onMounted(() => {
  window.addEventListener('keydown', onKeydown)
  // 先恢复上次视野与筛选，再由 URL 显式条件覆盖
  const saved = readMapState()
  if (saved) {
    filters.value = saved.filters
    if (saved.view) {
      lastView.value = saved.view
      mapRef.value?.setView(saved.view.lat, saved.view.lng, saved.view.zoom)
    }
  }
  void loadOptions()
  applyQuery()
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  window.clearTimeout(toastTimer)
  saveMapState()
})
</script>

<template>
  <!-- 单根布局：满屏壳 -->
  <section class="relative min-h-svh w-full overflow-hidden">
    <!-- ═══════════ 背景层 z-0：宣纸纹理 ═══════════ -->
    <img :src="BG_TEXTURE_URL" alt="" class="absolute inset-0 z-0 h-full w-full object-cover" />

    <!-- ═══════════ 中国交互地图 z-1：折角书签点位 + 视野加载 + 聚合 ═══════════ -->
    <ChinaMap
      ref="mapRef"
      class="absolute inset-0 z-[1]"
      :filters="filters"
      :selected-id="selected?.point.id"
      @select="onSelect"
      @map-click="closeSelected"
      @count-change="count = $event"
      @loading="loading = $event"
      @reposition="onReposition"
      @view-change="onViewChange"
      @data="onData"
      @tile-error="tileFailed = $event"
    />

    <!-- ═══════════ 顶部渐变遮罩 z-1：宣纸渐隐，保证导航可读 ═══════════ -->
    <div
      class="pointer-events-none absolute inset-x-0 top-0 z-[1] h-[180px]"
      style="background: linear-gradient(180deg, rgba(248, 244, 236, 0.9) 0%, rgba(248, 244, 236, 0) 100%)"
    ></div>

    <!-- ═══════════ 内容层 z-2（仅导航可交互，地图始终可拖拽） ═══════════ -->
    <div class="pointer-events-none relative z-[2] mx-auto max-w-[1400px]">
      <nav class="pointer-events-auto relative flex items-center justify-between px-8 pt-4 pb-3 max-md:px-4 max-md:pt-3">
        <!-- 左：品牌字标 -->
        <RouterLink
          to="/"
          class="font-display text-[28px] leading-none text-scrollland-ink-dark no-underline select-none max-md:text-[24px]"
        >
          纸间行迹
        </RouterLink>

        <!-- 中：桌面端导航（移动端隐藏） -->
        <div class="absolute left-1/2 flex -translate-x-1/2 gap-7 max-md:hidden">
          <RouterLink
            to="/"
            class="font-sans text-[13px] font-medium tracking-[0.03em] text-scrollland-ink-text uppercase no-underline transition-opacity hover:opacity-60"
          >
            文学地图
          </RouterLink>
          <RouterLink
            to="/works"
            class="font-sans text-[13px] font-medium tracking-[0.03em] text-scrollland-ink-text uppercase no-underline transition-opacity hover:opacity-60"
          >
            作品库
          </RouterLink>
          <RouterLink
            to="/routes"
            class="font-sans text-[13px] font-medium tracking-[0.03em] text-scrollland-ink-text uppercase no-underline transition-opacity hover:opacity-60"
          >
            路线
          </RouterLink>
        </div>

        <!-- 右：搜索 / 登录 / 投稿 -->
        <div class="flex items-center gap-3">
          <button
            class="flex h-9 w-9 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/80 text-[#3C4F4E] transition-colors hover:border-[#3C4F4E]"
            aria-label="搜索地点或作品"
            @click="searchOpen = true"
          >
            <Search class="h-4 w-4" />
          </button>
          <button
            class="max-md:hidden cursor-pointer border-none bg-transparent font-sans text-[13px] font-medium text-scrollland-ink-text transition-opacity hover:opacity-60"
            @click="toggleLogin"
          >
            {{ isGuest ? '登录' : `${displayName} · 退出` }}
          </button>
          <!-- 管理员不投稿：入口换成后台（前端 → 后台的唯一显式入口） -->
          <RouterLink
            v-if="isAdmin"
            to="/admin"
            class="rounded-full border border-scrollland-ink-dark px-4 py-2 text-[13px] text-scrollland-ink-dark no-underline transition-all hover:bg-scrollland-ink-dark hover:text-[#f8f4ec]"
          >
            管理后台
          </RouterLink>
          <button
            v-else
            class="rounded-full bg-scrollland-ink-dark px-4 py-2 text-[13px] text-[#f8f4ec] transition-all hover:bg-[#443c32] active:scale-95"
            @click="onSubmitSpot"
          >
            投稿点位
          </button>
        </div>
      </nav>

      <!-- 地图上的轻提示入口（不遮挡地图中心） -->
      <div class="mt-1 flex justify-center max-md:hidden">
        <button
          class="pointer-events-auto flex items-center gap-2 rounded-full border border-[#D9D0BE]/80 bg-[#F8F4EC]/70 px-4 py-1.5 text-[12px] text-[#7C746A] backdrop-blur-[6px] transition-colors hover:text-[#2C2620]"
          @click="startRoam"
        >
          <Search class="h-3.5 w-3.5" />
          拖拽漫游，点击书签查看点位
        </button>
      </div>
    </div>

    <!-- ═══════════ 浮层：筛选面板（默认收起） ═══════════ -->
    <FilterDrawer
      v-model:open="drawerOpen"
      v-model:filters="filters"
      :tags="tags"
      :works="works"
      :count="count"
    />

    <!-- ═══════════ 浮层：点位轻量浮卡 ═══════════ -->
    <LocationCard
      v-if="selected"
      :point="selected.point"
      :detail="detail"
      :loading-detail="detailLoading"
      :pos="{ x: selected.x, y: selected.y }"
      :logged="!isGuest"
      :admin="isAdmin"
      @close="closeSelected"
      @detail="openPointDetail"
      @checkin="goCheckin"
      @work="openWork"
    />

    <!-- ═══════════ 浮层：搜索（地点定位 / 作品过滤） ═══════════ -->
    <MapSearch
      :open="searchOpen"
      @close="searchOpen = false"
      @pick-location="onPickLocation"
      @pick-work="onPickWork"
    />

    <!-- 底部信息条（移动端让位给底部 Tab） -->
    <div
      class="absolute bottom-4 left-1/2 z-[3] flex -translate-x-1/2 items-center gap-3 rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/90 px-4 py-2 text-xs text-[#5A625F] shadow-sm backdrop-blur-[8px] max-md:hidden"
    >
      <span>当前视野 · {{ count }} 枚书签</span>
      <span class="h-3 w-px bg-[#D9D0BE]"></span>
      <button class="flex items-center gap-1 transition-opacity hover:opacity-60" @click="mapRef?.resetView()">
        <RotateCcw class="h-3 w-3" />
        重置视野
      </button>
    </div>

    <!-- 图例（右下角，可折叠省略为桌面端显示） -->
    <div
      class="absolute right-4 bottom-4 z-[3] hidden items-center gap-3 rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/90 px-4 py-2 text-xs text-[#5A625F] backdrop-blur-[8px] md:flex"
    >
      <span class="flex items-center gap-1.5">
        <i class="inline-block h-2.5 w-2.5 rounded-full bg-[#B0472F]"></i>
        官方点位
      </span>
      <span class="flex items-center gap-1.5">
        <i class="inline-block h-2.5 w-2.5 rounded-full bg-[#3C4F4E]"></i>
        普通点位
      </span>
    </div>

    <!-- 底图加载失败的文字兜底（E-01 / EX-06） -->
    <div
      v-if="tileFailed"
      class="absolute left-1/2 top-20 z-[4] w-[min(520px,calc(100vw-32px))] -translate-x-1/2 rounded-2xl border border-[#D9D0BE] bg-[#F8F4EC]/96 px-4 py-3 shadow-[0_6px_20px_rgba(35,43,43,0.12)] backdrop-blur-[8px]"
    >
      <div class="flex items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-[13px] text-[#2C2620]">地图暂时加载不出来，先看看文字里的地点吧</p>
          <p class="mt-0.5 text-[11px] text-[#9AA29C]">当前视野共 {{ mapPoints.length }} 处书签</p>
        </div>
        <button
          class="shrink-0 cursor-pointer rounded-full border border-[#3C4F4E] px-3 py-1 text-[12px] text-[#3C4F4E] transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
          @click="mapRef?.retryTiles()"
        >
          重新加载
        </button>
      </div>

      <ul v-if="mapPoints.length" class="mt-2 max-h-[220px] divide-y divide-dashed divide-[#E8E0CF] overflow-y-auto">
        <li v-for="point in mapPoints.slice(0, 30)" :key="point.id">
          <RouterLink
            :to="`/locations/${point.id}`"
            class="flex items-center gap-2 py-1.5 text-[12px] text-[#3B342C] no-underline transition-opacity hover:opacity-70"
          >
            <MapPin class="h-3 w-3 shrink-0 text-[#B0472F]" />
            <span class="truncate">{{ point.name }}</span>
            <span class="ml-auto shrink-0 text-[11px] text-[#9AA29C]">{{ point.checkinCount }} 人打卡</span>
          </RouterLink>
        </li>
      </ul>
      <p v-else class="mt-2 text-[12px] text-[#7C746A]">当前范围暂无书签，试试缩小地图。</p>
    </div>

    <!-- 加载细进度条 -->
    <div
      class="pointer-events-none fixed top-0 left-0 z-[6] h-[2px] bg-[#B0472F] transition-all duration-300"
      :style="{ width: loading ? '100%' : '0%', opacity: loading ? 1 : 0 }"
    ></div>

    <!-- 本地 Toast 提示 -->
    <Transition name="toast">
      <div
        v-if="toast"
        class="pointer-events-none fixed bottom-16 left-1/2 z-[9] -translate-x-1/2 rounded-full bg-[#2C2620]/90 px-4 py-2 text-sm text-[#F8F4EC] shadow-lg"
      >
        {{ toast }}
      </div>
    </Transition>

    <!-- 移动端底部 Tab（桌面端隐藏） -->
    <MobileTabBar />
  </section>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.25s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
}
</style>
