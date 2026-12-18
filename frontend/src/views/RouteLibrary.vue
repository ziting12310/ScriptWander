<script setup lang="ts">
/**
 * P-10 路线列表页（次级入口）
 * 数据：GET /routes（已发布，官方优先）+ GET /routes/{id}/progress（登录后补齐个人完成度）
 * 交互：作品 / 来源 / 关键词即时过滤；路线卡片进入详情；登录后可新建自建路线草稿。
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Compass, Loader2, Plus, Route as RouteIcon, Search } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import Pagination from '@/components/common/Pagination.vue'
import FavoriteButton from '@/components/common/FavoriteButton.vue'
import { fetchRouteProgress, fetchRoutes } from '@/api/routes'
import { fetchWorks } from '@/api/works'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'
import type { RouteBrief, RouteProgress, WorkSummary } from '@/types'

const PAGE_SIZE = 9

const route = useRoute()
const router = useRouter()
const { isLoggedIn } = useAuth()

const list = ref<RouteBrief[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const works = ref<WorkSummary[]>([])
const progressMap = ref<Record<number, RouteProgress>>({})

const filters = reactive({
  workId: undefined as number | undefined,
  sourceType: '' as '' | 'official' | 'user',
  keyword: '',
})

const hasFilter = computed(
  () => Boolean(filters.workId || filters.sourceType || filters.keyword.trim()),
)

/** 收藏结果回写卡片（后端返回最新计数） */
function applyFavorite(item: RouteBrief, state: { favorited: boolean; favoriteCount: number }) {
  item.favorited = state.favorited
  item.favoriteCount = state.favoriteCount
}

async function loadWorks() {
  try {
    const result = await fetchWorks({ page: 1, size: 50 })
    works.value = result.list
  } catch {
    // 筛选项加载失败不阻塞列表
  }
}

async function loadProgress(items: RouteBrief[]) {
  progressMap.value = {}
  if (!isLoggedIn.value || !items.length) return
  const results = await Promise.allSettled(items.map((item) => fetchRouteProgress(item.id)))
  const map: Record<number, RouteProgress> = {}
  results.forEach((result, index) => {
    if (result.status === 'fulfilled') map[items[index].id] = result.value
  })
  progressMap.value = map
}

