<script setup lang="ts">
/**
 * P-13 书友主页（对外唯一内容页）
 *
 * 设计口径（v2.3）：一个页面承担「对外展示 + 本人管理」，不再另设个人中心。
 * - 游客 / 其他书友：打卡、路线（仅已发布）、收藏、留言
 * - 本人：多一个「投稿」页签；打卡可直接删除；路线页签可看探访进度与自建草稿全状态
 * 数据：GET /users/{id}（资料卡）+ /checkins + /routes + /favorites + /messages；
 *      本人管理动作走 /me/* 与 /submissions/mine、/me/routes。
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Bookmark,
  Footprints,
  Heart,
  Loader2,
  MapPin,
  MessageSquare,
  PenLine,
  Plus,
  Route as RouteIcon,
  Send,
  Trash2,
  UserRound,
} from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import Pagination from '@/components/common/Pagination.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import LikeButton from '@/components/common/LikeButton.vue'
import FavoriteButton from '@/components/common/FavoriteButton.vue'
import {
  createUserMessage,
  deleteUserMessage,
  fetchUserCheckins,
  fetchUserFavorites,
  fetchUserMessages,
  fetchUserProfile,
  fetchUserRoutes,
} from '@/api/users'
import { deleteMyCheckin } from '@/api/profile'
import { fetchMySubmissions, withdrawSubmission } from '@/api/submissions'
import { fetchMyRoutes, fetchMyViewedRoutes, fetchRouteProgress, fetchRoutes, submitRouteDraft, withdrawRouteDraft } from '@/api/routes'
import { ApiError } from '@/api/http'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'
import { formatDate, formatDateTime } from '@/utils/datetime'
import type {
  MyCheckin,
  MyRoute,
  RouteBrief,
  RouteProgress,
  RouteStatus,
  SubmissionBrief,
  SubmissionStatus,
  UserMessage,
  UserProfile,
} from '@/types'

type TabKey = 'submissions' | 'checkins' | 'routes' | 'favorites' | 'messages'
type RouteSub = 'visit' | 'own'

const CHECKIN_PAGE_SIZE = 6
const ROUTE_PAGE_SIZE = 6
const MESSAGE_PAGE_SIZE = 10
const MESSAGE_MAX = 300
const SUB_PAGE_SIZE = 8
const MY_ROUTE_PAGE_SIZE = 6
const VISIT_PAGE_SIZE = 6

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

const ROUTE_SUBS: { key: RouteSub; label: string }[] = [
  { key: 'visit', label: '探访进度' },
  { key: 'own', label: '我的自建' },
]

const route = useRoute()
const router = useRouter()
const { user: me, isLoggedIn } = useAuth()

const id = computed(() => Number(route.params.id))
const isSelf = computed(() => me.value != null && Number(me.value.id) === id.value)
/** 管理员不投稿、不打卡，只把主页当名片看，不给管理页签 */
const isSelfReader = computed(() => isSelf.value && me.value?.role !== 'ADMIN')

const profile = ref<UserProfile | null>(null)
const loading = ref(true)
const errorMessage = ref('')
const tab = ref<TabKey>('checkins')

/** 页签：本人多出「投稿」（投稿状态属于私密信息，不给访客看） */
const TABS = computed(() => {
  const base: { key: TabKey; label: string; icon: typeof Footprints }[] = [
    { key: 'checkins', label: '打卡', icon: Footprints },
    { key: 'routes', label: '路线', icon: RouteIcon },
    { key: 'favorites', label: '收藏', icon: Bookmark },
    { key: 'messages', label: '留言', icon: MessageSquare },
  ]
  return isSelfReader.value ? [{ key: 'submissions' as TabKey, label: '投稿', icon: PenLine }, ...base] : base
})

const checkins = ref<MyCheckin[]>([])
const checkinTotal = ref(0)
const checkinPage = ref(1)
const checkinsLoading = ref(false)
const checkinDeleteTarget = ref<MyCheckin | null>(null)

