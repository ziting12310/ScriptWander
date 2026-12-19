<script setup lang="ts">
/**
 * FilterAllDialog · 全部筛选（小窗）
 * 抽屉里每个维度只露热门几个，剩余选项在这里按维度完整铺开：
 * 体裁（小说 / 散文 / 随笔 / 诗歌）、主题（科幻 / 人文 / 乡土 / 都市 …）、
 * 场景、年代、地区（城市按拼音首字母 A–Z 分组）、作品（可搜索）。
 */
import { computed, nextTick, ref, watch } from 'vue'
import { Search, X } from 'lucide-vue-next'
import type { CityOption, MapFilters, TagItem, WorkBrief } from '@/types'
import { groupByInitial } from '@/utils/pinyin'

const SECTION_LABELS: Record<string, string> = {
  genre: '体裁',
  theme: '主题',
  scene: '场景',
  dynasty: '年代',
  city: '地区',
  work: '作品',
}

/** 展示顺序：先看题材属性，再看地点，最后按作品 */
const SECTION_ORDER = ['genre', 'theme', 'scene', 'dynasty', 'city', 'work']

const props = defineProps<{
  open: boolean
  /** 从哪个维度点「更多」进来的，打开后自动滚到该分组 */
  section: string
  filters: MapFilters
  tags: TagItem[]
  cities: CityOption[]
  works: WorkBrief[]
}>()

const emit = defineEmits<{
  (e: 'update:open', v: boolean): void
  (e: 'update:filters', v: MapFilters): void
}>()

const keyword = ref('')
const bodyRef = ref<HTMLElement | null>(null)

const tagGroups = computed(() =>
  SECTION_ORDER.filter((key) => key !== 'city' && key !== 'work')
    .map((category) => {
      const items = props.tags
        .filter((tag) => tag.category === category)
        .slice()
        .sort((a, b) => (b.count ?? 0) - (a.count ?? 0) || a.id - b.id)
      return { category, label: SECTION_LABELS[category] ?? category, items }
    })
    .filter((group) => group.items.length > 0),
)

const cityGroups = computed(() => groupByInitial(props.cities))

const workList = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return props.works
  return props.works.filter((w) => w.title.includes(kw) || (w.author ?? '').includes(kw))
})

const activeCount = computed(
  () => props.filters.tagIds.length + (props.filters.workId != null ? 1 : 0) + (props.filters.city ? 1 : 0),
)

function patch(p: Partial<MapFilters>) {
  emit('update:filters', { ...props.filters, ...p })
}

function toggleTag(id: number) {
  const current = props.filters.tagIds
  patch({ tagIds: current.includes(id) ? current.filter((x) => x !== id) : [...current, id] })
}

function pickCity(city: string) {
  patch({ city: props.filters.city === city ? undefined : city })
}

function pickWork(id: number | undefined) {
  patch({ workId: id })
}

function clearAll() {
  emit('update:filters', { tagIds: [], workId: undefined, city: undefined })
}

watch(
  () => props.open,
  async (open) => {
    if (!open) return
    keyword.value = ''
    await nextTick()
    const target = bodyRef.value?.querySelector<HTMLElement>(`[data-section="${props.section}"]`)
    target?.scrollIntoView({ block: 'start' })
  },
)
</script>

