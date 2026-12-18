<script setup lang="ts">
/**
 * WorkCover · 作品封面：无封面图时以竖排书名作为书封占位
 * 尺寸由外层容器控制
 */
defineProps<{
  title: string
  coverUrl?: string | null
}>()
</script>

<template>
  <div class="relative h-full w-full overflow-hidden bg-gradient-to-br from-[#F4EFE4] to-[#E4DCCB]">
    <img v-if="coverUrl" :src="coverUrl" :alt="title" class="h-full w-full object-cover" />
    <div v-else class="flex h-full w-full items-center justify-center px-2">
      <span
        class="font-display text-center text-[clamp(15px,2.4vw,24px)] leading-[1.4] tracking-[0.16em] text-[#8C5E38]"
        style="writing-mode: vertical-rl; max-height: 100%"
      >
        {{ title }}
      </span>
    </div>
    <div class="pointer-events-none absolute inset-0 border border-[#D9D0BE]"></div>
  </div>
</template>