const routes = ref<RouteBrief[]>([])
const routeTotal = ref(0)
const routePage = ref(1)
const routesLoading = ref(false)

const favorites = ref<RouteBrief[]>([])
const favoriteTotal = ref(0)
const favoritePage = ref(1)
const favoritesLoading = ref(false)

/** 本人：我的投稿 */
const submissions = ref<SubmissionBrief[]>([])
const submissionTotal = ref(0)
const submissionPage = ref(1)
const submissionStatus = ref<SubmissionStatus | undefined>(undefined)
const submissionsLoading = ref(false)
const withdrawTarget = ref<SubmissionBrief | null>(null)

/** 本人：路线（探访进度 / 我的自建全状态） */
const routeSub = ref<RouteSub>('visit')
const myRoutes = ref<MyRoute[]>([])
const myRouteTotal = ref(0)
const myRoutePage = ref(1)
const myRoutesLoading = ref(false)
const visitRoutes = ref<RouteBrief[]>([])
const visitTotal = ref(0)
const visitPage = ref(1)
const visitLoading = ref(false)
const visitProgress = ref<Record<number, RouteProgress>>({})
const routeSubmitTarget = ref<MyRoute | null>(null)
const routeWithdrawTarget = ref<MyRoute | null>(null)
const acting = ref(false)

/** 留言板 */
const messages = ref<UserMessage[]>([])
const messageTotal = ref(0)
const messagePage = ref(1)
const messagesLoading = ref(false)
const draft = ref('')
const posting = ref(false)
const deleteTarget = ref<UserMessage | null>(null)
const deleting = ref(false)

const initial = computed(() => (profile.value?.username ?? '书').slice(0, 1))

