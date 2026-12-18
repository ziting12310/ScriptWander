<script setup lang="ts">
/**
 * 后台状态徽标：统一状态色彩，避免每页重复 class
 */
type Tone = 'green' | 'gray' | 'amber' | 'red' | 'blue'

withDefaults(
  defineProps<{
    label: string
    tone?: Tone
  }>(),
  { tone: 'gray' },
)

const tones: Record<Tone, string> = {
  green: 'bg-[#E7F4EC] text-[#2F6B45]',
  gray: 'bg-[#EEF0F2] text-[#5B6470]',
  amber: 'bg-[#FBF1DF] text-[#96631B]',
  red: 'bg-[#FBEAE8] text-[#A84334]',
  blue: 'bg-[#E8F0FA] text-[#2F5C96]',
}
</script>

<template>
  <span
    class="inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium whitespace-nowrap"
    :class="tones[tone]"
  >
    {{ label }}
  </span>
</template>
