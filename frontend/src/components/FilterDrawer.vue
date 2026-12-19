<script setup lang="ts">
/**
 * FilterDrawer · 筛选面板（地图优先）
 * 默认收起为 44px 竖向工具条（带条件数徽标）；展开为 320px 抽屉浮于地图上
 * 标签按后端 category 分组（题材 / 朝代 / 体裁），勾选后原地过滤书签
 */
import { computed } from 'vue'
import { SlidersHorizontal, X } from 'lucide-vue-next'
import type { CityOption, MapFilters, TagItem, WorkBrief } from '@/types'

const GROUP_LABELS: Record<string, string> = {
  theme: '题材',
  scene: '场景',
  genre: '体裁',
  dynasty: '年代',
}

const props = defineProps<{
  open: boolean
  filters: MapFilters
  tags: TagItem[]
  works: WorkBrief[]
  /** 城市维度选项（城市 + 省份 + 点位数，后端按点位数倒序返回） */
  cities: CityOption[]
  count: number
}>()

const emit = defineEmits<{
  (e: 'update:open', v: boolean): void
  (e: 'update:filters', v: MapFilters): void
}>()

const activeCount = computed(
  () =>
    props.filters.tagIds.length +
    (props.filters.workId != null ? 1 : 0) +
    (props.filters.city ? 1 : 0),
)

const groups = computed(() => {
  const order = ['theme', 'scene', 'genre', 'dynasty']
  const list = order
    .map((category) => ({
      category,
      label: GROUP_LABELS[category] ?? category,
      items: props.tags.filter((tag) => tag.category === category),
    }))
    .filter((group) => group.items.length > 0)
  const others = props.tags.filter((tag) => !order.includes(tag.category))
  if (others.length) list.push({ category: 'other', label: '其他', items: others })
  return list
})

/** 城市按省份分组：保持后端「点位数倒序」的组内与组间顺序 */
const cityGroups = computed(() => {
  const map = new Map<string, CityOption[]>()
  for (const item of props.cities) {
    const list = map.get(item.province)
    if (list) {
      list.push(item)
    } else {
      map.set(item.province, [item])
    }
  }
  return Array.from(map, ([province, items]) => ({ province, items }))
})

function patch(p: Partial<MapFilters>) {
  emit('update:filters', { ...props.filters, ...p })
}

function toggleTag(id: number) {
  const current = props.filters.tagIds
  const next = current.includes(id) ? current.filter((x) => x !== id) : [...current, id]
  patch({ tagIds: next })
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
        <template v-if="cityGroups.length">
          <div class="flex items-baseline justify-between">
            <p class="section-label">地区</p>
            <span class="text-[10px] text-[#9AA29C]">按省份分组 · 计点位</span>
          </div>
          <div class="mt-1.5 flex flex-wrap gap-1.5">
            <button
              :class="filters.city ? 'chip-btn' : 'chip-btn chip-on'"
              @click="patch({ city: undefined })"
            >
              不限
            </button>
          </div>
          <div v-for="group in cityGroups" :key="group.province" class="mt-2">
            <p class="mb-1 text-[11px] text-[#9AA29C]">{{ group.province }}</p>
            <div class="flex flex-wrap gap-1.5">
              <button
                v-for="item in group.items"
                :key="item.city"
                :class="filters.city === item.city ? 'chip-btn chip-on' : 'chip-btn'"
                @click="toggleCity(item.city)"
              >
                {{ item.city }}<span class="ml-1 text-[10px] opacity-60">{{ item.count }}</span>
              </button>
            </div>
          </div>
        </template>

        <template v-for="group in groups" :key="group.category">
          <p class="section-label">{{ group.label }}</p>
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

        <p class="section-label">作品</p>
        <div class="mt-1.5 max-h-40 overflow-y-auto pr-1">
          <button
            :class="filters.workId == null ? 'work-item work-on' : 'work-item'"
            @click="patch({ workId: undefined })"
          >
            不限
          </button>
          <button
            v-for="w in works"
            :key="w.id"
            :class="filters.workId === w.id ? 'work-item work-on' : 'work-item'"
            @click="patch({ workId: w.id })"
          >
            《{{ w.title }}》
          </button>
        </div>

        <p v-if="!groups.length && !works.length" class="mt-4 text-[12px] text-[#9AA29C]">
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
