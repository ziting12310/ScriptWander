<script setup lang="ts">
/**
 * P-05 作品库（次级页面）：搜索 / 排序 / 分页
 * 首页不出现作品列表，地图仍是唯一主入口
 */
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Loader2, Search } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import Pagination from '@/components/common/Pagination.vue'
import WorkCover from '@/components/work/WorkCover.vue'
import { fetchWorks } from '@/api/works'
import type { WorkSummary } from '@/types'

const PAGE_SIZE = 12

const router = useRouter()

const keyword = ref('')
const sort = ref<'latest' | 'hot'>('hot')
/** 体裁筛选：'' 全部 / 小说 / 散文 / 诗歌 */
const genre = ref('')
const page = ref(1)
const total = ref(0)
const works = ref<WorkSummary[]>([])
const loading = ref(false)

let debounceTimer: number | undefined

async function load() {
  loading.value = true
  try {
    const result = await fetchWorks({
      keyword: keyword.value.trim() || undefined,
      genre: genre.value || undefined,
      sort: sort.value,
      page: page.value,
      size: PAGE_SIZE,
    })
    works.value = result.list
    total.value = result.total
  } catch {
    works.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

watch(keyword, () => {
  window.clearTimeout(debounceTimer)
  debounceTimer = window.setTimeout(() => {
    page.value = 1
    void load()
  }, 300)
})

watch(sort, () => {
  page.value = 1
  void load()
})

watch(genre, () => {
  page.value = 1
  void load()
})

watch(page, () => void load())

function openWork(id: number) {
  void router.push(`/works/${id}`)
}

onMounted(load)
onBeforeUnmount(() => window.clearTimeout(debounceTimer))
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <header class="mb-5">
      <h1 class="font-display text-[28px] text-[#2C2620]">作品库</h1>
      <p class="mt-1 text-sm text-[#7C746A]">按作品浏览书中的实景点位，或回到地图漫游。</p>
    </header>

    <div class="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div class="relative w-full sm:max-w-[320px]">
        <Search class="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#9AA29C]" />
        <input
          v-model="keyword"
          placeholder="搜索书名或作者…"
          class="h-10 w-full rounded-full border border-[#D9D0BE] bg-[#FBF8F1] pl-9 pr-3 text-sm text-[#2C2620] outline-none placeholder:text-[#9AA29C] focus:border-[#8C5E38]"
        />
      </div>

      <div class="flex items-center gap-2">
        <button
          v-for="item in [{ key: 'hot', label: '热门' }, { key: 'latest', label: '最新' }] as const"
          :key="item.key"
          class="cursor-pointer rounded-full border px-4 py-1.5 text-[13px] transition-colors"
          :class="
            sort === item.key
              ? 'border-[#2C2620] bg-[#2C2620] text-[#F8F4EC]'
              : 'border-[#D9D0BE] bg-transparent text-[#5A625F] hover:border-[#8C5E38]'
          "
          @click="sort = item.key"
        >
          {{ item.label }}
        </button>
      </div>
    </div>

    <div class="mb-5 flex flex-wrap items-center gap-2">
      <span class="mr-1 text-[12px] text-[#9AA29C]">体裁</span>
      <button
        v-for="item in [
          { value: '', label: '全部' },
          { value: '小说', label: '小说' },
          { value: '散文', label: '散文' },
          { value: '诗歌', label: '诗歌' },
        ] as const"
        :key="item.value"
        class="cursor-pointer rounded-full border px-3.5 py-1 text-[13px] transition-colors"
        :class="
          genre === item.value
            ? 'border-[#8C5E38] bg-[#8C5E38]/10 text-[#8C5E38]'
            : 'border-[#D9D0BE] bg-transparent text-[#5A625F] hover:border-[#8C5E38]'
        "
        @click="genre = item.value"
      >
        {{ item.label }}
      </button>
    </div>

    <div v-if="loading" class="flex items-center justify-center gap-2 py-20 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在整理书架…
    </div>

    <template v-else>
      <div v-if="works.length" class="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
        <button
          v-for="work in works"
          :key="work.id"
          class="group cursor-pointer overflow-hidden rounded-xl border border-[#E4DCCB] bg-[#FBF8F1] text-left transition-transform hover:-translate-y-0.5 hover:shadow-md"
          @click="openWork(work.id)"
        >
          <div class="aspect-[3/4] w-full">
            <WorkCover :title="work.title" :cover-url="work.coverUrl" />
          </div>
          <div class="px-3 py-2.5">
            <p class="font-display truncate text-[15px] text-[#2C2620]">《{{ work.title }}》</p>
            <p class="mt-0.5 truncate text-[12px] text-[#7C746A]">{{ work.author }}</p>
            <p class="mt-1 text-[11px] text-[#9AA29C]">{{ work.locationCount }} 个点位 · {{ work.genre }}</p>
          </div>
        </button>
      </div>

      <EmptyState
        v-else
        title="没有找到相关作品"
        description="换个关键词试试，或回到地图按标签筛选点位。"
      />

      <div class="mt-6">
        <Pagination v-model:page="page" :size="PAGE_SIZE" :total="total" />
      </div>
    </template>
  </PageLayout>
</template>
