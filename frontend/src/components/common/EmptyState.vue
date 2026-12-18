<script setup lang="ts">
/**
 * 列表空状态：统一提示文案 + 可选操作
 */
import { Inbox } from 'lucide-vue-next'

withDefaults(
  defineProps<{
    title?: string
    description?: string
  }>(),
  {
    title: '暂无内容',
    description: '',
  },
)
</script>

<template>
  <div class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-[#D9D0BE] bg-[#FBF8F1] px-6 py-12 text-center">
    <span class="flex h-12 w-12 items-center justify-center rounded-full bg-[#EFE8DA] text-[#8C5E38]">
      <Inbox class="h-6 w-6" />
    </span>
    <p class="font-display text-base text-[#2C2620]">{{ title }}</p>
    <p v-if="description" class="max-w-[420px] text-sm text-[#7C746A]">{{ description }}</p>
    <slot />
  </div>
</template>
