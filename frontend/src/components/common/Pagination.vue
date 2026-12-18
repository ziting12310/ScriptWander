<script setup lang="ts">
/**
 * 分页器：与后端 PageResult 的 page / size / total 对齐
 */
import { computed } from 'vue'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'

const props = withDefaults(
  defineProps<{
    page: number
    size?: number
    total: number
  }>(),
  { size: 10 },
)

const emit = defineEmits<{ 'update:page': [value: number] }>()

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
const canPrev = computed(() => props.page > 1)
const canNext = computed(() => props.page < totalPages.value)

function go(page: number) {
  if (page < 1 || page > totalPages.value || page === props.page) return
  emit('update:page', page)
}
</script>

<template>
  <div v-if="total > 0" class="flex items-center justify-between gap-4 text-sm text-[#7C746A]">
    <span>共 {{ total }} 条</span>
    <div class="flex items-center gap-2">
      <button
        class="flex h-8 w-8 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#FBF8F1] text-[#3B342C] transition-colors enabled:hover:border-[#B0472F] enabled:hover:text-[#B0472F] disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="!canPrev"
        aria-label="上一页"
        @click="go(page - 1)"
      >
        <ChevronLeft class="h-4 w-4" />
      </button>
      <span class="min-w-[64px] text-center">第 {{ page }} / {{ totalPages }} 页</span>
      <button
        class="flex h-8 w-8 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#FBF8F1] text-[#3B342C] transition-colors enabled:hover:border-[#B0472F] enabled:hover:text-[#B0472F] disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="!canNext"
        aria-label="下一页"
        @click="go(page + 1)"
      >
        <ChevronRight class="h-4 w-4" />
      </button>
    </div>
  </div>
</template>
