<script setup lang="ts">
/**
 * Home · 书页疆域 —— P-01 首页（主地图页）
 *
 * 地图是页面绝对主角：全屏中国地图 + 折角书签点位 + 轻量浮卡 + 默认收起的筛选抽屉。
 * 业务约束继承 PRD：游客可漫游浏览；投稿 / 打卡入口仅登录后可见；
 * 业务链路（投稿 → 审核 → 上线 → 打卡）不变，此处仅做 UI 层接线。
 */
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MapPin, RotateCcw, Search } from 'lucide-vue-next'
import ChinaMap from '@/components/map/ChinaMap.vue'
import MapSearch from '@/components/map/MapSearch.vue'
import LocationCard from '@/components/LocationCard.vue'
import FilterDrawer from '@/components/FilterDrawer.vue'
import FilterAllDialog from '@/components/FilterAllDialog.vue'
import MobileTabBar from '@/components/common/MobileTabBar.vue'
import SiteNav from '@/components/common/SiteNav.vue'
import { useAuth } from '@/composables/useAuth'
import { fetchLocationCities, fetchLocationDetail, fetchTags } from '@/api/locations'
import { fetchWorks } from '@/api/works'
import { fetchRouteDetail } from '@/api/routes'
import type {
  CityOption,
  LocationBrief,
  LocationDetail,
  LocationMapPoint,
  MapFilters,
  RouteStop,
  TagItem,
  WorkBrief,
} from '@/types'

defineOptions({ name: 'HomeView' })

/**
 * 宣纸纹理背景（public 静态资源）：frontend/public/assets/bg-rice-paper-texture.webp
 * 未放置该文件时，页面自动回退到 body 宣纸底色 #f8f4ec
 */
const BG_TEXTURE_URL = '/assets/bg-rice-paper-texture.webp'

const route = useRoute()
const router = useRouter()
const { isGuest, isAdmin } = useAuth()

/** 视野与筛选在单次会话内保持（UI 5.3） */
const MAP_STATE_KEY = 'scriptwander_map_state'

const mapRef = ref<InstanceType<typeof ChinaMap> | null>(null)
const drawerOpen = ref(false)
/** 全部筛选小窗：是否打开 + 从哪个维度进来（滚动定位） */
const allOpen = ref(false)
const allSection = ref('city')
const searchOpen = ref(false)
const loading = ref(false)
const count = ref(0)
const works = ref<WorkBrief[]>([])
const tags = ref<TagItem[]>([])
const cities = ref<CityOption[]>([])
const filters = ref<MapFilters>({ tagIds: [], workId: undefined })
const selected = ref<{ point: LocationMapPoint; x: number; y: number } | null>(null)
const detail = ref<LocationDetail | null>(null)
const detailLoading = ref(false)
const toast = ref('')
const mapPoints = ref<LocationMapPoint[]>([])
/** 当前在地图上串联展示的路线成员（来自 query.routeId） */
const routeStops = ref<RouteStop[]>([])
/** URL 中的路线 id：存在即进入路线上下文模式（地图只显示路线成员及连线） */
const routeIdQuery = computed(() => {
  const value = Number(route.query.routeId)
  return Number.isFinite(value) && value > 0 ? value : null
})
const routeOnly = computed(() => routeIdQuery.value != null)
/** 从点位详情「在地图中查看」进入的单点位聚焦 id：只展示该点位书签 */
const focusPointId = computed(() => {
  if (routeOnly.value) return null
  const value = Number(route.query.focus)
  return Number.isFinite(value) && value > 0 ? value : null
})
const tileFailed = ref(false)
const lastView = ref<{ lat: number; lng: number; zoom: number } | null>(null)
let workFitDone = false
let toastTimer: number | undefined
let detailSeq = 0
let routeIdLoaded: number | null = null
let routeSeq = 0

function showLocalToast(message: string) {
  toast.value = message
  window.clearTimeout(toastTimer)
  toastTimer = window.setTimeout(() => (toast.value = ''), 2400)
}

