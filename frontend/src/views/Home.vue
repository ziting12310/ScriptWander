<script setup lang="ts">
/**
 * Home · 书页疆域 —— 首页（主地图页）
 *
 * 地图是页面绝对主角：全屏 ChinaMap + 折角书签点位 + 轻量浮卡 + 默认收起的筛选抽屉。
 * 业务约束继承 PRD：游客可漫游浏览；投稿 / 打卡入口仅登录后可见；
 * 业务链路（投稿 → 审核 → 上线 → 打卡）不变，此处仅做 UI 层接线。
 */
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { RotateCcw, Search } from 'lucide-vue-next'
import ChinaMap from '@/components/map/ChinaMap.vue'
import LocationCard from '@/components/LocationCard.vue'
import PointDetailDialog from '@/components/PointDetailDialog.vue'
import FilterDrawer from '@/components/FilterDrawer.vue'
import MobileTabBar from '@/components/common/MobileTabBar.vue'
import { useAuth } from '@/composables/useAuth'
import { fetchWorks } from '@/api/locations'
import type { LocationPoint, MapFilters, WorkBrief } from '@/types'

/**
 * 宣纸纹理背景（public 静态资源）：frontend/public/assets/bg-rice-paper-texture.webp
 * 未放置该文件时，页面自动回退到 body 宣纸底色 #f8f4ec
 */
const BG_TEXTURE_URL = '/assets/bg-rice-paper-texture.webp'

const router = useRouter()
const { user, isGuest, logout } = useAuth()

const mapRef = ref<InstanceType<typeof ChinaMap> | null>(null)
const drawerOpen = ref(false)
const loading = ref(false)
const count = ref(0)
const works = ref<WorkBrief[]>([])
const allPoints = ref<LocationPoint[]>([])
const filters = ref<MapFilters>({ tags: [], dynasties: [], genres: [], workId: undefined })
const selected = ref<{ point: LocationPoint; x: number; y: number } | null>(null)
const detailOpen = ref(false)
const detailPoint = ref<LocationPoint | null>(null)
const toast = ref('')
let toastTimer: number | undefined

function showToast(msg: string) {
  toast.value = msg
  window.clearTimeout(toastTimer)
  toastTimer = window.setTimeout(() => (toast.value = ''), 2400)
}

function onSelect(payload: { point: LocationPoint; x: number; y: number }) {
  selected.value = payload
}

function onReposition(pos: { x: number; y: number } | null) {
  if (!pos) {
    selected.value = null
    return
  }
  if (selected.value) {
    selected.value.x = pos.x
    selected.value.y = pos.y
  }
}

async function toggleLogin() {
  if (isGuest.value) {
    await router.push('/login')
    return
  }
  await logout()
  showToast('已退出登录')
}

function onSubmitSpot() {
  if (isGuest.value) {
    void router.push({ path: '/login', query: { redirect: '/submit' } })
    return
  }
  void router.push('/submit')
}

function startRoam() {
  showToast('拖拽平移、滚轮缩放，点击书签查看文学内容')
}

function locatePoint(p: LocationPoint) {
  mapRef.value?.flyTo(p.latitude, p.longitude, 6)
  selected.value = { point: p, x: window.innerWidth / 2, y: window.innerHeight / 2 }
  drawerOpen.value = false
}

function locateWork(w: WorkBrief) {
  filters.value = { ...filters.value, workId: w.id }
  drawerOpen.value = false
  showToast(`已按作品《${w.title}》过滤地图书签`)
}

function onCardWork(workId: number) {
  filters.value = { ...filters.value, workId }
  selected.value = null
  showToast('已按该作品过滤地图书签')
}

/** 打开点位详情弹窗（浮卡「查看详情」） */
function openDetail() {
  if (!selected.value) return
  detailPoint.value = selected.value.point
  detailOpen.value = true
}

function closeDetail() {
  detailOpen.value = false
}

/** 详情弹窗内「在地图中查看」：回到地图并居中该点位 */
function locateFromDialog(p: LocationPoint) {
  detailOpen.value = false
  selected.value = null
  mapRef.value?.flyTo(p.latitude, p.longitude, 8)
}

