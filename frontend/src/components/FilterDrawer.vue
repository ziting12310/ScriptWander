<script setup lang="ts">
/**
 * FilterDrawer · 筛选面板（地图优先，精简版）
 * 收起为 44px 竖向工具条；展开为 320px 抽屉。
 * 每个维度只展示热度最高的前几个选项，其余收进「更多 →」打开的「全部筛选」弹窗。
 */
import { computed } from 'vue'
import { SlidersHorizontal, X } from 'lucide-vue-next'
import type { CityOption, MapFilters, TagItem, WorkBrief } from '@/types'

const GROUP_LABELS: Record<string, string> = {
  theme: '主题',
  genre: '体裁',
  scene: '场景',
  dynasty: '年代',
}

/** 抽屉里每个维度最多露出的个数 */
const HOT_TAGS = 6
const HOT_CITIES = 4
const HOT_WORKS = 4

const props = defineProps<{
  open: boolean
  filters: MapFilters
  tags: TagItem[]
  works: WorkBrief[]
  /** 地区选项（城市 + 省份 + 点位数） */
  cities: CityOption[]
  count: number
}>()

const emit = defineEmits<{
  (e: 'update:open', v: boolean): void
  (e: 'update:filters', v: MapFilters): void
  (e: 'open-all', section: string): void
}>()

const activeCount = computed(
  () =>
    props.filters.tagIds.length +
    (props.filters.workId != null ? 1 : 0) +
    (props.filters.city ? 1 : 0),
)

/** 体裁 → 主题 → 场景 → 年代，与「全部筛选」窗保持一致 */
const groups = computed(() => {
  const order = ['genre', 'theme', 'scene', 'dynasty']
  return order
    .map((category) => {
      const items = props.tags
        .filter((tag) => tag.category === category)
        .slice()
        .sort((a, b) => (b.count ?? 0) - (a.count ?? 0) || a.id - b.id)
      return {
        category,
        label: GROUP_LABELS[category] ?? category,
        total: items.filter((tag) => (tag.count ?? 0) > 0).length,
        items: items.slice(0, HOT_TAGS),
      }
    })
    .filter((group) => group.total > 0)
})

const hotCities = computed(() => props.cities.slice(0, HOT_CITIES))
const hotWorks = computed(() => props.works.slice(0, HOT_WORKS))

function patch(p: Partial<MapFilters>) {
  emit('update:filters', { ...props.filters, ...p })
}

function toggleTag(id: number) {
  const current = props.filters.tagIds
  patch({ tagIds: current.includes(id) ? current.filter((x) => x !== id) : [...current, id] })
}

function toggleCity(city: string) {
  patch({ city: props.filters.city === city ? undefined : city })
}

function clearAll() {
  emit('update:filters', { tagIds: [], workId: undefined, city: undefined })
}
</script>

