<script setup lang="ts">
/**
 * P-08 个人中心
 * 数据：GET /me（资料卡）+ GET /me/stats（统计）
 *      GET /submissions/mine（我的投稿，可按状态筛选、撤回待审核）
 *      GET /me/checkins（我的打卡，可删除）
 * 我的路线依赖阶段 3 的路线接口，此处仅保留入口占位。
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  BookMarked,
  Bookmark,
  Footprints,
  Heart,
  Loader2,
  MapPin,
  PenLine,
  Plus,
  Route as RouteIcon,
  Trash2,
} from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import Pagination from '@/components/common/Pagination.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { deleteMyCheckin, fetchMyCheckins, fetchProfile, fetchUserStats } from '@/api/profile'
import { fetchMySubmissions, withdrawSubmission } from '@/api/submissions'
import { fetchMyRoutes, fetchRouteProgress, fetchRoutes, submitRouteDraft, withdrawRouteDraft } from '@/api/routes'
import { fetchMyFavorites } from '@/api/interactions'
import FavoriteButton from '@/components/common/FavoriteButton.vue'
import { showToast } from '@/composables/useToast'
import { formatDate, formatDateTime } from '@/utils/datetime'
import type { ProfileInfo } from '@/api/profile'
import type {
  MyCheckin,
  MyRoute,
  RouteBrief,
  RouteProgress,
  RouteStatus,
  SubmissionBrief,
  SubmissionStatus,
  UserStats,
} from '@/types'

type TabKey = 'submissions' | 'checkins' | 'routes' | 'favorites'
type RouteSub = 'visit' | 'own'

const SUB_PAGE_SIZE = 8
const CHECKIN_PAGE_SIZE = 8
const ROUTE_PAGE_SIZE = 6
const VISIT_PAGE_SIZE = 6
const FAVORITE_PAGE_SIZE = 6

const STATUS_META: Record<SubmissionStatus, { label: string; cls: string }> = {
  0: { label: '待审核', cls: 'bg-[#E0C6A8]/50 text-[#8C5E38]' },
  1: { label: '已通过', cls: 'bg-[#4F7A5A]/12 text-[#4F7A5A]' },
  2: { label: '已拒绝', cls: 'bg-[#8F3626]/10 text-[#8F3626]' },
  3: { label: '已撤回', cls: 'bg-[#9AA29C]/15 text-[#7C746A]' },
}

const STATUS_FILTERS: { label: string; value: SubmissionStatus | undefined }[] = [
  { label: '全部', value: undefined },
  { label: '待审核', value: 0 },
  { label: '已通过', value: 1 },
  { label: '已拒绝', value: 2 },
  { label: '已撤回', value: 3 },
]

const ROUTE_STATUS_META: Record<RouteStatus, { label: string; cls: string }> = {
  0: { label: '草稿', cls: 'bg-[#9AA29C]/15 text-[#7C746A]' },
  1: { label: '待审核', cls: 'bg-[#E0C6A8]/50 text-[#8C5E38]' },
  2: { label: '已发布', cls: 'bg-[#4F7A5A]/12 text-[#4F7A5A]' },
  3: { label: '已拒绝', cls: 'bg-[#8F3626]/10 text-[#8F3626]' },
  4: { label: '已撤回', cls: 'bg-[#9AA29C]/15 text-[#7C746A]' },
  5: { label: '已下架', cls: 'bg-[#9AA29C]/15 text-[#7C746A]' },
}

const TABS: { key: TabKey; label: string; icon: typeof PenLine }[] = [
  { key: 'submissions', label: '我的投稿', icon: PenLine },
  { key: 'checkins', label: '我的打卡', icon: Footprints },
  { key: 'routes', label: '我的路线', icon: RouteIcon },
  { key: 'favorites', label: '我的收藏', icon: Bookmark },
]

const ROUTE_SUBS: { key: RouteSub; label: string }[] = [
  { key: 'visit', label: '探访进度' },
  { key: 'own', label: '我的自建' },
]

const route = useRoute()
const router = useRouter()

const profile = ref<ProfileInfo | null>(null)
const stats = ref<UserStats | null>(null)
const profileLoading = ref(true)

const tab = ref<TabKey>('submissions')

const submissions = ref<SubmissionBrief[]>([])
const submissionTotal = ref(0)
const submissionPage = ref(1)
const submissionStatus = ref<SubmissionStatus | undefined>(undefined)
const submissionsLoading = ref(false)

const checkins = ref<MyCheckin[]>([])
const checkinTotal = ref(0)
const checkinPage = ref(1)
const checkinsLoading = ref(false)

const myRoutes = ref<MyRoute[]>([])
const routeTotal = ref(0)
const routePage = ref(1)
const routesLoading = ref(false)

/** 我的路线：已发布路线的完成度（RT-04） */
const routeSub = ref<RouteSub>('visit')
const visitRoutes = ref<RouteBrief[]>([])
const visitTotal = ref(0)
const visitPage = ref(1)
const visitLoading = ref(false)
const visitProgress = ref<Record<number, RouteProgress>>({})