/** 加载筛选选项：作品清单 + 标签字典 + 城市维度 */
async function loadOptions() {
  try {
    const [workPage, tagList, cityList] = await Promise.all([
      fetchWorks({ page: 1, size: 200 }),
      fetchTags(),
      fetchLocationCities(),
    ])
    // 作品按关联点位数倒序，「热门作品」才是真正点位最多的那几部
    works.value = workPage.list
      .map((item) => ({
        id: item.id,
        title: item.title,
        author: item.author,
        locationCount: item.locationCount ?? 0,
      }))
      .sort((a, b) => b.locationCount - a.locationCount || a.id - b.id)
    tags.value = tagList
    cities.value = cityList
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
      filters: {
        tagIds: parsed.filters?.tagIds ?? [],
        workId: parsed.filters?.workId,
        city: parsed.filters?.city,
      },
    }
  } catch {
    return null
  }
}

/** 抽屉里的「更多」→ 打开全部筛选小窗，并滚动到对应维度 */
function openAll(section: string) {
  allSection.value = section
  allOpen.value = true
}

/** 浮卡「查看详情」→ P-03 点位详情页；路线模式下带上 routeId，详情页可继续上一站/下一站走访 */
function openPointDetail() {
  const id = selected.value?.point.id
  if (id == null) return
  if (routeIdQuery.value != null) {
    void router.push({ path: `/locations/${id}`, query: { routeId: String(routeIdQuery.value) } })
    return
  }
  void router.push(`/locations/${id}`)
}