async function load() {
  loading.value = true
  try {
    const result = await fetchRoutes({
      workId: filters.workId,
      sourceType: filters.sourceType || undefined,
      keyword: filters.keyword.trim() || undefined,
      page: page.value,
      size: PAGE_SIZE,
    })
    list.value = result.list
    total.value = result.total
    void loadProgress(result.list)
  } catch (error) {
    list.value = []
    total.value = 0
    showToast(error instanceof Error ? error.message : '路线加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function applyFilter() {
  page.value = 1
  void load()
}

function resetFilter() {
  filters.workId = undefined
  filters.sourceType = ''
  filters.keyword = ''
  applyFilter()
}

function changePage(next: number) {
  page.value = next
  void load()
}

function goNewRoute() {
  if (!isLoggedIn.value) {
    void router.push({ path: '/login', query: { redirect: '/routes/new' } })
    return
  }
  void router.push('/routes/new')
}

function openRoute(id: number) {
  void router.push(`/routes/${id}`)
}

function progressText(id: number): string {
  const progress = progressMap.value[id]
  if (!progress) return ''
  return `已完成 ${progress.completed} / ${progress.total}`
}

/** 支持从作品页带入 workId / sourceType 筛选 */
function applyQuery() {
  const workId = Number(route.query.workId)
  if (Number.isFinite(workId) && workId > 0) filters.workId = workId
  const sourceType = route.query.sourceType
  if (sourceType === 'official' || sourceType === 'user') filters.sourceType = sourceType
}

watch(
  () => route.query,
  () => {
    applyQuery()
    applyFilter()
  },
)

onMounted(() => {
  applyQuery()
  void Promise.all([loadWorks(), load()])
})
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <header class="flex flex-wrap items-end justify-between gap-3">
      <div>
        <p class="text-[12px] tracking-[0.18em] text-[#8C5E38] uppercase">Routes</p>
        <h1 class="font-display mt-1 flex items-center gap-2 text-[24px] leading-tight text-[#2C2620]">
          <RouteIcon class="h-5 w-5 text-[#B0472F]" />
          探访路线
        </h1>
        <p class="mt-1.5 text-[13px] text-[#7C746A]">
          把书中的地点按顺序串成一条走线，逐站打卡即可点亮完成度。
        </p>
      </div>
      <button
        class="flex cursor-pointer items-center gap-1.5 rounded-full bg-[#2C2620] px-5 py-2 text-[13px] text-[#F8F4EC] transition-colors hover:bg-[#443C32]"
        @click="goNewRoute"
      >
        <Plus class="h-3.5 w-3.5" />
        新建路线
      </button>
    </header>

    <!-- 筛选条 -->
    <div class="mt-5 flex flex-wrap items-center gap-2 rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-4 py-3">
      <label class="flex items-center gap-1.5 text-[12px] text-[#7C746A]">
        作品
        <select
          v-model="filters.workId"
          class="cursor-pointer rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2.5 py-1.5 text-[12px] text-[#3B342C] outline-none focus:border-[#3C4F4E]"
          @change="applyFilter"
        >
          <option :value="undefined">全部作品</option>
          <option v-for="work in works" :key="work.id" :value="work.id">《{{ work.title }}》</option>
        </select>
      </label>

      <label class="flex items-center gap-1.5 text-[12px] text-[#7C746A]">
        来源
        <select
          v-model="filters.sourceType"
          class="cursor-pointer rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2.5 py-1.5 text-[12px] text-[#3B342C] outline-none focus:border-[#3C4F4E]"
          @change="applyFilter"
        >
          <option value="">全部来源</option>
          <option value="official">官方路线</option>
          <option value="user">书友自建</option>
        </select>
      </label>

      <div class="flex items-center gap-1.5">
        <input
          v-model="filters.keyword"
          type="text"
          placeholder="搜索路线名称"
          class="w-[170px] rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2.5 py-1.5 text-[12px] text-[#3B342C] outline-none placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
          @keyup.enter="applyFilter"
        />
        <button
          class="flex cursor-pointer items-center gap-1 rounded-lg border border-[#D9D0BE] px-2.5 py-1.5 text-[12px] text-[#5A625F] transition-colors hover:border-[#3C4F4E]"
          @click="applyFilter"
        >
          <Search class="h-3.5 w-3.5" />
          搜索
        </button>
      </div>

      <button
        v-if="hasFilter"
        class="ml-auto cursor-pointer border-none bg-transparent text-[12px] text-[#7C746A] transition-colors hover:text-[#2C2620]"
        @click="resetFilter"
      >
        清除筛选
      </button>
      <span v-else class="ml-auto text-[11px] text-[#9AA29C]">共 {{ total }} 条路线</span>
    </div>

    <div v-if="loading" class="flex items-center justify-center gap-2 py-20 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在铺开路线…
    </div>

    <template v-else-if="list.length">
      <div class="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <div v-for="item in list" :key="item.id" class="group relative">
          <button
            class="w-full overflow-hidden rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] text-left transition-transform hover:-translate-y-0.5 hover:shadow-md"
            @click="openRoute(item.id)"
          >
            <!-- 封面：无封面时用纸底纹样 -->
            <div class="relative h-[120px] overflow-hidden bg-[#EFE8DA]">
              <img
                v-if="item.coverUrl"
                :src="item.coverUrl"
                :alt="item.name"
                class="h-full w-full object-cover"
              />
              <div
                v-else
                class="flex h-full w-full items-center justify-center"
                style="background-image: repeating-linear-gradient(135deg, rgba(60, 79, 78, 0.05) 0 6px, transparent 6px 12px)"
              >
                <Compass class="h-7 w-7 text-[#8C5E38]/60" />
              </div>
              <span
                class="absolute top-2 left-2 rounded-[2px] px-1.5 py-0.5 text-[11px]"
                :class="
                  item.sourceType === 1
                    ? 'bg-[#B0472F] text-[#F8F4EC]'
                    : 'bg-[#3C4F4E] text-[#F8F4EC]'
                "
              >
                {{ item.sourceType === 1 ? '官方' : '书友自建' }}
              </span>
            </div>

            <div class="px-4 py-3">
              <h2 class="font-display truncate text-[16px] text-[#2C2620]">{{ item.name }}</h2>
              <p class="mt-0.5 truncate text-[12px] text-[#7C746A]">
                {{ item.workTitle ? `《${item.workTitle}》` : '未关联作品' }}
              </p>
              <p v-if="item.summary" class="mt-1 line-clamp-2 text-[12px] leading-5 text-[#9AA29C]">
                {{ item.summary }}
              </p>
              <div class="mt-2 flex items-center justify-between text-[11px]">
                <span class="text-[#9AA29C]">{{ item.stopCount }} 个站点</span>
                <span v-if="progressText(item.id)" class="text-[#B0472F]">{{ progressText(item.id) }}</span>
                <span v-else class="text-[#3C4F4E] opacity-0 transition-opacity group-hover:opacity-100">
                  查看路线 →
                </span>
              </div>
            </div>
          </button>

          <!-- 收藏按钮独立于卡片点击区，避免按钮嵌套 -->
          <div class="absolute top-2 right-2 rounded-full bg-[#FBF8F1]/92 px-2 py-1 shadow-sm">
            <FavoriteButton
              :route-id="item.id"
              :favorite-count="item.favoriteCount ?? 0"
              :favorited="item.favorited ?? false"
              @change="(state) => applyFavorite(item, state)"
            />
          </div>
        </div>
      </div>

      <div class="mt-5">
        <Pagination :page="page" :size="PAGE_SIZE" :total="total" @update:page="changePage" />
      </div>
    </template>

    <EmptyState
      v-else
      title="暂无可探访的路线"
      description="官方路线正在整理中，也可以先到地图上漫游，或自己编排一条走线。"
      class="mt-4"
    >
      <div class="mt-1 flex flex-wrap justify-center gap-2">
        <RouterLink
          to="/"
          class="rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
        >
          回到地图
        </RouterLink>
        <button
          class="cursor-pointer rounded-full border border-[#D9D0BE] px-5 py-2 text-sm text-[#3B342C] transition-colors hover:bg-[#EFE9DC]"
          @click="goNewRoute"
        >
          新建路线
        </button>
      </div>
    </EmptyState>
  </PageLayout>
</template>
