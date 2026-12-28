<script setup lang="ts">
/**
 * PlaceSearch · 投稿页地点检索
 *
 * 投稿点位不再手敲经纬度：输入中文地点名称检索（支持模糊匹配）→ 结果按「省 / 市 / 街道」
 * 三级筛选（解决「人民公园」「老茶馆」这类同名地点）→ 选中后回填名称与 WGS84 坐标。
 * 坐标只在页面上展示，不接受手动输入；候选名称统一为中文，不出现拼音 / 英文。
 */
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { Check, Loader2, Search } from 'lucide-vue-next'
import { searchPlaces, type GeoPlace } from '@/api/geocode'

const props = defineProps<{ disabled?: boolean }>()

const emit = defineEmits<{ select: [place: GeoPlace] }>()

const keyword = ref('')
const places = ref<GeoPlace[]>([])
const loading = ref(false)
const searched = ref(false)
const errorText = ref('')
/** 走了模糊匹配时的提示，正常命中时为空 */
const fuzzyNotice = ref('')
const activeId = ref('')

const province = ref('')
const city = ref('')
const street = ref('')

let controller: AbortController | null = null
let debounceTimer: number | undefined
let requestSeq = 0

/** 按出现次数排序，让最常命中的省市排在前面 */
function optionsOf(values: string[]): string[] {
  const counter = new Map<string, number>()
  values.forEach((value) => {
    if (value) counter.set(value, (counter.get(value) ?? 0) + 1)
  })
  return [...counter.entries()].sort((a, b) => b[1] - a[1]).map(([value]) => value)
}

const provinceOptions = computed(() => optionsOf(places.value.map((p) => p.province)))

const cityOptions = computed(() =>
  optionsOf(
    places.value.filter((p) => !province.value || p.province === province.value).map((p) => p.city),
  ),
)

const streetOptions = computed(() =>
  optionsOf(
    places.value
      .filter((p) => (!province.value || p.province === province.value) && (!city.value || p.city === city.value))
      .map((p) => p.street),
  ),
)

const visiblePlaces = computed(() =>
  places.value.filter(
    (p) =>
      (!province.value || p.province === province.value) &&
      (!city.value || p.city === city.value) &&
      (!street.value || p.street === street.value),
  ),
)

const activePlace = computed(() => places.value.find((p) => p.id === activeId.value) ?? null)

/** 上级筛选变化后，下级已选中的值可能失效，及时清空 */
watch(provinceOptions, (options) => {
  if (province.value && !options.includes(province.value)) province.value = ''
})
watch(cityOptions, (options) => {
  if (city.value && !options.includes(city.value)) city.value = ''
})
watch(streetOptions, (options) => {
  if (street.value && !options.includes(street.value)) street.value = ''
})

function abortPending() {
  controller?.abort()
  controller = null
}

async function runSearch() {
  const text = keyword.value.trim()
  abortPending()
  if (!text) {
    places.value = []
    searched.value = false
    errorText.value = ''
    fuzzyNotice.value = ''
    return
  }

  const seq = ++requestSeq
  const next = new AbortController()
  controller = next
  loading.value = true
  errorText.value = ''
  fuzzyNotice.value = ''
  try {
    const result = await searchPlaces(text, next.signal)
    if (seq !== requestSeq) return
    places.value = result.places
    fuzzyNotice.value = result.fuzzy
      ? `没有完全匹配「${text}」的地点，已按「${result.usedKeyword}」模糊匹配`
      : ''
    searched.value = true
    // 换关键词等于换一批候选，三级筛选重新开始
    province.value = ''
    city.value = ''
    street.value = ''
    activeId.value = ''
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') return
    if (seq !== requestSeq) return
    places.value = []
    searched.value = true
    fuzzyNotice.value = ''
    errorText.value = error instanceof Error ? error.message : '地点检索失败，请稍后重试'
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      controller = null
    }
  }
}

watch(keyword, (value) => {
  window.clearTimeout(debounceTimer)
  const text = value.trim()
  if (!text) {
    abortPending()
    places.value = []
    searched.value = false
    errorText.value = ''
    fuzzyNotice.value = ''
    loading.value = false
    return
  }
  if (text.length < 2) return
  debounceTimer = window.setTimeout(() => void runSearch(), 500)
})

function select(place: GeoPlace) {
  activeId.value = place.id
  emit('select', place)
}

function clearFilters() {
  province.value = ''
  city.value = ''
  street.value = ''
}

onBeforeUnmount(() => {
  window.clearTimeout(debounceTimer)
  abortPending()
})
</script>