/** 我的收藏（路线，按收藏时间倒序） */
const favoriteRoutes = ref<RouteBrief[]>([])
const favoriteTotal = ref(0)
const favoritePage = ref(1)
const favoritesLoading = ref(false)

const withdrawTarget = ref<SubmissionBrief | null>(null)
const deleteTarget = ref<MyCheckin | null>(null)
const routeSubmitTarget = ref<MyRoute | null>(null)
const routeWithdrawTarget = ref<MyRoute | null>(null)
const acting = ref(false)

const initial = computed(() => (profile.value?.username ?? '书').slice(0, 1))
const isAdmin = computed(() => profile.value?.role === 'ADMIN')

function normalizeTab(value: unknown): TabKey {
  return value === 'checkins' || value === 'routes' || value === 'favorites' ? value : 'submissions'
}

async function loadProfile() {
  profileLoading.value = true
  try {
    const [info, stat] = await Promise.all([fetchProfile(), fetchUserStats()])
    profile.value = info
    stats.value = stat
  } catch (error) {
    showToast(error instanceof Error ? error.message : '个人信息加载失败', 'error')
  } finally {
    profileLoading.value = false
  }
}

async function loadSubmissions() {
  submissionsLoading.value = true
  try {
    const result = await fetchMySubmissions({
      status: submissionStatus.value,
      page: submissionPage.value,
      size: SUB_PAGE_SIZE,
    })
    submissions.value = result.list
    submissionTotal.value = result.total
  } catch (error) {
    submissions.value = []
    submissionTotal.value = 0
    showToast(error instanceof Error ? error.message : '投稿列表加载失败', 'error')
  } finally {
    submissionsLoading.value = false
  }
}

async function loadCheckins() {
  checkinsLoading.value = true
  try {
    const result = await fetchMyCheckins(checkinPage.value, CHECKIN_PAGE_SIZE)
    checkins.value = result.list
    checkinTotal.value = result.total
  } catch (error) {
    checkins.value = []
    checkinTotal.value = 0
    showToast(error instanceof Error ? error.message : '打卡记录加载失败', 'error')
  } finally {
    checkinsLoading.value = false
  }
}

function switchTab(next: TabKey) {
  tab.value = next
  void router.replace({ query: { ...route.query, tab: next } })
  if (next === 'submissions' && !submissions.value.length) void loadSubmissions()
  if (next === 'checkins' && !checkins.value.length) void loadCheckins()
  if (next === 'routes' && !visitRoutes.value.length) {
    void loadVisitRoutes()
    void loadRoutes()
  }
  if (next === 'favorites' && !favoriteRoutes.value.length) void loadFavorites()
}

async function loadRoutes() {
  routesLoading.value = true
  try {
    const result = await fetchMyRoutes({ page: routePage.value, size: ROUTE_PAGE_SIZE })
    myRoutes.value = result.list
    routeTotal.value = result.total
  } catch (error) {
    myRoutes.value = []
    routeTotal.value = 0
    showToast(error instanceof Error ? error.message : '我的路线加载失败', 'error')
  } finally {
    routesLoading.value = false
  }
}

function changeRoutePage(page: number) {
  routePage.value = page
  void loadRoutes()
}

/** 已发布路线 + 本人完成度（x / N 由后端按成员点位打卡聚合） */
async function loadVisitRoutes() {
  visitLoading.value = true
  try {
    const result = await fetchRoutes({ page: visitPage.value, size: VISIT_PAGE_SIZE })
    visitRoutes.value = result.list
    visitTotal.value = result.total
    void loadVisitProgress(result.list)
  } catch (error) {
    visitRoutes.value = []
    visitTotal.value = 0
    showToast(error instanceof Error ? error.message : '路线加载失败', 'error')
  } finally {
    visitLoading.value = false
  }
}

async function loadVisitProgress(items: RouteBrief[]) {
  if (!items.length) {
    visitProgress.value = {}
    return
  }
  const results = await Promise.allSettled(items.map((item) => fetchRouteProgress(item.id)))
  const map: Record<number, RouteProgress> = {}
  results.forEach((result, index) => {
    if (result.status === 'fulfilled') map[items[index].id] = result.value
  })
  visitProgress.value = map
}

