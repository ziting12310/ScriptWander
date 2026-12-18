<script setup lang="ts">
/**
 * P-13 书友公开主页（B 档）
 * 数据：GET /users/{id}（资料卡）+ /checkins + /routes + /favorites（均分页）
 * 口径：只展示对外内容；邮箱、角色、封禁状态不返回。本人访问时显示「我」标记与编辑入口。
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import {
  Bookmark,
  Footprints,
  Heart,
  Loader2,
  MapPin,
  Route as RouteIcon,
  UserRound,
} from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import Pagination from '@/components/common/Pagination.vue'
import LikeButton from '@/components/common/LikeButton.vue'
import FavoriteButton from '@/components/common/FavoriteButton.vue'
import { fetchUserCheckins, fetchUserFavorites, fetchUserProfile, fetchUserRoutes } from '@/api/users'
import { ApiError } from '@/api/http'
import { useAuth } from '@/composables/useAuth'
import { formatDate, formatDateTime } from '@/utils/datetime'
import type { MyCheckin, RouteBrief, UserProfile } from '@/types'

type TabKey = 'checkins' | 'routes' | 'favorites'

const CHECKIN_PAGE_SIZE = 6
const ROUTE_PAGE_SIZE = 6

const TABS: { key: TabKey; label: string; icon: typeof Footprints }[] = [
  { key: 'checkins', label: '打卡', icon: Footprints },
  { key: 'routes', label: '自建路线', icon: RouteIcon },
  { key: 'favorites', label: '收藏', icon: Bookmark },
]

const route = useRoute()
const { user: me } = useAuth()

const id = computed(() => Number(route.params.id))
const isSelf = computed(() => !!me.value && me.value.id === id.value)

const profile = ref<UserProfile | null>(null)
const loading = ref(true)
const errorMessage = ref('')
const tab = ref<TabKey>('checkins')

const checkins = ref<MyCheckin[]>([])
const checkinTotal = ref(0)
const checkinPage = ref(1)
const checkinsLoading = ref(false)

const routes = ref<RouteBrief[]>([])
const routeTotal = ref(0)
const routePage = ref(1)
const routesLoading = ref(false)

const favorites = ref<RouteBrief[]>([])
const favoriteTotal = ref(0)
const favoritePage = ref(1)
const favoritesLoading = ref(false)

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
  } catch (error) {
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

function switchTab(next: TabKey) {
  tab.value = next
  if (next === 'checkins' && !checkins.value.length) void loadCheckins()
  if (next === 'routes' && !routes.value.length) void loadRoutes()
  if (next === 'favorites' && !favorites.value.length) void loadFavorites()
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

async function bootstrap() {
  await loadProfile()
  if (!profile.value) return
  await loadCheckins()
}

watch(
  () => route.params.id,
  () => {
    checkins.value = []
    routes.value = []
    favorites.value = []
    checkinTotal.value = 0
    routeTotal.value = 0
    favoriteTotal.value = 0
    checkinPage.value = 1
    routePage.value = 1
    favoritePage.value = 1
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
            to="/profile"
            class="ml-auto shrink-0 rounded-full border border-[#D9D0BE] px-5 py-2 text-[13px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
          >
            编辑我的资料
          </RouterLink>
        </div>

        <dl class="mt-5 grid grid-cols-2 gap-3 border-t border-dashed border-[#E8E0CF] pt-4 sm:grid-cols-4">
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

      <!-- 打卡 -->
      <section v-if="tab === 'checkins'" class="mt-4">
        <div class="mb-3 flex items-center justify-between">
          <span class="text-[11px] text-[#9AA29C]">共 {{ checkinTotal }} 条公开打卡</span>
          <span v-if="isSelf" class="text-[11px] text-[#9AA29C]">删除记录请到个人中心</span>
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

              <div class="mt-2 flex items-center justify-end">
                <LikeButton
                  :checkin-id="item.id"
                  :like-count="item.likeCount ?? 0"
                  :liked="item.liked ?? false"
                  :disabled="isSelf"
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

      <!-- 自建路线 -->
      <section v-else-if="tab === 'routes'" class="mt-4">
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
      </section>

      <!-- 收藏 -->
      <section v-else class="mt-4">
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
              :page="favoritePage"
              :size="ROUTE_PAGE_SIZE"
              :total="favoriteTotal"
              @update:page="changeFavoritePage"
            />
          </div>
        </template>

        <EmptyState v-else title="还没有收藏路线" description="在路线库里遇到想走的走线，点一下收藏就会出现。" />
      </section>

      <!-- 底部提示 -->
      <p class="mt-6 flex items-center justify-center gap-1.5 text-[11px] text-[#9AA29C]">
        <UserRound class="h-3 w-3" />
        书友主页只展示公开内容，邮箱与账号状态不对外可见
      </p>
    </template>
  </PageLayout>
</template>
