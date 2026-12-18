<script setup lang="ts">
/**
 * 后台分页器：中性风格，与前台宣纸分页区分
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

function go(page: number) {
  if (page < 1 || page > totalPages.value || page === props.page) return
  emit('update:page', page)
}
</script>

<template>
  <div v-if="total > 0" class="flex items-center justify-between gap-4 text-sm text-[#6B7280]">
    <span>共 {{ total }} 条</span>
    <div class="flex items-center gap-2">
      <button
        class="flex h-8 w-8 cursor-pointer items-center justify-center rounded-lg border border-[#E3E5E8] bg-white text-[#374151] transition-colors enabled:hover:bg-[#F7F8F9] disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="page <= 1"
        aria-label="上一页"
        @click="go(page - 1)"
      >
        <ChevronLeft class="h-4 w-4" />
      </button>
      <span class="min-w-[64px] text-center">第 {{ page }} / {{ totalPages }} 页</span>
      <button
        class="flex h-8 w-8 cursor-pointer items-center justify-center rounded-lg border border-[#E3E5E8] bg-white text-[#374151] transition-colors enabled:hover:bg-[#F7F8F9] disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="page >= totalPages"
        aria-label="下一页"
        @click="go(page + 1)"
      >
        <ChevronRight class="h-4 w-4" />
      </button>
    </div>
  </div>
</template>