async function loadProfile() {
  loading.value = true
  errorMessage.value = ''
  try {
    profile.value = await fetchUserProfile(id.value)
  } catch (error) {
    profile.value = null
    errorMessage.value =
      error instanceof ApiError && error.status === 404
        ? '这位书友不存在，或者已经停用了书架。'
        : error instanceof Error
          ? error.message
          : '主页加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function loadCheckins() {
  checkinsLoading.value = true
  try {
    const result = await fetchUserCheckins(id.value, checkinPage.value, CHECKIN_PAGE_SIZE)
    checkins.value = result.list
    checkinTotal.value = result.total
  } catch {
    checkins.value = []
    checkinTotal.value = 0
  } finally {
    checkinsLoading.value = false
  }
}

async function loadRoutes() {
  routesLoading.value = true
  try {
    const result = await fetchUserRoutes(id.value, routePage.value, ROUTE_PAGE_SIZE)
    routes.value = result.list
    routeTotal.value = result.total
  } catch {
    routes.value = []
    routeTotal.value = 0
  } finally {
    routesLoading.value = false
  }
}

async function loadFavorites() {
  favoritesLoading.value = true
  try {
    const result = await fetchUserFavorites(id.value, favoritePage.value, ROUTE_PAGE_SIZE)
    favorites.value = result.list
    favoriteTotal.value = result.total
  } catch {
    favorites.value = []
    favoriteTotal.value = 0
  } finally {
    favoritesLoading.value = false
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

async function loadMyRoutes() {
  myRoutesLoading.value = true
  try {
    const result = await fetchMyRoutes({ page: myRoutePage.value, size: MY_ROUTE_PAGE_SIZE })
    myRoutes.value = result.list
    myRouteTotal.value = result.total
  } catch (error) {
    myRoutes.value = []
    myRouteTotal.value = 0
    showToast(error instanceof Error ? error.message : '自建路线加载失败', 'error')
  } finally {
    myRoutesLoading.value = false
  }
}

/** 本人浏览过的路线 + 完成度（x / N 由后端按成员点位打卡聚合） */
async function loadVisitRoutes() {
  visitLoading.value = true
  try {
    const result = await fetchMyViewedRoutes({ page: visitPage.value, size: VISIT_PAGE_SIZE })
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

function visitPercent(routeId: number, fallbackTotal: number): number {
  const progress = visitProgress.value[routeId]
  const total = progress?.total ?? fallbackTotal
  if (!total) return 0
  return Math.round(((progress?.completed ?? 0) / total) * 100)
}

async function loadMessages() {
  messagesLoading.value = true
  try {
    const result = await fetchUserMessages(id.value, messagePage.value, MESSAGE_PAGE_SIZE)
    messages.value = result.list
    messageTotal.value = result.total
  } catch {
    messages.value = []
    messageTotal.value = 0
  } finally {
    messagesLoading.value = false
  }
}

function switchTab(next: TabKey) {
  tab.value = next
  if (next === 'submissions' && !submissions.value.length) void loadSubmissions()
  if (next === 'checkins' && !checkins.value.length) void loadCheckins()
  if (next === 'favorites' && !favorites.value.length) void loadFavorites()
  if (next === 'messages' && !messages.value.length) void loadMessages()
  if (next === 'routes') {
    if (isSelf.value) {
      if (!visitRoutes.value.length) void loadVisitRoutes()
      if (!myRoutes.value.length) void loadMyRoutes()
    } else if (!routes.value.length) {
      void loadRoutes()
    }
  }
}

function switchRouteSub(next: RouteSub) {
  routeSub.value = next
  if (next === 'visit' && !visitRoutes.value.length) void loadVisitRoutes()
  if (next === 'own' && !myRoutes.value.length) void loadMyRoutes()
}

function changeStatus(value: SubmissionStatus | undefined) {
  submissionStatus.value = value
  submissionPage.value = 1
  void loadSubmissions()
}

async function submitMessage() {
  if (posting.value) return
  if (!isLoggedIn.value) {
    showToast('登录后才能留言', 'info')
    void router.push({ path: '/login', query: { redirect: `/users/${id.value}` } })
    return
  }
  const content = draft.value.trim()
  if (!content) {
    showToast('先写点什么再发布', 'info')
    return
  }
  if (content.length > MESSAGE_MAX) {
    showToast(`留言不能超过 ${MESSAGE_MAX} 字`, 'info')
    return
  }
  posting.value = true
  try {
    await createUserMessage(id.value, content)
    draft.value = ''
    messagePage.value = 1
    await Promise.all([loadMessages(), loadProfile()])
    showToast('留言已发布', 'success')
  } catch (error) {
    showToast(error instanceof Error ? error.message : '留言失败，请重试', 'error')
  } finally {
    posting.value = false
  }
}

async function confirmDeleteMessage() {
  const target = deleteTarget.value
  if (!target || deleting.value) return
  deleting.value = true
  try {
    await deleteUserMessage(id.value, target.id)
    showToast('留言已删除', 'success')
    if (messages.value.length === 1 && messagePage.value > 1) messagePage.value -= 1
    await Promise.all([loadMessages(), loadProfile()])
  } catch (error) {
    showToast(error instanceof Error ? error.message : '删除失败', 'error')
  } finally {
    deleting.value = false
    deleteTarget.value = null
  }
}

/** 本人删除自己的打卡（DELETE /me/checkins/{id}） */
async function confirmDeleteCheckin() {
  const target = checkinDeleteTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await deleteMyCheckin(target.id)
    showToast('已删除该打卡记录', 'success')
    if (checkins.value.length === 1 && checkinPage.value > 1) checkinPage.value -= 1
    await Promise.all([loadCheckins(), loadProfile()])
  } catch (error) {
    showToast(error instanceof Error ? error.message : '删除失败', 'error')
  } finally {
    acting.value = false
    checkinDeleteTarget.value = null
  }
}

async function confirmWithdrawSubmission() {
  const target = withdrawTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await withdrawSubmission(target.id)
    showToast('已撤回该投稿', 'success')
    await loadSubmissions()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '撤回失败', 'error')
  } finally {
    acting.value = false
    withdrawTarget.value = null
  }
}

async function confirmSubmitRoute() {
  const target = routeSubmitTarget.value
  if (!target || acting.value) return
  acting.value = true
  try {
    await submitRouteDraft(target.id)
    showToast('已提交审核', 'success')
    await loadMyRoutes()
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
    await loadMyRoutes()
  } catch (error) {
    showToast(error instanceof Error ? error.message : '撤回失败', 'error')
  } finally {
    acting.value = false
    routeWithdrawTarget.value = null
  }
}

function changeCheckinPage(page: number) {
  checkinPage.value = page
  void loadCheckins()
}

function changeRoutePage(page: number) {
  routePage.value = page
  void loadRoutes()
}

function changeFavoritePage(page: number) {
  favoritePage.value = page
  void loadFavorites()
}

function changeSubmissionPage(page: number) {
  submissionPage.value = page
  void loadSubmissions()
}

function changeMyRoutePage(page: number) {
  myRoutePage.value = page
  void loadMyRoutes()
}

function changeVisitPage(page: number) {
  visitPage.value = page
  void loadVisitRoutes()
}

function changeMessagePage(page: number) {
  messagePage.value = page
  void loadMessages()
}

/** 点赞结果回写（后端返回最新计数） */
function applyLike(item: MyCheckin, state: { liked: boolean; likeCount: number }) {
  item.liked = state.liked
  item.likeCount = state.likeCount
}

/** 收藏结果回写 */
function applyFavorite(item: RouteBrief, state: { favorited: boolean; favoriteCount: number }) {
  item.favorited = state.favorited
  item.favoriteCount = state.favoriteCount
}

/** 收藏页签：取消收藏立即从列表移除，不必等刷新 */
function handleFavoriteToggle(item: RouteBrief, state: { favorited: boolean; favoriteCount: number }) {
  if (state.favorited) {
    applyFavorite(item, state)
    return
  }
  favorites.value = favorites.value.filter((route) => route.id !== item.id)
  favoriteTotal.value = Math.max(favoriteTotal.value - 1, 0)
  // 当前页被清空且不是第一页时回退一页，保持分页连续
  if (!favorites.value.length && favoritePage.value > 1) {
    favoritePage.value -= 1
    void loadFavorites()
  }
}

async function bootstrap() {
  await loadProfile()
  if (!profile.value) return
  // 兼容 /profile?tab=xxx 转发过来的页签（投稿页签仅本人可见）
  const wanted = normalizeTab(route.query.tab)
  tab.value = wanted === 'submissions' && !isSelfReader.value ? 'checkins' : wanted
  if (tab.value === 'checkins') await loadCheckins()
  else if (tab.value === 'submissions') await loadSubmissions()
  else if (tab.value === 'favorites') await loadFavorites()
  else if (tab.value === 'messages') await loadMessages()
  else await Promise.all([loadVisitRoutes(), loadMyRoutes()])
}

function normalizeTab(value: unknown): TabKey {
  return value === 'submissions' || value === 'routes' || value === 'favorites' || value === 'messages'
    ? value
    : 'checkins'
}

watch(
  () => route.params.id,
  () => {
    checkins.value = []
    routes.value = []
    favorites.value = []
    messages.value = []
    submissions.value = []
    myRoutes.value = []
    visitRoutes.value = []
    visitProgress.value = {}
    checkinTotal.value = 0
    routeTotal.value = 0
    favoriteTotal.value = 0
    messageTotal.value = 0
    submissionTotal.value = 0
    myRouteTotal.value = 0
    visitTotal.value = 0
    checkinPage.value = 1
    routePage.value = 1
    favoritePage.value = 1
    messagePage.value = 1
    submissionPage.value = 1
    myRoutePage.value = 1
    visitPage.value = 1
    draft.value = ''
    tab.value = 'checkins'
    void bootstrap()
  },
)

onMounted(bootstrap)
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在翻开这位书友的书页…
    </div>

    <EmptyState v-else-if="!profile" title="没有找到这位书友" :description="errorMessage">
      <RouterLink
        to="/"
        class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        回到地图
      </RouterLink>
    </EmptyState>

    <template v-else>
      <!-- 资料卡 -->
      <section class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <div class="flex flex-wrap items-center gap-4">
          <div
            class="flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-full bg-[#3C4F4E] text-[20px] text-[#F8F4EC]"
          >
            <img
              v-if="profile.avatarUrl"
              :src="profile.avatarUrl"
              :alt="profile.username"
              class="h-full w-full object-cover"
            />
            <span v-else>{{ initial }}</span>
          </div>

          <div class="min-w-0">
            <div class="flex flex-wrap items-center gap-2">
              <h1 class="font-display text-[22px] leading-tight text-[#2C2620]">
                {{ profile.username }}
              </h1>
              <span
                v-if="isSelf"
                class="rounded-[2px] bg-[#B0472F]/10 px-1.5 py-0.5 text-[11px] text-[#B0472F]"
              >
                这是你
              </span>
            </div>
            <p class="mt-1 text-[12px] text-[#7C746A]">
              <template v-if="profile.createdAt">注册于 {{ formatDate(profile.createdAt) }}</template>
              <template v-else>书友</template>
            </p>
          </div>

          <RouterLink
            v-if="isSelf"
            to="/settings"
            class="ml-auto shrink-0 rounded-full border border-[#D9D0BE] px-5 py-2 text-[13px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
          >
            编辑资料
          </RouterLink>
        </div>

        <dl class="mt-5 grid grid-cols-2 gap-3 border-t border-dashed border-[#E8E0CF] pt-4 sm:grid-cols-5">
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <Footprints class="h-3 w-3" />
              打卡
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#2C2620]">
              {{ profile.checkinCount }}
            </dd>
          </div>
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <Heart class="h-3 w-3" />
              收到赞
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#B0472F]">
              {{ profile.likeReceived }}
            </dd>
          </div>
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <Bookmark class="h-3 w-3" />
              收藏路线
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#3C4F4E]">
              {{ profile.favoriteCount }}
            </dd>
          </div>
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <RouteIcon class="h-3 w-3" />
              自建路线
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#8C5E38]">
              {{ profile.routeCount }}
            </dd>
          </div>
          <div>
            <dt class="flex items-center gap-1 text-[11px] text-[#7C746A]">
              <MessageSquare class="h-3 w-3" />
              留言
            </dt>
            <dd class="font-display mt-0.5 text-[22px] leading-none text-[#4F7A5A]">
              {{ profile.messageCount ?? 0 }}
            </dd>
          </div>
        </dl>
      </section>

      <!-- 页签 -->
      <div class="mt-5 flex gap-1 overflow-x-auto border-b border-[#E4DCCB]">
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

      <!-- 我的投稿（仅本人） -->
      <section v-if="tab === 'submissions'" class="mt-4">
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

      <!-- 打卡 -->
      <section v-if="tab === 'checkins'" class="mt-4">
        <div class="mb-3 flex items-center justify-between">
          <span class="text-[11px] text-[#9AA29C]">共 {{ checkinTotal }} 条公开打卡</span>
        </div>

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

              <div class="mt-2 flex items-center justify-end gap-3">
                <button
                  v-if="isSelf"
                  class="flex cursor-pointer items-center gap-1 border-none bg-transparent p-0 text-[12px] text-[#9AA29C] transition-colors hover:text-[#8F3626]"
                  @click="checkinDeleteTarget = item"
                >
                  <Trash2 class="h-3 w-3" />
                  删除
                </button>
                <LikeButton
                  :checkin-id="item.id"
                  :like-count="item.likeCount ?? 0"
                  :liked="item.liked ?? false"
                  @change="(state) => applyLike(item, state)"
                />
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

        <EmptyState
          v-else
          title="还没有公开打卡"
          description="到书中地点走一走，上传一张现场照片就能留下一条打卡。"
        >
          <RouterLink
            to="/"
            class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
          >
            回到地图
          </RouterLink>
        </EmptyState>
      </section>

      <!-- 路线：本人可看全部状态，访客只看已发布 -->
      <section v-if="tab === 'routes'" class="mt-4">
        <!-- 本人视角：探访进度 / 我的自建 -->
        <template v-if="isSelf">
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

          <template v-if="routeSub === 'visit'">
            <div class="mb-3 flex items-center justify-between">
              <span class="text-[11px] text-[#9AA29C]">共 {{ visitTotal }} 条浏览过的路线</span>
              <RouterLink
                to="/routes"
                class="text-[12px] text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
              >
                去路线库 →
              </RouterLink>
            </div>

            <div v-if="visitLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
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
                        item.sourceType === 1 ? 'bg-[#B0472F]/10 text-[#B0472F]' : 'bg-[#3C4F4E]/10 text-[#3C4F4E]'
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
              title="还没有浏览过路线"
              description="在路线库里打开一条路线，返回这里就能看到自己的探访进度。"
            >
              <RouterLink
                to="/routes"
                class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
              >
                去路线库
              </RouterLink>
            </EmptyState>
          </template>

          <template v-else>
            <div class="mb-3 flex items-center justify-between">
              <span class="text-[11px] text-[#9AA29C]">共 {{ myRouteTotal }} 条自建路线（含草稿与审核中）</span>
              <RouterLink
                to="/routes/new"
                class="flex items-center gap-1 rounded-full border border-[#D9D0BE] px-3 py-1 text-[12px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
              >
                <Plus class="h-3 w-3" />
                新建路线
              </RouterLink>
            </div>

            <div v-if="myRoutesLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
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
                    <span
                      v-if="item.status !== 2"
                      class="rounded-[2px] bg-[#9AA29C]/15 px-1.5 py-0.5 text-[11px] text-[#7C746A]"
                    >
                      仅自己可见
                    </span>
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
                  :page="myRoutePage"
                  :size="MY_ROUTE_PAGE_SIZE"
                  :total="myRouteTotal"
                  @update:page="changeMyRoutePage"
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
        </template>

        <!-- 访客视角：只显示已发布的自建路线 -->
        <template v-else>
          <div class="mb-3 text-[11px] text-[#9AA29C]">共 {{ routeTotal }} 条已发布的自建路线</div>

          <div v-if="routesLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
            <Loader2 class="h-4 w-4 animate-spin" />
            加载中…
          </div>

          <template v-else-if="routes.length">
            <ul class="space-y-3">
              <li
                v-for="item in routes"
                :key="item.id"
                class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
              >
                <div class="flex flex-wrap items-center gap-2">
                  <span class="text-[15px] font-medium text-[#2C2620]">{{ item.name }}</span>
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
                    :favorited="item.favorited ?? false"
                    @change="(state) => applyFavorite(item, state)"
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
                :page="routePage"
                :size="ROUTE_PAGE_SIZE"
                :total="routeTotal"
                @update:page="changeRoutePage"
              />
            </div>
          </template>

          <EmptyState v-else title="还没有发布过自建路线" description="把几个书中地点串成走线，审核通过后就会出现在这里。" />
        </template>
      </section>

      <!-- 收藏 -->
      <section v-if="tab === 'favorites'" class="mt-4">
        <div class="mb-3 text-[11px] text-[#9AA29C]">共 {{ favoriteTotal }} 条收藏路线</div>

        <div v-if="favoritesLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
          <Loader2 class="h-4 w-4 animate-spin" />
          加载中…
        </div>

        <template v-else-if="favorites.length">
          <ul class="space-y-3">
            <li
              v-for="item in favorites"
              :key="item.id"
              class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-[15px] font-medium text-[#2C2620]">{{ item.name }}</span>
                <span
                  class="rounded-[2px] px-1.5 py-0.5 text-[11px]"
                  :class="item.sourceType === 1 ? 'bg-[#B0472F]/10 text-[#B0472F]' : 'bg-[#3C4F4E]/10 text-[#3C4F4E]'"
                >
                  {{ item.sourceType === 1 ? '官方' : '书友自建' }}
                </span>
                <span class="text-[11px] text-[#9AA29C]">{{ item.stopCount }} 个站点</span>
                <span v-if="item.workTitle" class="ml-auto text-[12px] text-[#7C746A]">
                  《{{ item.workTitle }}》
                </span>
              </div>
              <div class="mt-2 flex items-center justify-end gap-3">
                <FavoriteButton
                  :route-id="item.id"
                  :favorite-count="item.favoriteCount ?? 0"
                  :favorited="item.favorited ?? false"
                  @change="(state) => handleFavoriteToggle(item, state)"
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
              :size="ROUTE_PAGE_SIZE"
              :total="favoriteTotal"
              @update:page="changeFavoritePage"
            />
          </div>
        </template>

        <EmptyState v-else title="还没有收藏路线" description="在路线库里遇到想走的走线，点一下收藏就会出现。" />
      </section>

      <!-- 留言 -->
      <section v-if="tab === 'messages'" class="mt-4">
        <div class="mb-3 text-[11px] text-[#9AA29C]">共 {{ messageTotal }} 条留言 · 时间倒序</div>

        <div
          v-if="isSelf"
          class="rounded-2xl border border-dashed border-[#D9D0BE] bg-[#FBF8F1] px-5 py-4 text-[13px] text-[#7C746A]"
        >
          这是你自己的留言板，书友的留言会出现在下面，你可以删除任意一条。
        </div>
        <div v-else class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4">
          <textarea
            v-model="draft"
            :maxlength="MESSAGE_MAX"
            rows="3"
            :placeholder="isLoggedIn ? '给这位书友留句话吧…' : '登录后可以留言'"
            class="w-full resize-none rounded-xl border border-[#D9D0BE] bg-white px-3 py-2 text-[13px] leading-6 text-[#2C2620] outline-none placeholder:text-[#B6BDB8] focus:border-[#8C5E38]"
          ></textarea>
          <div class="mt-2 flex items-center justify-between">
            <span class="text-[11px] text-[#9AA29C]">{{ draft.length }} / {{ MESSAGE_MAX }}</span>
            <button
              class="flex cursor-pointer items-center gap-1.5 rounded-full bg-[#2C2620] px-4 py-1.5 text-[13px] text-[#F8F4EC] transition-colors hover:bg-[#443C32] disabled:cursor-not-allowed disabled:opacity-60"
              :disabled="posting"
              @click="submitMessage"
            >
              <Loader2 v-if="posting" class="h-3.5 w-3.5 animate-spin" />
              <Send v-else class="h-3.5 w-3.5" />
              {{ posting ? '发布中…' : '发布留言' }}
            </button>
          </div>
        </div>

        <div v-if="messagesLoading" class="flex items-center justify-center gap-2 py-16 text-[13px] text-[#7C746A]">
          <Loader2 class="h-4 w-4 animate-spin" />
          加载中…
        </div>

        <template v-else-if="messages.length">
          <ul class="mt-3 space-y-3">
            <li
              v-for="item in messages"
              :key="item.id"
              class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <RouterLink
                  v-if="item.author"
                  :to="`/users/${item.author.id}`"
                  class="text-[13px] font-medium text-[#2C2620] no-underline transition-opacity hover:opacity-70"
                >
                  {{ item.author.username }}
                </RouterLink>
                <span v-else class="text-[13px] font-medium text-[#2C2620]">已注销书友</span>
                <span
                  v-if="item.author && me && item.author.id === me.id"
                  class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]"
                >
                  我
                </span>
                <time class="ml-auto text-[11px] text-[#9AA29C]">{{ formatDateTime(item.createdAt) }}</time>
              </div>

              <p class="mt-1.5 text-[13px] leading-6 whitespace-pre-wrap text-[#3B342C]">{{ item.content }}</p>

              <div v-if="item.canDelete" class="mt-2 flex justify-end">
                <button
                  class="flex cursor-pointer items-center gap-1 border-none bg-transparent p-0 text-[12px] text-[#9AA29C] transition-colors hover:text-[#8F3626]"
                  @click="deleteTarget = item"
                >
                  <Trash2 class="h-3 w-3" />
                  删除
                </button>
              </div>
            </li>
          </ul>

          <div class="mt-4">
            <Pagination
              :page="messagePage"
              :size="MESSAGE_PAGE_SIZE"
              :total="messageTotal"
              @update:page="changeMessagePage"
            />
          </div>
        </template>

        <EmptyState
          v-else
          title="留言板还是空的"
          description="留一句关于书或地点的话，作为这位书友书页上的注脚。"
        />
      </section>

      <!-- 删除留言确认 -->
      <ConfirmDialog
        :open="deleteTarget !== null"
        title="删除这条留言？"
        message="删除后不会再出现在留言板上，操作不可恢复。"
        confirm-text="确认删除"
        cancel-text="取消"
        danger
        @update:open="(value) => { if (!value) deleteTarget = null }"
        @confirm="confirmDeleteMessage"
        @cancel="deleteTarget = null"
      />

      <!-- 删除打卡确认 -->
      <ConfirmDialog
        :open="checkinDeleteTarget !== null"
        title="删除这条打卡记录？"
        message="删除后打卡数、收到的赞都会同步减少，操作不可恢复。"
        confirm-text="确认删除"
        cancel-text="取消"
        danger
        @update:open="(value) => { if (!value) checkinDeleteTarget = null }"
        @confirm="confirmDeleteCheckin"
        @cancel="checkinDeleteTarget = null"
      />

      <!-- 撤回投稿确认 -->
      <ConfirmDialog
        :open="withdrawTarget !== null"
        title="撤回这条投稿？"
        message="撤回后该投稿进入「已撤回」，如需再提交要重新投稿。"
        confirm-text="确认撤回"
        cancel-text="取消"
        @update:open="(value) => { if (!value) withdrawTarget = null }"
        @confirm="confirmWithdrawSubmission"
        @cancel="withdrawTarget = null"
      />

      <!-- 提交路线审核确认 -->
      <ConfirmDialog
        :open="routeSubmitTarget !== null"
        title="提交审核？"
        message="提交后路线进入待审核，通过即对所有人可见。"
        confirm-text="提交审核"
        cancel-text="取消"
        @update:open="(value) => { if (!value) routeSubmitTarget = null }"
        @confirm="confirmSubmitRoute"
        @cancel="routeSubmitTarget = null"
      />

      <!-- 撤回路线审核确认 -->
      <ConfirmDialog
        :open="routeWithdrawTarget !== null"
        title="撤回审核？"
        message="撤回后路线回到草稿状态，可以继续编辑。"
        confirm-text="确认撤回"
        cancel-text="取消"
        @update:open="(value) => { if (!value) routeWithdrawTarget = null }"
        @confirm="confirmWithdrawRoute"
        @cancel="routeWithdrawTarget = null"
      />

      <!-- 底部提示 -->
      <p class="mt-6 flex items-center justify-center gap-1.5 text-[11px] text-[#9AA29C]">
        <UserRound class="h-3 w-3" />
        {{ isSelf ? '草稿、待审核与投稿状态只有你自己能看见' : '书友主页只展示公开内容，邮箱与账号状态不对外可见' }}
      </p>
    </template>
  </PageLayout>
</template>