<template>
  <Teleport to="body">
    <div
      v-if="open"
      class="fixed inset-0 z-[60] flex items-center justify-center bg-[#2C2620]/45 p-4 backdrop-blur-[2px]"
      @click.self="emit('update:open', false)"
    >
      <div
        class="flex max-h-[80vh] w-full max-w-[720px] flex-col overflow-hidden rounded-[10px] border border-[#D9D0BE] bg-[#F8F4EC] shadow-xl"
        role="dialog"
        aria-label="全部筛选"
      >
        <header class="flex items-center justify-between border-b border-dashed border-[#D9D0BE] px-5 py-3.5">
          <div class="flex items-baseline gap-2">
            <h2 class="font-display text-[16px] font-semibold text-[#2C2620]">全部筛选</h2>
            <span v-if="activeCount" class="text-[12px] text-[#8C5E38]">已选 {{ activeCount }} 项</span>
          </div>
          <div class="flex items-center gap-3">
            <button class="text-[12px] text-[#5A625F] hover:text-[#B0472F]" @click="clearAll">清除全部</button>
            <button
              aria-label="关闭"
              class="flex h-6 w-6 items-center justify-center rounded-full text-[#9AA29C] hover:bg-[#EFE9DC] hover:text-[#2C2620]"
              @click="emit('update:open', false)"
            >
              <X class="h-4 w-4" />
            </button>
          </div>
        </header>

        <div ref="bodyRef" class="flex-1 overflow-y-auto px-5 py-4">
          <!-- 体裁 / 主题 / 场景 / 年代 -->
          <section
            v-for="group in tagGroups"
            :key="group.category"
            :data-section="group.category"
            class="mb-5 scroll-mt-2"
          >
            <p class="mb-2 text-[12px] font-medium text-[#7C746A]">
              {{ group.label }}
              <span class="ml-1 font-normal text-[#B6AE9F]">{{ group.items.length }} 项</span>
            </p>
            <div class="flex flex-wrap gap-1.5">
              <button
                v-for="tag in group.items"
                :key="tag.id"
                class="chip"
                :class="[
                  filters.tagIds.includes(tag.id) ? 'chip-on' : '',
                  (tag.count ?? 0) === 0 ? 'chip-empty' : '',
                ]"
                :disabled="(tag.count ?? 0) === 0"
                :title="(tag.count ?? 0) === 0 ? '暂无点位' : `${tag.count} 个点位`"
                @click="toggleTag(tag.id)"
              >
                {{ tag.name }}
                <span class="ml-1 text-[10px] opacity-60">{{ tag.count ?? 0 }}</span>
              </button>
            </div>
          </section>

          <!-- 地区：按拼音首字母 A–Z -->
          <section data-section="city" class="mb-5 scroll-mt-2">
            <div class="mb-2 flex items-baseline justify-between">
              <p class="text-[12px] font-medium text-[#7C746A]">
                地区
                <span class="ml-1 font-normal text-[#B6AE9F]">{{ cities.length }} 城 · 按首字母</span>
              </p>
              <button
                v-if="filters.city"
                class="text-[11px] text-[#8C5E38] hover:text-[#B0472F]"
                @click="patch({ city: undefined })"
              >
                取消选择「{{ filters.city }}」
              </button>
            </div>
            <div v-for="group in cityGroups" :key="group.letter" class="mb-2 flex gap-2">
              <span class="mt-1 w-4 shrink-0 text-[12px] font-semibold text-[#B0472F]">{{ group.letter }}</span>
              <div class="flex flex-wrap gap-1.5">
                <button
                  v-for="item in group.items"
                  :key="item.city"
                  class="chip"
                  :class="filters.city === item.city ? 'chip-on' : ''"
                  :title="`${item.province} · ${item.count} 个点位`"
                  @click="pickCity(item.city)"
                >
                  {{ item.city }}
                  <span class="ml-1 text-[10px] opacity-60">{{ item.count }}</span>
                </button>
              </div>
            </div>
          </section>

          <!-- 作品 -->
          <section data-section="work" class="scroll-mt-2">
            <p class="mb-2 text-[12px] font-medium text-[#7C746A]">
              作品
              <span class="ml-1 font-normal text-[#B6AE9F]">{{ works.length }} 部</span>
            </p>
            <label class="mb-2 flex items-center gap-1.5 rounded-[4px] border border-[#D9D0BE] bg-white/70 px-2 py-1.5">
              <Search class="h-3.5 w-3.5 text-[#9AA29C]" />
              <input
                v-model="keyword"
                class="w-full bg-transparent text-[12px] text-[#2C2620] outline-none placeholder:text-[#B6AE9F]"
                placeholder="搜索书名或作者"
              />
            </label>
            <div class="grid max-h-[220px] grid-cols-2 gap-x-3 overflow-y-auto pr-1 sm:grid-cols-3">
              <button class="work-chip" :class="filters.workId == null ? 'work-on' : ''" @click="pickWork(undefined)">
                不限
              </button>
              <button
                v-for="w in workList"
                :key="w.id"
                class="work-chip"
                :class="filters.workId === w.id ? 'work-on' : ''"
                :title="w.author"
                @click="pickWork(w.id)"
              >
                《{{ w.title }}》
              </button>
            </div>
            <p v-if="!workList.length" class="mt-2 text-[12px] text-[#9AA29C]">没有匹配的作品。</p>
          </section>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.chip {
  @apply cursor-pointer rounded-[2px] border border-[#D9D0BE] bg-white/60 px-2 py-1 text-[12px] text-[#5A625F] transition-colors hover:border-[#3C4F4E] hover:text-[#2C2620];
}
.chip-on {
  @apply border-[#3C4F4E] bg-[#3C4F4E] text-[#F8F4EC];
}
.chip-empty {
  @apply cursor-not-allowed border-dashed text-[#B6AE9F] hover:border-[#D9D0BE] hover:text-[#B6AE9F];
}
.work-chip {
  @apply mt-1 block truncate rounded-[4px] px-2 py-1.5 text-left text-[12px] text-[#2C2620] hover:bg-[#EFE9DC];
}
.work-on {
  @apply bg-[#E8EEE9] font-medium;
}
</style>