/** 浮卡 / 详情内「去打卡」（路线模式下保留路线上下文，打卡完可回到下一站） */
function goCheckin() {
  const id = selected.value?.point.id
  if (id == null) return
  closeSelected()
  const query = routeIdQuery.value != null ? { routeId: String(routeIdQuery.value) } : undefined
  if (isGuest.value) {
    const redirect =
      routeIdQuery.value != null ? `/locations/${id}/checkin?routeId=${routeIdQuery.value}` : `/locations/${id}/checkin`
    void router.push({ path: '/login', query: { redirect } })
    return
  }
  void router.push({ path: `/locations/${id}/checkin`, query })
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

/** 拉取路线成员，在地图上串联成一条轨迹并整段缩放 */
async function loadRoutePath(id: number) {
  if (routeIdLoaded === id) {
    // 同一条路线重复进入（如站点详情点「在地图中查看」）：不重复请求，但重新缩放到整条路线
    if (routeStops.value.length) {
      mapRef.value?.fitRoutePath(
        routeStops.value.map((s) => ({ latitude: s.latitude!, longitude: s.longitude! })),
      )
    }
    return
  }
  routeIdLoaded = id
  const seq = ++routeSeq
  try {
    const detail = await fetchRouteDetail(id)
    if (seq !== routeSeq) return
    routeStops.value = detail.stops.filter(
      (s) => !s.offline && s.latitude != null && s.longitude != null,
    )
    mapRef.value?.fitRoutePath(
      routeStops.value.map((s) => ({ latitude: s.latitude!, longitude: s.longitude! })),
    )
  } catch {
    if (seq !== routeSeq) return
    routeStops.value = []
  }
}

/** 支持从详情页 / 作品页带条件回到地图：workId、tagId、focus 坐标、routeId */
function applyQuery() {
  const query = route.query
  // 从点位详情「在地图中查看」：先清空原有筛选，恢复完整书签展示
  const focusId = Number(query.focus)
  const hasFocus = Number.isFinite(focusId) && focusId > 0
  if (hasFocus) {
    filters.value = { tagIds: [], workId: undefined, city: undefined }
    drawerOpen.value = false
    allOpen.value = false
    closeSelected()
  }
  const workId = Number(query.workId)
  if (Number.isFinite(workId) && workId > 0) {
    filters.value = { ...filters.value, workId }
    workFitDone = false
  }
  const tagId = Number(query.tagId)
  if (Number.isFinite(tagId) && tagId > 0) {
    filters.value = { ...filters.value, tagIds: [tagId] }
  }
  const routeId = routeIdQuery.value
  if (routeId != null) {
    // 路线模式：不单独 flyTo 单点，由 fitRoutePath 缩放到整条路线（首站与下一站连线完整可见）
    void loadRoutePath(routeId)
  } else {
    const lat = Number(query.lat)
    const lng = Number(query.lng)
    if (Number.isFinite(lat) && Number.isFinite(lng) && lat !== 0 && lng !== 0) {
      if (hasFocus) {
        // 单点位聚焦：快速飞到目标点位并自动选中打开浮卡，只展示当前查看的点位书签
        mapRef.value?.flyToAndSelect(focusId, lat, lng, 12)
      } else {
        mapRef.value?.flyTo(lat, lng, 9)
      }
    }
    routeIdLoaded = null
    routeStops.value = []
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
  // 「/」快捷唤起搜索浮层
  if (e.key === '/' && !searchOpen.value) {
    const el = document.activeElement
    const typing =
      el instanceof HTMLElement && ['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName)
    if (typing || e.metaKey || e.ctrlKey || e.altKey) return
    e.preventDefault()
    searchOpen.value = true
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
      :route-path="routeStops"
      :route-only="routeOnly"
      :focus-id="focusPointId"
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
      <!-- 与二级页共用同一套导航：品牌 + 朱砂竖线锚 + 书签导航 + 用户菜单 + 主行动 -->
      <SiteNav variant="overlay" show-search show-cta @search="searchOpen = true" />

      <!-- 快捷搜索栏：点击或聚焦即打开真实检索浮层（地点定位 / 作品过滤），与右上角搜索图标同一入口 -->
      <div class="mt-1 flex justify-center max-md:hidden">
        <div
          class="pointer-events-auto flex h-10 w-[min(460px,calc(100vw-32px))] items-center gap-2.5 rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/92 px-4 shadow-[0_4px_16px_rgba(35,43,43,0.08)] backdrop-blur-[8px] transition-colors focus-within:border-[#8C5E38] hover:border-[#8C5E38]"
        >
          <Search class="h-4 w-4 shrink-0 text-[#8C5E38]" />
          <input
            type="text"
            readonly
            placeholder="搜索地点或作品，如「老城茶馆」「边城」"
            class="w-full min-w-0 cursor-pointer border-none bg-transparent text-[13px] text-[#2C2620] outline-none placeholder:text-[#7C746A]"
            aria-label="搜索地点或作品"
            @focus="searchOpen = true"
            @click="searchOpen = true"
          />
          <kbd
            class="ml-auto hidden shrink-0 rounded border border-[#D9D0BE] bg-[#FDFBF6] px-1.5 py-0.5 font-mono text-[10px] text-[#9AA29C] sm:inline"
          >
            /
          </kbd>
        </div>
      </div>
    </div>

    <!-- ═══════════ 浮层：筛选面板（默认收起） ═══════════ -->
    <FilterDrawer
      v-model:open="drawerOpen"
      v-model:filters="filters"
      :tags="tags"
      :works="works"
      :cities="cities"
      :count="count"
      @open-all="openAll"
    />

    <!-- ═══════════ 浮层：全部筛选小窗（点「更多」打开） ═══════════ -->
    <FilterAllDialog
      v-model:open="allOpen"
      v-model:filters="filters"
      :section="allSection"
      :tags="tags"
      :cities="cities"
      :works="works"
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
      <span v-if="routeOnly">当前路线 · {{ count }} 站</span>
      <span v-else-if="focusPointId != null">当前点位 · {{ count }} 枚书签</span>
      <span v-else>当前视野 · {{ count }} 枚书签</span>
      <span class="h-3 w-px bg-[#D9D0BE]"></span>
      <button
        v-if="routeOnly"
        class="flex items-center gap-1 transition-opacity hover:opacity-60"
        @click="router.push({ path: '/', query: { ...route.query, routeId: undefined } })"
      >
        退出路线视图
      </button>
      <button
        v-else-if="focusPointId != null"
        class="flex items-center gap-1 transition-opacity hover:opacity-60"
        @click="router.push({ path: '/', query: { ...route.query, focus: undefined } })"
      >
        显示全部书签
      </button>
      <button v-else class="flex items-center gap-1 transition-opacity hover:opacity-60" @click="mapRef?.resetView()">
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
            :to="
              routeOnly && routeIdQuery != null
                ? { path: `/locations/${point.id}`, query: { routeId: String(routeIdQuery) } }
                : `/locations/${point.id}`
            "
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