function changeVisitPage(page: number) {
  visitPage.value = page
  void loadVisitRoutes()
}

async function loadFavorites() {
  favoritesLoading.value = true
  try {
    const result = await fetchMyFavorites(favoritePage.value, FAVORITE_PAGE_SIZE)
    favoriteRoutes.value = result.list
    favoriteTotal.value = result.total
  } catch (error) {
    favoriteRoutes.value = []
    favoriteTotal.value = 0
    showToast(error instanceof Error ? error.message : '收藏加载失败', 'error')
  } finally {
    favoritesLoading.value = false
  }
}

function changeFavoritePage(page: number) {
  favoritePage.value = page
  void loadFavorites()
}

/** 在收藏页取消收藏：从当前列表移除并回退一页（与后端 total 保持一致） */
function onFavoriteChange(item: RouteBrief, state: { favorited: boolean; favoriteCount: number }) {
  item.favorited = state.favorited
  item.favoriteCount = state.favoriteCount
  if (!state.favorited) {
    favoriteRoutes.value = favoriteRoutes.value.filter((route) => route.id !== item.id)
    favoriteTotal.value = Math.max(favoriteTotal.value - 1, 0)
    if (!favoriteRoutes.value.length && favoritePage.value > 1) {
      favoritePage.value -= 1
      void loadFavorites()
    }
  }
}

function switchRouteSub(next: RouteSub) {
  routeSub.value = next
  if (next === 'visit' && !visitRoutes.value.length) void loadVisitRoutes()
  if (next === 'own' && !myRoutes.value.length) void loadRoutes()
}

function visitPercent(id: number, fallbackTotal: number): number {
  const progress = visitProgress.value[id]
  const total = progress?.total ?? fallbackTotal
  if (!total) return 0
  return Math.round(((progress?.completed ?? 0) / total) * 100)
}

async function confirmSubmitRoute() {
  const target = routeSubmitTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await submitRouteDraft(target.id)
    showToast('已提交审核', 'success')
    await loadRoutes()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '提交失败', 'error')
  } finally {
    acting.value = false
    routeSubmitTarget.value = null
  }
}

async function confirmWithdrawRoute() {
  const target = routeWithdrawTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await withdrawRouteDraft(target.id)
    showToast('已撤回该路线', 'success')
    await loadRoutes()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '撤回失败', 'error')
  } finally {
    acting.value = false
    routeWithdrawTarget.value = null
  }
}

function changeStatus(value: SubmissionStatus | undefined) {
  submissionStatus.value = value
  submissionPage.value = 1
  void loadSubmissions()
}

function changeSubmissionPage(page: number) {
  submissionPage.value = page
  void loadSubmissions()
}

function changeCheckinPage(page: number) {
  checkinPage.value = page
  void loadCheckins()
}

async function confirmWithdraw() {
  const target = withdrawTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await withdrawSubmission(target.id)
    showToast('已撤回该投稿', 'success')
    await Promise.all([loadSubmissions(), loadProfile()])
  } catch (error) {
    showToast(error instanceof Error ? error.message : '撤回失败', 'error')
  } finally {
    acting.value = false
    withdrawTarget.value = null
  }
}

async function confirmDeleteCheckin() {
  const target = deleteTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await deleteMyCheckin(target.id)
    showToast('已删除该打卡记录', 'success')
    // 删除后当前页可能为空，回退一页
    if (checkins.value.length === 1 && checkinPage.value > 1) checkinPage.value -= 1
    await Promise.all([loadCheckins(), loadProfile()])
  } catch (error) {
    showToast(error instanceof Error ? error.message : '删除失败', 'error')
  } finally {
    acting.value = false
    deleteTarget.value = null
  }
}

watch(
  () => route.query.tab,
  (value) => {
    const next = normalizeTab(value)
    if (next !== tab.value) switchTab(next)
  },
)

