<script setup lang="ts">
/**
 * P-04 作品详情页：作品信息 + 关联上线点位 + 定位到地图
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChevronLeft, Loader2, MapPin, PenLine } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import WorkCover from '@/components/work/WorkCover.vue'
import { fetchWorkDetail } from '@/api/works'
import { fetchRoutes } from '@/api/routes'
import { ApiError } from '@/api/http'
import { useAuth } from '@/composables/useAuth'
import type { RouteBrief, WorkDetail } from '@/types'

const route = useRoute()
const router = useRouter()
const { isLoggedIn } = useAuth()

const work = ref<WorkDetail | null>(null)
const loading = ref(true)
const errorMessage = ref('')
const summaryExpanded = ref(false)
const routes = ref<RouteBrief[]>([])

const id = computed(() => Number(route.params.id))
const locations = computed(() => work.value?.locations ?? [])
const summaryLong = computed(() => (work.value?.summary?.length ?? 0) > 90)

async function load() {
  if (!Number.isFinite(id.value)) return
  loading.value = true
  errorMessage.value = ''
  summaryExpanded.value = false
  routes.value = []
  try {
    work.value = await fetchWorkDetail(id.value)
    void loadRoutes()
  } catch (error) {
    work.value = null
    errorMessage.value = error instanceof ApiError ? error.message : '作品加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

/** 该作品的已发布路线（入口区块，失败时静默隐藏） */
async function loadRoutes() {
  try {
    const result = await fetchRoutes({ workId: id.value, page: 1, size: 3 })
    routes.value = result.list
  } catch {
    routes.value = []
  }
}

function showOnMap() {
  void router.push({ path: '/', query: { workId: String(id.value) } })
}

function openLocation(locationId: number) {
  void router.push(`/locations/${locationId}`)
}

function goSubmit() {
  const target = `/submit?workId=${id.value}`
  if (!isLoggedIn.value) {
    void router.push({ path: '/login', query: { redirect: target } })
    return
  }
  void router.push(target)
}

onMounted(load)
watch(id, load)
</script>

<template>
  <PageLayout back-to="/works" show-tabbar>
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在翻开这本书…
    </div>

    <EmptyState v-else-if="!work" title="作品不存在或已下架" :description="errorMessage">
      <RouterLink
        to="/works"
        class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        返回作品库
      </RouterLink>
    </EmptyState>

    <template v-else>
      <!-- 作品头图 -->
      <section class="flex flex-col gap-5 rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] p-5 sm:flex-row sm:p-6">
        <div class="mx-auto w-[132px] shrink-0 sm:mx-0">
          <div class="aspect-[3/4] w-full overflow-hidden rounded-lg shadow-sm">
            <WorkCover :title="work.title" :cover-url="work.coverUrl" />
          </div>
        </div>

        <div class="min-w-0 flex-1">
          <h1 class="font-display text-[28px] leading-tight text-[#2C2620]">《{{ work.title }}》</h1>
          <p class="mt-1 text-sm text-[#7C746A]">{{ work.author }}</p>
          <span
            v-if="work.genre"
            class="mt-2 inline-block rounded-full border border-[#D9D0BE] bg-[#F8F4EC] px-2.5 py-0.5 text-[12px] text-[#8C5E38]"
          >
            {{ work.genre }}
          </span>

          <p v-if="work.summary" class="mt-3 text-[14px] leading-[26px] text-[#3B342C]" :class="summaryExpanded ? '' : 'line-clamp-2'">
            {{ work.summary }}
          </p>
          <button
            v-if="summaryLong"
            class="mt-1 text-[12px] text-[#3C4F4E] transition-opacity hover:opacity-70"
            @click="summaryExpanded = !summaryExpanded"
          >
            {{ summaryExpanded ? '收起简介' : '展开简介' }}
          </button>

          <div class="mt-5 flex flex-wrap items-center gap-3">
            <button
              class="flex cursor-pointer items-center gap-1.5 rounded-full bg-[#2C2620] px-5 py-2.5 text-[13px] text-[#F8F4EC] transition-colors hover:bg-[#443C32]"
              @click="showOnMap"
            >
              <MapPin class="h-3.5 w-3.5" />
              在地图上查看全部点位
            </button>
            <span class="text-[12px] text-[#9AA29C]">共 {{ locations.length }} 个上线点位</span>
          </div>
        </div>
      </section>

      <!-- 关联点位 -->
      <section class="mt-6">
        <h2 class="font-display mb-3 text-[18px] text-[#2C2620]">关联点位</h2>

        <div v-if="locations.length" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <button
            v-for="location in locations"
            :key="location.id"
            class="cursor-pointer rounded-xl border border-[#E4DCCB] bg-[#FBF8F1] px-4 py-3 text-left transition-transform hover:-translate-y-0.5 hover:shadow-md"
            @click="openLocation(location.id)"
          >
            <div class="flex items-center justify-between gap-2">
              <span class="font-display truncate text-[16px] text-[#2C2620]">{{ location.name }}</span>
              <ChevronLeft class="h-4 w-4 shrink-0 rotate-180 text-[#9AA29C]" />
            </div>
            <p class="mt-1 line-clamp-1 text-[12px] text-[#7C746A]">
              {{ (location.works ?? []).map((item) => `《${item.title}》`).join(' · ') || '关联点位' }}
            </p>
            <p class="mt-1.5 text-[11px] text-[#9AA29C]">
              已打卡 <b class="text-[#B0472F]">{{ location.checkinCount }}</b> 人
            </p>
          </button>
        </div>

        <EmptyState
          v-else
          title="该作品暂未收录点位，欢迎投稿"
          description="把你发现的书中场景提交上来，审核通过后会出现在地图上。"
        >
          <button
            class="mt-1 flex cursor-pointer items-center gap-1.5 rounded-full bg-[#B0472F] px-5 py-2 text-sm text-[#F8F4EC] transition-colors hover:bg-[#9A3C27]"
            @click="goSubmit"
          >
            <PenLine class="h-3.5 w-3.5" />
            去投稿
          </button>
        </EmptyState>
      </section>

      <!-- 该作品路线（P-10 入口） -->
      <section v-if="routes.length" class="mt-6">
        <div class="mb-3 flex items-baseline justify-between">
          <h2 class="font-display text-[18px] text-[#2C2620]">该作品路线</h2>
          <RouterLink
            :to="{ path: '/routes', query: { workId: String(id) } }"
            class="text-[12px] text-[#3C4F4E] no-underline transition-opacity hover:opacity-70"
          >
            全部路线 →
          </RouterLink>
        </div>
        <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <RouterLink
            v-for="item in routes"
            :key="item.id"
            :to="`/routes/${item.id}`"
            class="flex items-center gap-2 rounded-xl border border-[#E4DCCB] bg-[#FBF8F1] px-4 py-3 no-underline transition-colors hover:border-[#3C4F4E]"
          >
            <MapPin class="h-4 w-4 shrink-0 text-[#B0472F]" />
            <div class="min-w-0 flex-1">
              <p class="font-display truncate text-[14px] text-[#2C2620]">{{ item.name }}</p>
              <p class="text-[11px] text-[#9AA29C]">{{ item.stopCount }} 个站点</p>
            </div>
            <ChevronLeft class="h-4 w-4 shrink-0 rotate-180 text-[#9AA29C]" />
          </RouterLink>
        </div>
      </section>
    </template>
  </PageLayout>
</template>