/** 详情弹窗内打卡：登录后才进入打卡表单（打卡需上传 ≥1 张图片） */
function onDialogCheckin() {
  const id = detailPoint.value?.id
  if (id == null) return
  detailOpen.value = false
  if (isGuest.value) {
    void router.push({ path: '/login', query: { redirect: `/locations/${id}/checkin` } })
    return
  }
  void router.push(`/locations/${id}/checkin`)
}

/** 游客在详情弹窗点击「登录后打卡」：登录后回跳到该点位打卡页 */
function onRequireLogin() {
  const id = detailPoint.value?.id
  detailOpen.value = false
  void router.push({
    path: '/login',
    query: { redirect: id == null ? '/' : `/locations/${id}/checkin` },
  })
}

/** 浮卡「去打卡」：仅登录用户可见 */
function onCardCheckin() {
  const id = selected.value?.point.id
  if (id == null) return
  selected.value = null
  void router.push(`/locations/${id}/checkin`)
}

function onDialogWork(workId: number) {
  filters.value = { ...filters.value, workId }
  detailOpen.value = false
  selected.value = null
  showToast('已按该作品过滤地图书签')
}

function onDialogFilterTag(tag: string) {
  filters.value = { ...filters.value, tags: [tag] }
  detailOpen.value = false
  selected.value = null
  showToast(`已按标签「${tag}」过滤地图书签`)
}

function onEsc(e: KeyboardEvent) {
  if (e.key !== 'Escape') return
  if (detailOpen.value) return // 弹窗自行处理 Esc
  if (selected.value) selected.value = null
  else drawerOpen.value = false
}

