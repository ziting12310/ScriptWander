<script setup lang="ts">
/**
 * MapSearch · 地图搜索浮层（P-01 顶部搜索入口）
 * 关键词同时检索地点与作品：选中地点在地图上定位，选中作品按作品过滤书签
 */
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { Loader2, Search, X } from 'lucide-vue-next'
import { fetchLocations } from '@/api/locations'
import { fetchWorks } from '@/api/works'
import type { LocationBrief, WorkBrief, WorkSummary } from '@/types'

const props = defineProps<{ open: boolean }>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'pick-location', point: LocationBrief): void
  (e: 'pick-work', work: WorkBrief): void
}>()

const keyword = ref('')
const loading = ref(false)
const locations = ref<LocationBrief[]>([])
const works = ref<WorkSummary[]>([])
const inputRef = ref<HTMLInputElement | null>(null)

let debounceTimer: number | undefined
let requestSeq = 0

function reset() {
  keyword.value = ''
  locations.value = []
  works.value = []
  loading.value = false
}

async function search(text: string) {
  const seq = ++requestSeq
  loading.value = true
  try {
    const [locationPage, workPage] = await Promise.all([
      fetchLocations({ keyword: text, page: 1, size: 5 }),
      fetchWorks({ keyword: text, page: 1, size: 5 }),
    ])
    if (seq !== requestSeq) return
    locations.value = locationPage.list
    works.value = workPage.list
  } catch {
    if (seq === requestSeq) {
      locations.value = []
      works.value = []
    }
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

watch(
  () => props.open,
  async (open) => {
    if (open) {
      reset()
      window.addEventListener('keydown', onKeydown)
      await nextTick()
      inputRef.value?.focus()
    } else {
      window.removeEventListener('keydown', onKeydown)
    }
  },
)

watch(keyword, (value) => {
  window.clearTimeout(debounceTimer)
  const text = value.trim()
  if (!text) {
    locations.value = []
    works.value = []
    loading.value = false
    return
  }
  debounceTimer = window.setTimeout(() => void search(text), 280)
})

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') emit('close')
}

function pickLocation(point: LocationBrief) {
  emit('pick-location', point)
  emit('close')
}

function pickWork(work: WorkSummary) {
  emit('pick-work', { id: work.id, title: work.title, author: work.author })
  emit('close')
}

onBeforeUnmount(() => {
  window.clearTimeout(debounceTimer)
  window.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <Transition name="fade">
    <div
      v-if="open"
      class="fixed inset-0 z-[20] bg-[#2C2620]/30 backdrop-blur-[2px]"
      role="presentation"
      @click.self="emit('close')"
    >
      <div
        class="mx-auto mt-24 w-[560px] max-w-[calc(100vw-32px)] overflow-hidden rounded-[10px] border border-[#D9D0BE] bg-[#FDFBF5] shadow-[0_18px_48px_rgba(35,43,43,0.25)]"
      >
        <div class="flex items-center gap-2 border-b border-dashed border-[#D9D0BE] px-4 py-3">
          <Search class="h-4 w-4 text-[#9AA29C]" />
          <input
            ref="inputRef"
            v-model="keyword"
            placeholder="搜索地点或作品…"
            class="w-full border-none bg-transparent text-[14px] text-[#2C2620] outline-none placeholder:text-[#9AA29C]"
          />
          <Loader2 v-if="loading" class="h-4 w-4 animate-spin text-[#8C5E38]" />
          <button
            class="flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-[#9AA29C] hover:bg-[#EFE9DC] hover:text-[#2C2620]"
            aria-label="关闭搜索"
            @click="emit('close')"
          >
            <X class="h-4 w-4" />
          </button>
        </div>

        <div class="max-h-[52vh] overflow-y-auto px-2 py-2">
          <template v-if="keyword.trim()">
            <p class="px-2 py-1 text-[11px] text-[#7C746A]">地点</p>
            <button
              v-for="p in locations"
              :key="'loc' + p.id"
              class="flex w-full items-center justify-between rounded-[4px] px-2 py-2 text-left text-[13px] text-[#2C2620] hover:bg-[#EFE9DC]"
              @click="pickLocation(p)"
            >
              <span class="truncate">{{ p.name }}</span>
              <span class="ml-3 shrink-0 text-[11px] text-[#9AA29C]">打卡 {{ p.checkinCount }}</span>
            </button>
            <p v-if="!locations.length && !loading" class="px-2 pb-1 text-[12px] text-[#9AA29C]">无匹配地点</p>

            <p class="px-2 pt-2 pb-1 text-[11px] text-[#7C746A]">作品</p>
            <button
              v-for="w in works"
              :key="'work' + w.id"
              class="flex w-full items-center justify-between rounded-[4px] px-2 py-2 text-left text-[13px] text-[#2C2620] hover:bg-[#EFE9DC]"
              @click="pickWork(w)"
            >
              <span class="truncate">《{{ w.title }}》</span>
              <span class="ml-3 shrink-0 text-[11px] text-[#9AA29C]">{{ w.author }}</span>
            </button>
            <p v-if="!works.length && !loading" class="px-2 pb-1 text-[12px] text-[#9AA29C]">无匹配作品</p>
          </template>

          <p v-else class="px-2 py-6 text-center text-[12px] text-[#9AA29C]">
            输入地点或作品名，选中地点将在地图上定位，选中作品将过滤书签
          </p>
        </div>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.18s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