onMounted(async () => {
  tab.value = normalizeTab(route.query.tab)
  await loadProfile()
  if (tab.value === 'checkins') await loadCheckins()
  else if (tab.value === 'routes') await Promise.all([loadVisitRoutes(), loadRoutes()])
  else if (tab.value === 'favorites') await loadFavorites()
  else await loadSubmissions()
})
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <div v-if="profileLoading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在翻开你的书页…
    </div>

    <template v-else>
      <!-- 资料卡 + 统计 -->
      <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <div class="flex flex-wrap items-center gap-4">
          <div class="flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-full bg-[#3C4F4E] text-[20px] text-[#F8F4EC]">
            <img
              v-if="profile?.avatarUrl"
              :src="profile.avatarUrl"
              :alt="profile.username"
              class="h-full w-full object-cover"
            />
            <span v-else>{{ initial }}</span>
          </div>

          <div class="min-w-0">
            <div class="flex flex-wrap items-center gap-2">
              <h1 class="font-display text-[22px] leading-tight text-[#2C2620]">
                {{ profile?.username ?? '书友' }}
              </h1>
              <span
                v-if="isAdmin"
                class="rounded-[2px] bg-[#B0472F]/10 px-1.5 py-0.5 text-[11px] text-[#B0472F]"
              >
                管理员
              </span>
              <span v-else class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]">
                书友
              </span>
            </div>
            <p class="mt-1 text-[12px] text-[#7C746A]">
              {{ profile?.email || '未填写邮箱' }}
              <template v-if="profile?.createdAt"> · 注册于 {{ formatDate(profile.createdAt) }}</template>
            </p>
          </div>

          <RouterLink
            :to="`/users/${profile?.id ?? ''}`"
            class="shrink-0 rounded-full border border-[#D9D0BE] px-5 py-2 text-[13px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
          >
            我的公开主页
          </RouterLink>
          <RouterLink
            to="/"
            class="ml-auto shrink-0 rounded-full border border-[#D9D0BE] px-5 py-2 text-[13px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
          >
            去地图看看
          </RouterLink>
        </div>

        <dl class="mt-5 grid grid-cols-3 gap-3 border-t border-dashed border-[#E8E0CF] pt-4">
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <PenLine class="h-3 w-3" />
              投稿数
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#2C2620]">
              {{ stats?.submissionTotal ?? 0 }}
            </dd>
          </div>
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <BookMarked class="h-3 w-3" />
              通过数
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#4F7A5A]">
              {{ stats?.submissionApproved ?? 0 }}
            </dd>
          </div>
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <Footprints class="h-3 w-3" />
              打卡数
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#B0472F]">
              {{ stats?.checkinTotal ?? 0 }}
            </dd>
          </div>
        </dl>
      </section>

      <!-- 管理员：不参与书友内容产出，只给后台入口（PRD 角色矩阵） -->
      <section
        v-if="isAdmin"
        class="mt-5 rounded-2xl border border-dashed border-[#D9D0BE] bg-[#FBF8F1] px-5 py-6"
      >
        <p class="text-[14px] text-[#2C2620]">管理员账号不参与投稿、打卡与自建路线</p>
        <p class="mt-1 text-[12px] leading-5 text-[#7C746A]">
          官方点位与官方路线请在后台创建；书友投稿和打卡的审核也在后台完成。
        </p>
        <RouterLink
          to="/admin"
          class="mt-3 inline-flex items-center gap-1.5 rounded-full bg-[#2C2620] px-4 py-1.5 text-[13px] text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
        >
          进入管理后台
        </RouterLink>
      </section>

      <!-- Tab 切换 -->
      <div v-if="!isAdmin" class="mt-5 flex gap-1 overflow-x-auto border-b border-[#E4DCCB]">
        <button
          v-for="item in TABS"
          :key="item.key"
          class="relative flex shrink-0 cursor-pointer items-center gap-1.5 border-none bg-transparent px-4 py-2.5 text-[13px] whitespace-nowrap transition-colors"
          :class="tab === item.key ? 'text-[#B0472F]' : 'text-[#7C746A] hover:text-[#2C2620]'"
          @click="switchTab(item.key)"
        >
          <component :is="item.icon" class="h-4 w-4" />
          {{ item.label }}
          <span
            v-if="tab === item.key"
            class="absolute inset-x-2 -bottom-px h-[2px] rounded-full bg-[#B0472F]"
          ></span>
        </button>
      </div>

      <!-- 我的投稿 -->
      <section v-if="!isAdmin && tab === 'submissions'" class="mt-4">
        <div class="mb-3 flex flex-wrap items-center gap-1.5">
          <button
            v-for="item in STATUS_FILTERS"
            :key="item.label"
            class="cursor-pointer rounded-full border px-3 py-1 text-[12px] transition-colors"
            :class="
              submissionStatus === item.value
                ? 'border-[#3C4F4E] bg-[#3C4F4E] text-[#F8F4EC]'
                : 'border-[#D9D0BE] bg-transparent text-[#5A625F] hover:border-[#3C4F4E]'
            "
            @click="changeStatus(item.value)"
          >
            {{ item.label }}
          </button>
          <span class="ml-auto text-[11px] text-[#9AA29C]">共 {{ submissionTotal }} 条</span>
        </div>

        <div v-if="submissionsLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
          <Loader2 class="h-4 w-4 animate-spin" />
          加载中…
        </div>

        <template v-else-if="submissions.length">
          <ul class="space-y-3">
            <li
              v-for="item in submissions"
              :key="item.id"
              class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-[15px] font-medium text-[#2C2620]">{{ item.name }}</span>
                <span class="rounded-[2px] px-1.5 py-0.5 text-[11px]" :class="STATUS_META[item.status].cls">
                  {{ STATUS_META[item.status].label }}
                </span>
                <time class="ml-auto text-[11px] text-[#9AA29C]">{{ formatDateTime(item.createdAt) }}</time>
              </div>
              <p class="mt-1 text-[12px] text-[#7C746A]">
                所属作品：{{ item.workTitle ? `《${item.workTitle}》` : '未知作品' }}
              </p>
              <p
                v-if="item.status === 2 && item.reviewComment"
                class="mt-2 rounded-lg border border-[#E3C4BC] bg-[#F8ECE8] px-3 py-2 text-[12px] leading-5 text-[#8F3626]"
              >
                拒绝理由：{{ item.reviewComment }}
              </p>
              <div v-if="item.status === 0" class="mt-2 flex justify-end">
                <button
                  class="flex cursor-pointer items-center gap-1 rounded-full border border-[#D9D0BE] px-3 py-1 text-[12px] text-[#7C746A] transition-colors hover:border-[#8F3626] hover:text-[#8F3626]"
                  @click="withdrawTarget = item"
                >
                  撤回投稿
                </button>
              </div>
            </li>
          </ul>

          <div class="mt-4">
            <Pagination
              :page="submissionPage"
              :size="SUB_PAGE_SIZE"
              :total="submissionTotal"
              @update:page="changeSubmissionPage"
            />
          </div>
        </template>

        <EmptyState v-else title="还没有投稿记录" description="在地图上发现书中地点，就可以投稿一枚新的书签。">
          <RouterLink
            to="/submit"
            class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
          >
            去投稿
          </RouterLink>
        </EmptyState>
      </section>

      <!-- 我的打卡 -->
      <section v-else-if="!isAdmin && tab === 'checkins'" class="mt-4">
        <div v-if="checkinsLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
          <Loader2 class="h-4 w-4 animate-spin" />
          加载中…
        </div>

        <template v-else-if="checkins.length">
          <ul class="space-y-3">
            <li
              v-for="item in checkins"
              :key="item.id"
              class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <RouterLink
                  :to="`/locations/${item.locationId}`"
                  class="flex items-center gap-1 text-[14px] text-[#2C2620] no-underline transition-opacity hover:opacity-70"
                >
                  <MapPin class="h-3.5 w-3.5 text-[#B0472F]" />
                  {{ item.locationName || '点位已下架' }}
                </RouterLink>
                <span v-if="item.workTitle" class="text-[12px] text-[#7C746A]">《{{ item.workTitle }}》</span>
                <time class="ml-auto text-[11px] text-[#9AA29C]">{{ formatDateTime(item.checkinTime) }}</time>
              </div>

              <p class="mt-1.5 text-[13px] leading-6 text-[#3B342C]">
                {{ item.content || '这次打卡没有留下文字。' }}
              </p>

              <div v-if="item.images.length" class="mt-2 flex flex-wrap gap-2">
                <a
                  v-for="image in item.images"
                  :key="image"
                  :href="image"
                  target="_blank"
                  rel="noopener"
                  class="h-16 w-16 overflow-hidden rounded-[4px] border border-[#E8E0CF]"
                >
                  <img :src="image" alt="打卡现场图" class="h-full w-full object-cover" />
                </a>
              </div>

              <div class="mt-2 flex items-center justify-between">
                <span class="flex items-center gap-1 text-[12px] text-[#9AA29C]">
                  <Heart class="h-3.5 w-3.5" :class="item.likeCount ? 'text-[#B0472F]' : ''" />
                  {{ item.likeCount ? `收到 ${item.likeCount} 个赞` : '还没有收到赞' }}
                </span>
                <button
                  class="flex cursor-pointer items-center gap-1 border-none bg-transparent p-0 text-[12px] text-[#9AA29C] transition-colors hover:text-[#8F3626]"
                  @click="deleteTarget = item"
                >
                  <Trash2 class="h-3 w-3" />
                  删除记录
                </button>
              </div>
            </li>
          </ul>

          <div class="mt-4">
            <Pagination
              :page="checkinPage"
              :size="CHECKIN_PAGE_SIZE"
              :total="checkinTotal"
              @update:page="changeCheckinPage"
            />
          </div>
        </template>

        <EmptyState v-else title="还没有打卡记录" description="到书中地点走一走，上传一张现场照片即可打卡。">
          <RouterLink
            to="/"
            class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
          >
            回到地图
          </RouterLink>
        </EmptyState>
      </section>

      <!-- 我的路线 -->
      <section v-else-if="!isAdmin && tab === 'routes'" class="mt-4">
        <!-- 子页签：已发布路线进度 / 我的自建路线 -->
        <div class="mb-3 flex gap-1 border-b border-[#E4DCCB]">
          <button
            v-for="item in ROUTE_SUBS"
            :key="item.key"
            class="relative cursor-pointer border-none bg-transparent px-3 py-2 text-[13px] transition-colors"
            :class="routeSub === item.key ? 'text-[#B0472F]' : 'text-[#7C746A] hover:text-[#2C2620]'"
            @click="switchRouteSub(item.key)"
          >
            {{ item.label }}
            <span
              v-if="routeSub === item.key"
              class="absolute inset-x-2 -bottom-px h-[2px] rounded-full bg-[#B0472F]"
            ></span>
          </button>
        </div>

        <!-- 已发布路线的本人完成度（RT-04） -->
        <template v-if="routeSub === 'visit'">
          <div class="mb-3 flex items-center justify-between">
            <span class="text-[11px] text-[#9AA29C]">共 {{ visitTotal }} 条已发布路线</span>
            <RouterLink
              to="/routes"
              class="text-[12px] text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
            >
              去路线库 →
            </RouterLink>
          </div>

          <div
            v-if="visitLoading"
            class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]"
          >
            <Loader2 class="h-4 w-4 animate-spin" />
            加载中…
          </div>

          <template v-else-if="visitRoutes.length">
            <ul class="space-y-3">
              <li
                v-for="item in visitRoutes"
                :key="item.id"
                class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
              >
                <div class="flex flex-wrap items-center gap-2">
                  <span class="text-[15px] font-medium text-[#2C2620]">{{ item.name }}</span>
                  <span
                    class="rounded-[2px] px-1.5 py-0.5 text-[11px]"
                    :class="
                      item.sourceType === 1
                        ? 'bg-[#B0472F]/10 text-[#B0472F]'
                        : 'bg-[#3C4F4E]/10 text-[#3C4F4E]'
                    "
                  >
                    {{ item.sourceType === 1 ? '官方' : '书友自建' }}
                  </span>
                  <span class="text-[11px] text-[#9AA29C]">{{ item.stopCount }} 个站点</span>
                  <span
                    v-if="
                      visitProgress[item.id]?.total &&
                      visitProgress[item.id].completed >= visitProgress[item.id].total
                    "
                    class="rounded-[2px] bg-[#4F7A5A]/12 px-1.5 py-0.5 text-[11px] text-[#4F7A5A]"
                  >
                    已完成
                  </span>
                  <span v-if="item.workTitle" class="ml-auto text-[12px] text-[#7C746A]">
                    《{{ item.workTitle }}》
                  </span>
                </div>

                <div class="mt-2">
                  <div class="flex items-center justify-between text-[11px] text-[#9AA29C]">
                    <span>走访进度</span>
                    <span class="text-[#B0472F]">
                      已完成 {{ visitProgress[item.id]?.completed ?? 0 }} /
                      {{ visitProgress[item.id]?.total ?? item.stopCount }}
                    </span>
                  </div>
                  <div class="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-[#E8E0CF]">
                    <div
                      class="h-full rounded-full bg-[#B0472F] transition-all"
                      :style="{ width: `${visitPercent(item.id, item.stopCount)}%` }"
                    ></div>
                  </div>
                </div>

                <div class="mt-2 flex justify-end">
                  <RouterLink
                    :to="`/routes/${item.id}`"
                    class="rounded-full border border-[#3C4F4E]/40 px-3 py-1 text-[12px] text-[#3C4F4E] no-underline transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
                  >
                    查看路线
                  </RouterLink>
                </div>
              </li>
            </ul>

            <div class="mt-4">
              <Pagination
                :page="visitPage"
                :size="VISIT_PAGE_SIZE"
                :total="visitTotal"
                @update:page="changeVisitPage"
              />
            </div>
          </template>

          <EmptyState
            v-else
            title="还没有可探访的路线"
            description="路线由书中点位串联而成，先去地图上看看有哪些地点吧。"
          >
            <RouterLink
              to="/"
              class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
            >
              回到地图
            </RouterLink>
          </EmptyState>
        </template>

        <!-- 我的自建路线 -->
        <template v-else>
          <div class="mb-3 flex items-center justify-between">
            <span class="text-[11px] text-[#9AA29C]">共 {{ routeTotal }} 条自建路线</span>
            <RouterLink
              to="/routes/new"
              class="flex items-center gap-1 rounded-full border border-[#D9D0BE] px-3 py-1 text-[12px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
            >
              <Plus class="h-3 w-3" />
              新建路线
            </RouterLink>
          </div>

        <div v-if="routesLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
          <Loader2 class="h-4 w-4 animate-spin" />
          加载中…
        </div>

        <template v-else-if="myRoutes.length">
          <ul class="space-y-3">
            <li
              v-for="item in myRoutes"
              :key="item.id"
              class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-[15px] font-medium text-[#2C2620]">{{ item.name }}</span>
                <span class="rounded-[2px] px-1.5 py-0.5 text-[11px]" :class="ROUTE_STATUS_META[item.status].cls">
                  {{ ROUTE_STATUS_META[item.status].label }}
                </span>
                <span class="text-[11px] text-[#9AA29C]">{{ item.stopCount }} 个站点</span>
                <span v-if="item.workTitle" class="ml-auto text-[12px] text-[#7C746A]">
                  《{{ item.workTitle }}》
                </span>
              </div>

              <p v-if="item.summary" class="mt-1 line-clamp-2 text-[12px] leading-5 text-[#5A625F]">
                {{ item.summary }}
              </p>

              <div class="mt-2">
                <div class="flex items-center justify-between text-[11px] text-[#9AA29C]">
                  <span>走访进度</span>
                  <span class="text-[#B0472F]">
                    已完成 {{ item.progress.completed }} / {{ item.progress.total }}
                  </span>
                </div>
                <div class="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-[#E8E0CF]">
                  <div
                    class="h-full rounded-full bg-[#B0472F] transition-all"
                    :style="{
                      width: `${item.progress.total ? Math.round((item.progress.completed / item.progress.total) * 100) : 0}%`,
                    }"
                  ></div>
                </div>
              </div>

              <p
                v-if="item.status === 3 && item.reviewComment"
                class="mt-2 rounded-lg border border-[#E3C4BC] bg-[#F8ECE8] px-3 py-2 text-[12px] leading-5 text-[#8F3626]"
              >
                拒绝理由：{{ item.reviewComment }}
              </p>

              <div class="mt-2 flex flex-wrap justify-end gap-2">
                <RouterLink
                  v-if="item.status === 0"
                  :to="`/routes/${item.id}/edit`"
                  class="rounded-full border border-[#D9D0BE] px-3 py-1 text-[12px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
                >
                  编辑草稿
                </RouterLink>
                <button
                  v-if="item.status === 0 && item.stopCount >= 2"
                  class="cursor-pointer rounded-full bg-[#B0472F] px-3 py-1 text-[12px] text-[#F8F4EC] transition-colors hover:bg-[#9A3C27]"
                  @click="routeSubmitTarget = item"
                >
                  提交审核
                </button>
                <button
                  v-if="item.status === 1"
                  class="cursor-pointer rounded-full border border-[#D9D0BE] px-3 py-1 text-[12px] text-[#7C746A] transition-colors hover:border-[#8F3626] hover:text-[#8F3626]"
                  @click="routeWithdrawTarget = item"
                >
                  撤回审核
                </button>
                <RouterLink
                  v-if="item.status === 2"
                  :to="`/routes/${item.id}`"
                  class="rounded-full border border-[#3C4F4E]/40 px-3 py-1 text-[12px] text-[#3C4F4E] no-underline transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
                >
                  查看路线
                </RouterLink>
              </div>
            </li>
          </ul>

          <div class="mt-4">
            <Pagination
              :page="routePage"
              :size="ROUTE_PAGE_SIZE"
              :total="routeTotal"
              @update:page="changeRoutePage"
            />
          </div>
        </template>

        <EmptyState
          v-else
          title="还没有自建路线"
          description="挑几个书中地点串成走线，提交审核后就能分享给其他书友。"
        >
          <RouterLink
            to="/routes/new"
            class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
          >
            新建路线
          </RouterLink>
        </EmptyState>
        </template>
      </section>

      <!-- 我的收藏（A 档：收藏对象为已发布路线） -->
      <section v-else-if="!isAdmin && tab === 'favorites'" class="mt-4">
        <div class="mb-3 flex items-center justify-between">
          <span class="text-[11px] text-[#9AA29C]">共 {{ favoriteTotal }} 条收藏路线</span>
          <RouterLink
            to="/routes"
            class="text-[12px] text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
          >
            去路线库 →
          </RouterLink>
        </div>

        <div v-if="favoritesLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
          <Loader2 class="h-4 w-4 animate-spin" />
          加载中…
        </div>

        <template v-else-if="favoriteRoutes.length">
          <ul class="space-y-3">
            <li
              v-for="item in favoriteRoutes"
              :key="item.id"
              class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-[15px] font-medium text-[#2C2620]">{{ item.name }}</span>
                <span
                  class="rounded-[2px] px-1.5 py-0.5 text-[11px]"
                  :class="
                    item.sourceType === 1
                      ? 'bg-[#B0472F]/10 text-[#B0472F]'
                      : 'bg-[#3C4F4E]/10 text-[#3C4F4E]'
                  "
                >
                  {{ item.sourceType === 1 ? '官方' : '书友自建' }}
                </span>
                <span class="text-[11px] text-[#9AA29C]">{{ item.stopCount }} 个站点</span>
                <span v-if="item.workTitle" class="ml-auto text-[12px] text-[#7C746A]">
                  《{{ item.workTitle }}》
                </span>
              </div>

              <p v-if="item.summary" class="mt-1 line-clamp-2 text-[12px] leading-5 text-[#5A625F]">
                {{ item.summary }}
              </p>

              <div class="mt-2 flex items-center justify-end gap-3">
                <FavoriteButton
                  :route-id="item.id"
                  :favorite-count="item.favoriteCount ?? 0"
                  :favorited="item.favorited ?? true"
                  @change="(state) => onFavoriteChange(item, state)"
                />
                <RouterLink
                  :to="`/routes/${item.id}`"
                  class="rounded-full border border-[#3C4F4E]/40 px-3 py-1 text-[12px] text-[#3C4F4E] no-underline transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
                >
                  查看路线
                </RouterLink>
              </div>
            </li>
          </ul>

          <div class="mt-4">
            <Pagination
              :page="favoritePage"
              :size="FAVORITE_PAGE_SIZE"
              :total="favoriteTotal"
              @update:page="changeFavoritePage"
            />
          </div>
        </template>

        <EmptyState
          v-else
          title="还没有收藏路线"
          description="在路线库里遇到想走的走线，点一下收藏就会出现在这里。"
        >
          <RouterLink
            to="/routes"
            class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
          >
            去路线库
          </RouterLink>
        </EmptyState>
      </section>
    </template>

    <!-- 撤回确认 -->
    <ConfirmDialog
      :open="withdrawTarget !== null"
      title="撤回这篇投稿？"
      :message="`撤回后「${withdrawTarget?.name ?? ''}」将不再进入审核队列，状态变为已撤回。`"
      confirm-text="确认撤回"
      cancel-text="再想想"
      danger
      @update:open="(value) => { if (!value) withdrawTarget = null }"
      @confirm="confirmWithdraw"
      @cancel="withdrawTarget = null"
    />

    <!-- 删除打卡确认 -->
    <ConfirmDialog
      :open="deleteTarget !== null"
      title="删除这条打卡记录？"
      message="删除后该记录与图片会从点位打卡墙移除，点位到访数同步减少，操作不可恢复。"
      confirm-text="确认删除"
      cancel-text="取消"
      danger
      @update:open="(value) => { if (!value) deleteTarget = null }"
      @confirm="confirmDeleteCheckin"
      @cancel="deleteTarget = null"
    />

    <!-- 提交路线审核确认 -->
    <ConfirmDialog
      :open="routeSubmitTarget !== null"
      title="提交路线审核？"
      :message="`「${routeSubmitTarget?.name ?? ''}」提交后进入待审核，审核期间不可编辑。`"
      confirm-text="提交审核"
      cancel-text="取消"
      @update:open="(value) => { if (!value) routeSubmitTarget = null }"
      @confirm="confirmSubmitRoute"
      @cancel="routeSubmitTarget = null"
    />

    <!-- 撤回路线确认 -->
    <ConfirmDialog
      :open="routeWithdrawTarget !== null"
      title="撤回这条路线？"
      :message="`撤回后「${routeWithdrawTarget?.name ?? ''}」将退出审核队列，状态变为已撤回。`"
      confirm-text="确认撤回"
      cancel-text="再想想"
      danger
      @update:open="(value) => { if (!value) routeWithdrawTarget = null }"
      @confirm="confirmWithdrawRoute"
      @cancel="routeWithdrawTarget = null"
    />
  </PageLayout>
</template>