onMounted(() => {
  window.addEventListener('keydown', onEsc)
  void fetchWorks().then((w) => (works.value = w))
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onEsc)
  window.clearTimeout(toastTimer)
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
      @map-click="selected = null"
      @count-change="count = $event"
      @loading="loading = $event"
      @data="allPoints = $event"
      @reposition="onReposition"
    />

    <!-- ═══════════ 顶部渐变遮罩 z-1：宣纸渐隐，保证导航可读 ═══════════ -->
    <div
      class="pointer-events-none absolute inset-x-0 top-0 z-[1] h-[560px]"
      style="background: linear-gradient(180deg, rgba(248, 244, 236, 0.92) 0%, rgba(248, 244, 236, 0) 100%)"
    ></div>

    <!-- ═══════════ 内容层 z-2（透传指针事件，地图可在文字下方拖拽） ═══════════ -->
    <div class="pointer-events-none relative z-[2] mx-auto max-w-[1400px]">
      <!-- 顶部导航栏 -->
      <nav class="pointer-events-auto relative flex items-center justify-between px-16 pt-5 pb-3 max-md:px-5 max-md:pt-4">
        <!-- 左：品牌字标 -->
        <RouterLink
          to="/"
          class="font-display text-[36px] leading-none text-scrollland-ink-dark no-underline select-none max-md:text-[28px]"
        >
          纸间行迹
        </RouterLink>

        <!-- 中：桌面端导航（移动端隐藏） -->
        <div class="absolute left-1/2 flex -translate-x-1/2 gap-7 max-md:hidden">
          <RouterLink
            to="/"
            class="font-sans text-[14px] font-medium tracking-[0.03em] text-scrollland-ink-text uppercase no-underline transition-opacity hover:opacity-60"
          >
            文学地图
          </RouterLink>
          <RouterLink
            to="/works"
            class="font-sans text-[14px] font-medium tracking-[0.03em] text-scrollland-ink-text uppercase no-underline transition-opacity hover:opacity-60"
          >
            作品库
          </RouterLink>
          <RouterLink
            to="/routes"
            class="font-sans text-[14px] font-medium tracking-[0.03em] text-scrollland-ink-text uppercase no-underline transition-opacity hover:opacity-60"
          >
            路线
          </RouterLink>
        </div>

        <!-- 右：操作区 -->
        <div class="flex items-center gap-6">
          <button
            class="max-md:hidden cursor-pointer border-none bg-transparent font-sans text-[14px] font-medium text-scrollland-ink-text transition-opacity hover:opacity-60"
            @click="toggleLogin"
          >
            {{ isGuest ? '登录' : `${user?.username} · 退出` }}
          </button>
          <button
            class="rounded-full bg-scrollland-ink-dark px-4 py-3 text-[#f8f4ec] transition-all hover:bg-[#443c32] active:scale-95"
            @click="onSubmitSpot"
          >
            投稿点位
          </button>
        </div>
      </nav>

      <!-- Hero 主区（地图之上，文字不拦截地图拖拽） -->
      <main class="flex flex-col items-center px-4 pt-14 pb-20 text-center">
        <h1
          class="font-display mb-4 max-w-[780px] text-[clamp(32px,5vw,56px)] leading-[1.08] font-medium text-scrollland-ink-dark"
        >
          漫游书页疆域，寻访文学实景点位
        </h1>
        <p class="font-sans mb-8 max-w-[480px] text-lg text-scrollland-ink-muted">
          徜徉中国地图，探寻小说名篇发生地，打卡故事照进现实的角落
        </p>

        <!-- ═══ 液态毛玻璃卡片 ═══ -->
        <div
          class="pointer-events-auto relative min-h-[190px] w-[660px] overflow-hidden rounded-[40px] border-2 border-scrollland-scroll-brown/30 bg-scrollland-scroll-brown/[0.08] shadow-lg backdrop-blur-[18px] max-md:w-[calc(100vw_-_40px)]"
        >
          <p
            class="absolute top-1/2 left-7 w-[calc(100%_-_56px)] -translate-y-1/2 font-sans text-lg break-words text-scrollland-scroll-brown max-md:text-base"
          >
            探索全国各地小说故事原型地点，浏览文人足迹，筛选作品、标签来发现更多点位……
          </p>

          <!-- 左下：筛选入口 -->
          <button
            aria-label="打开点位筛选面板"
            class="absolute bottom-4 left-4 flex h-10 w-10 items-center justify-center rounded-full border border-scrollland-scroll-brown/40 backdrop-blur-[12px] transition-transform hover:scale-105"
            @click="drawerOpen = !drawerOpen"
          >
            <Search class="h-[18px] w-[18px] text-scrollland-scroll-brown" />
          </button>

          <!-- 右下：主 CTA -->
          <button
            class="absolute right-4 bottom-4 rounded-full bg-scrollland-ink-dark px-5 py-2.5 text-[#f8f4ec] transition-all hover:bg-[#443c32] active:scale-95"
            @click="startRoam"
          >
            开启地图漫游
          </button>
        </div>
      </main>
    </div>

    <!-- ═══════════ 浮层：筛选面板（默认收起） ═══════════ -->
    <FilterDrawer
      v-model:open="drawerOpen"
      v-model:filters="filters"
      :works="works"
      :points="allPoints"
      :count="count"
      @locate-point="locatePoint"
      @locate-work="locateWork"
    />

    <!-- ═══════════ 浮层：点位轻量浮卡 ═══════════ -->
    <LocationCard
      v-if="selected"
      :point="selected.point"
      :pos="{ x: selected.x, y: selected.y }"
      :logged="!isGuest"
      @close="selected = null"
      @detail="openDetail"
      @checkin="onCardCheckin"
      @work="onCardWork"
    />

    <!-- ═══════════ 浮层：点位详情弹窗（P-02b） ═══════════ -->
    <PointDetailDialog
      :open="detailOpen"
      :point="detailPoint"
      :logged="!isGuest"
      @close="closeDetail"
      @checkin="onDialogCheckin"
      @require-login="onRequireLogin"
      @locate="locateFromDialog"
      @work="onDialogWork"
      @filter-tag="onDialogFilterTag"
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

    <!-- 加载细进度条 -->
    <div
      class="pointer-events-none fixed top-0 left-0 z-[6] h-[2px] bg-[#B0472F] transition-all duration-300"
      :style="{ width: loading ? '100%' : '0%', opacity: loading ? 1 : 0 }"
    ></div>

    <!-- Toast 提示 -->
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