<template>
  <div class="pointer-events-none fixed left-0 top-0 z-[3] flex h-full items-center">
    <!-- 收起态：竖向工具条 -->
    <button
      v-if="!open"
      class="pointer-events-auto relative ml-2 flex h-11 w-11 items-center justify-center rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/90 shadow-sm backdrop-blur-[8px] transition-transform hover:scale-105"
      aria-label="展开筛选面板"
      @click="emit('update:open', true)"
    >
      <SlidersHorizontal class="h-[18px] w-[18px] text-[#3C4F4E]" />
      <span
        v-if="activeCount"
        class="absolute -right-1 -top-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-[#B0472F] px-1 text-[10px] leading-none text-[#F8F4EC]"
      >
        {{ activeCount }}
      </span>
    </button>

    <!-- 展开态：抽屉 -->
    <aside
      v-else
      class="pointer-events-auto ml-2 flex max-h-[86vh] w-[320px] max-w-[calc(100vw-24px)] flex-col rounded-[10px] border border-[#D9D0BE] bg-[#F8F4EC]/95 shadow-lg backdrop-blur-[10px]"
    >
      <header class="flex items-center justify-between border-b border-dashed border-[#D9D0BE] px-4 py-3">
        <h2 class="font-display text-[15px] font-semibold text-[#2C2620]">筛选书签</h2>
        <button
          aria-label="收起筛选面板"
          class="flex h-6 w-6 items-center justify-center rounded-full text-[#9AA29C] hover:bg-[#EFE9DC] hover:text-[#2C2620]"
          @click="emit('update:open', false)"
        >
          <X class="h-4 w-4" />
        </button>
      </header>

      <div class="flex-1 overflow-y-auto px-4 pb-3 pt-3">
        <!-- 地区：只露热门几个 -->
        <template v-if="cities.length">
          <div class="flex items-baseline justify-between">
            <p class="section-label !mt-0">地区</p>
            <button class="more-btn" @click="emit('open-all', 'city')">
              全部 {{ cities.length }} 城 →
            </button>
          </div>
          <div class="mt-1.5 flex flex-wrap gap-1.5">
            <button :class="filters.city ? 'chip-btn' : 'chip-btn chip-on'" @click="patch({ city: undefined })">
              不限
            </button>
            <button
              v-for="item in hotCities"
              :key="item.city"
              :class="filters.city === item.city ? 'chip-btn chip-on' : 'chip-btn'"
              @click="toggleCity(item.city)"
            >
              {{ item.city }}
            </button>
          </div>
        </template>

        <template v-for="group in groups" :key="group.category">
          <div class="flex items-baseline justify-between">
            <p class="section-label">{{ group.label }}</p>
            <button v-if="group.total > group.items.length" class="more-btn" @click="emit('open-all', group.category)">
              更多 {{ group.total - group.items.length }} →
            </button>
          </div>
          <div class="mt-1.5 flex flex-wrap gap-1.5">
            <button
              v-for="tag in group.items"
              :key="tag.id"
              :class="filters.tagIds.includes(tag.id) ? 'chip-btn chip-on' : 'chip-btn'"
              @click="toggleTag(tag.id)"
            >
              {{ tag.name }}
            </button>
          </div>
        </template>

        <div class="flex items-baseline justify-between">
          <p class="section-label">作品</p>
          <button v-if="works.length > hotWorks.length" class="more-btn" @click="emit('open-all', 'work')">
            全部 {{ works.length }} 部 →
          </button>
        </div>
        <div class="mt-1.5 max-h-[132px] overflow-y-auto pr-1">
          <button
            :class="filters.workId == null ? 'work-item work-on' : 'work-item'"
            @click="patch({ workId: undefined })"
          >
            不限
          </button>
          <button
            v-for="w in hotWorks"
            :key="w.id"
            :class="filters.workId === w.id ? 'work-item work-on' : 'work-item'"
            @click="patch({ workId: w.id })"
          >
            《{{ w.title }}》
          </button>
        </div>

        <p v-if="!groups.length && !works.length && !cities.length" class="mt-4 text-[12px] text-[#9AA29C]">
          暂无可筛选条件，缩小地图查看全部书签。
        </p>
      </div>

      <footer class="flex items-center justify-between border-t border-dashed border-[#D9D0BE] px-4 py-2.5 text-[12px] text-[#7C746A]">
        <span>当前视野 <b class="text-[#B0472F]">{{ count }}</b> 枚书签</span>
        <button class="text-[#3C4F4E] underline-offset-2 hover:underline" @click="clearAll">清除全部</button>
      </footer>
    </aside>
  </div>
</template>

<style scoped>
.section-label {
  @apply mt-3 text-[11px] text-[#7C746A];
}
.more-btn {
  @apply mt-3 cursor-pointer border-none bg-transparent p-0 text-[11px] text-[#8C5E38] hover:text-[#B0472F];
}
.chip-btn {
  @apply rounded-[2px] border border-[#D9D0BE] bg-white/60 px-2 py-1 text-[12px] text-[#5A625F] transition-colors hover:border-[#3C4F4E] hover:text-[#2C2620];
}
.chip-on {
  @apply border-[#3C4F4E] bg-[#3C4F4E] text-[#F8F4EC];
}
.work-item {
  @apply mt-1 block w-full truncate rounded-[4px] px-2 py-1.5 text-left text-[13px] text-[#2C2620] hover:bg-[#EFE9DC];
}
.work-on {
  @apply bg-[#E8EEE9] font-medium text-[#2C2620];
}
</style>