<template>
  <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-4 py-4">
    <div class="flex items-baseline justify-between">
      <h2 class="font-display flex items-center gap-1.5 text-[15px] text-[#2C2620]">
        <Search class="h-4 w-4 text-[#B0472F]" />
        检索地点
      </h2>
      <span class="text-[11px] text-[#9AA29C]">中文名称 · 模糊搜索</span>
    </div>

    <div class="mt-3 flex items-center gap-2">
      <div class="relative flex-1">
        <input
          v-model="keyword"
          type="text"
          :disabled="props.disabled"
          placeholder="输入中文地点名，如「人民公园」「成都人民公园」"
          class="w-full rounded-xl border border-[#D9D0BE] bg-[#FDFBF6] px-3 py-2 pr-8 text-[13px] text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E] disabled:opacity-60"
          @keyup.enter="runSearch"
        />
        <Loader2
          v-if="loading"
          class="absolute right-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 animate-spin text-[#8C5E38]"
        />
      </div>
      <button
        class="shrink-0 cursor-pointer rounded-xl bg-[#3C4F4E] px-4 py-2 text-[12px] text-[#F8F4EC] transition-colors hover:bg-[#33433F] disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="loading || props.disabled"
        @click="runSearch"
      >
        搜索
      </button>
    </div>

    <!-- 三级筛选：省 / 市 / 街道（选项只收中文名；某一级没有可选值时该下拉自动隐藏） -->
    <div v-if="places.length" class="mt-2.5 flex gap-2">
      <select
        v-if="provinceOptions.length"
        v-model="province"
        class="min-w-0 flex-1 cursor-pointer rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2 py-1.5 text-[12px] text-[#3B342C] outline-none transition-colors focus:border-[#3C4F4E]"
      >
        <option value="">全部省份</option>
        <option v-for="item in provinceOptions" :key="item" :value="item">{{ item }}</option>
      </select>
      <select
        v-if="cityOptions.length"
        v-model="city"
        class="min-w-0 flex-1 cursor-pointer rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2 py-1.5 text-[12px] text-[#3B342C] outline-none transition-colors focus:border-[#3C4F4E]"
      >
        <option value="">全部城市</option>
        <option v-for="item in cityOptions" :key="item" :value="item">{{ item }}</option>
      </select>
      <select
        v-if="streetOptions.length"
        v-model="street"
        class="min-w-0 flex-1 cursor-pointer rounded-lg border border-[#D9D0BE] bg-[#FDFBF6] px-2 py-1.5 text-[12px] text-[#3B342C] outline-none transition-colors focus:border-[#3C4F4E]"
      >
        <option value="">全部街道</option>
        <option v-for="item in streetOptions" :key="item" :value="item">{{ item }}</option>
      </select>
    </div>

    <div v-if="places.length" class="mt-1.5 flex items-center justify-between text-[11px] text-[#9AA29C]">
      <span>共 {{ places.length }} 个候选，当前 {{ visiblePlaces.length }} 个</span>
      <button
        v-if="province || city || street"
        class="cursor-pointer border-none bg-transparent text-[#8C5E38] hover:text-[#B0472F]"
        @click="clearFilters"
      >
        清除筛选
      </button>
    </div>

    <p v-if="errorText" class="mt-2 text-[12px] text-[#8F3626]">{{ errorText }}</p>

    <p v-if="fuzzyNotice" class="mt-2 rounded-lg bg-[#F5F0E2] px-2.5 py-1.5 text-[11px] leading-5 text-[#7C5A2E]">
      {{ fuzzyNotice }}
    </p>

    <!-- 候选列表 -->
    <ul v-if="visiblePlaces.length" class="mt-2 max-h-[220px] space-y-1 overflow-y-auto pr-0.5">
      <li v-for="place in visiblePlaces" :key="place.id">
        <button
          class="w-full cursor-pointer rounded-lg border px-2.5 py-1.5 text-left transition-colors"
          :class="
            place.id === activeId
              ? 'border-[#3C4F4E] bg-[#E8EEE9]'
              : 'border-[#E4DCCB] bg-[#FDFBF6] hover:border-[#3C4F4E]/60 hover:bg-[#F3EEE5]'
          "
          @click="select(place)"
        >
          <span class="flex items-center justify-between gap-2">
            <span class="truncate text-[13px] text-[#2C2620]">{{ place.name }}</span>
            <Check v-if="place.id === activeId" class="h-3.5 w-3.5 shrink-0 text-[#3C4F4E]" />
          </span>
          <!-- 地址由 geocode 保证非空：无行政区划的要素退回社区名或「北纬 x° · 东经 y°」 -->
          <span class="mt-0.5 block truncate text-[11px] text-[#9AA29C]">
            {{ place.address }}
          </span>
        </button>
      </li>
    </ul>

    <p v-else-if="searched && !loading && !errorText" class="mt-2 rounded-lg bg-[#F3EEE5] px-2.5 py-2 text-[12px] text-[#7C746A]">
      没有匹配的地点，换个更具体的名称（可在名称后加上城市），或直接点击地图落点。
    </p>

    <p v-if="activePlace" class="mt-2 truncate text-[11px] text-[#5A625F]">
      已选用：{{ activePlace.name }} · {{ activePlace.latitude.toFixed(6) }}, {{ activePlace.longitude.toFixed(6) }}
    </p>
  </div>
</template>