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
  Footprints,
  Loader2,
  MapPin,
  PenLine,
  Route as RouteIcon,
  Trash2,
  UserRound,
} from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import Pagination from '@/components/common/Pagination.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { deleteMyCheckin, fetchMyCheckins, fetchProfile, fetchUserStats } from '@/api/profile'
import { fetchMySubmissions, withdrawSubmission } from '@/api/submissions'
import { showToast } from '@/composables/useToast'
import { formatDate, formatDateTime } from '@/utils/datetime'
import type { ProfileInfo } from '@/api/profile'
import type { MyCheckin, SubmissionBrief, SubmissionStatus, UserStats } from '@/types'

type TabKey = 'submissions' | 'checkins' | 'routes'

const SUB_PAGE_SIZE = 8
const CHECKIN_PAGE_SIZE = 8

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

const TABS: { key: TabKey; label: string; icon: typeof PenLine }[] = [
  { key: 'submissions', label: '我的投稿', icon: PenLine },
  { key: 'checkins', label: '我的打卡', icon: Footprints },
  { key: 'routes', label: '我的路线', icon: RouteIcon },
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

const withdrawTarget = ref<SubmissionBrief | null>(null)
const deleteTarget = ref<MyCheckin | null>(null)
const acting = ref(false)

const initial = computed(() => (profile.value?.username ?? '书').slice(0, 1))
const isAdmin = computed(() => profile.value?.role === 'ADMIN')

function normalizeTab(value: unknown): TabKey {
  return value === 'checkins' || value === 'routes' ? value : 'submissions'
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
  else if (tab.value === 'submissions') await loadSubmissions()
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

      <!-- Tab 切换 -->
      <div class="mt-5 flex gap-1 border-b border-[#E4DCCB]">
        <button
          v-for="item in TABS"
          :key="item.key"
          class="relative flex cursor-pointer items-center gap-1.5 border-none bg-transparent px-4 py-2.5 text-[13px] transition-colors"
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

      <!-- 我的打卡 -->
      <section v-else-if="tab === 'checkins'" class="mt-4">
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

              <div class="mt-2 flex justify-end">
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
      <section v-else class="mt-4">
        <EmptyState
          title="我的路线即将开放"
          description="路线功能正在整理中，开放后可在这里查看已完成的站点进度与自建路线审核状态。"
        >
          <RouterLink
            to="/"
            class="mt-1 flex items-center gap-1 rounded-full border border-[#D9D0BE] px-5 py-2 text-sm text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
          >
            <UserRound class="h-3.5 w-3.5" />
            先去地图走走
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
  </PageLayout>
</template>
