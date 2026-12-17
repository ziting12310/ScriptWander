<script setup lang="ts">
/**
 * FilterDrawer · 筛选面板（地图优先）
 * 默认收起为 44px 竖向工具条（带条件数徽标）；展开为 320px 抽屉浮于地图上
 * 勾选条件实时过滤地图书签，不跳转书籍列表（ui-ux-design §3）
 */
import { computed, ref } from 'vue'
import { Search, SlidersHorizontal, X } from 'lucide-vue-next'
import type { LocationPoint, MapFilters, WorkBrief } from '@/types'

const TAGS = ['名篇发生地', '文人足迹', '古籍发源地', '民间传说地']
const DYNASTIES = ['先秦两汉', '魏晋', '隋唐', '宋元', '明清', '现当代']
const GENRES = ['诗词', '散文', '小说', '戏曲', '史传']

const props = defineProps<{
  open: boolean
  filters: MapFilters
  works: WorkBrief[]
  points: LocationPoint[]
  count: number
}>()

const emit = defineEmits<{
  (e: 'update:open', v: boolean): void
  (e: 'update:filters', v: MapFilters): void
  (e: 'locate-point', p: LocationPoint): void
  (e: 'locate-work', w: WorkBrief): void
}>()

const keyword = ref('')

const activeCount = computed(
  () =>
    props.filters.tags.length +
    props.filters.dynasties.length +
    props.filters.genres.length +
    (props.filters.workId != null ? 1 : 0),
)

function patch(p: Partial<MapFilters>) {
  emit('update:filters', { ...props.filters, ...p })
}

function toggle(list: 'tags' | 'dynasties' | 'genres', v: string) {
  const cur = props.filters[list]
  const next = cur.includes(v) ? cur.filter((x) => x !== v) : [...cur, v]
  if (list === 'tags') patch({ tags: next })
  else if (list === 'dynasties') patch({ dynasties: next })
  else patch({ genres: next })
}

const workResults = computed(() =>
  keyword.value ? props.works.filter((w) => w.title.includes(keyword.value)) : props.works,
)
const pointResults = computed(() =>
  keyword.value ? props.points.filter((p) => p.name.includes(keyword.value)) : [],
)

function choosePoint(p: LocationPoint) {
  emit('locate-point', p)
  keyword.value = ''
}

function chooseWork(w: WorkBrief) {
  emit('locate-work', w)
  keyword.value = ''
}

function clearAll() {
  emit('update:filters', { tags: [], dynasties: [], genres: [], workId: undefined })
  keyword.value = ''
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
        <!-- 搜索（弱化入口：位于抽屉内） -->
        <div class="relative">
          <Search class="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[#9AA29C]" />
          <input
            v-model="keyword"
            placeholder="搜索地点 / 作品…"
            class="h-9 w-full rounded-[4px] border border-[#D9D0BE] bg-white/70 pl-8 pr-2 text-[13px] text-[#2C2620] placeholder:text-[#9AA29C] focus:border-[#3C4F4E] focus:outline-none"
          />
        </div>

        <template v-if="keyword">
          <p class="section-label">地点</p>
          <button
            v-for="p in pointResults"
            :key="'p' + p.id"
            class="mt-1 block w-full truncate rounded-[4px] px-2 py-1.5 text-left text-[13px] text-[#2C2620] hover:bg-[#EFE9DC]"
            @click="choosePoint(p)"
          >
            {{ p.name }} · {{ p.dynasty }}
          </button>
          <p v-if="!pointResults.length" class="mt-1 text-[12px] text-[#9AA29C]">无匹配地点</p>
          <p class="section-label">作品</p>
          <button
            v-for="w in workResults"
            :key="'w' + w.id"
            class="mt-1 block w-full truncate rounded-[4px] px-2 py-1.5 text-left text-[13px] text-[#2C2620] hover:bg-[#EFE9DC]"
            @click="chooseWork(w)"
          >
            《{{ w.title }}》
          </button>
          <p v-if="!workResults.length" class="mt-1 text-[12px] text-[#9AA29C]">无匹配作品</p>
        </template>

        <template v-else>
          <p class="section-label">文学标签</p>
          <div class="mt-1.5 flex flex-wrap gap-1.5">
            <button
              v-for="t in TAGS"
              :key="t"
              :class="filters.tags.includes(t) ? 'chip-btn chip-on' : 'chip-btn'"
              @click="toggle('tags', t)"
            >
              {{ t }}
            </button>
          </div>

          <p class="section-label">朝代</p>
          <div class="mt-1.5 flex flex-wrap gap-1.5">
            <button
              v-for="d in DYNASTIES"
              :key="d"
              :class="filters.dynasties.includes(d) ? 'chip-btn chip-on' : 'chip-btn'"
              @click="toggle('dynasties', d)"
            >
              {{ d }}
            </button>
          </div>

          <p class="section-label">体裁</p>
          <div class="mt-1.5 flex flex-wrap gap-1.5">
            <button
              v-for="g in GENRES"
              :key="g"
              :class="filters.genres.includes(g) ? 'chip-btn chip-on' : 'chip-btn'"
              @click="toggle('genres', g)"
            >
              {{ g }}
            </button>
          </div>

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
        </template>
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
