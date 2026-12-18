<script setup lang="ts">
/**
 * 后台二次确认弹窗：中性风格，与前台宣纸弹窗区分
 */
import { onBeforeUnmount, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    open: boolean
    title?: string
    message?: string
    confirmText?: string
    danger?: boolean
    loading?: boolean
  }>(),
  {
    title: '确认操作',
    message: '',
    confirmText: '确认',
    danger: false,
    loading: false,
  },
)

const emit = defineEmits<{
  'update:open': [value: boolean]
  confirm: []
}>()

function close() {
  if (props.loading) return
  emit('update:open', false)
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && props.open) close()
}

watch(
  () => props.open,
  (open) => {
    if (open) window.addEventListener('keydown', onKeydown)
    else window.removeEventListener('keydown', onKeydown)
  },
  { immediate: true },
)

onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))
</script>

<template>
  <Teleport to="body">
    <div
      v-if="open"
      class="fixed inset-0 z-[95] flex items-center justify-center bg-[#111827]/45 px-4"
      role="dialog"
      aria-modal="true"
      @click.self="close"
    >
      <div class="w-full max-w-[420px] rounded-xl border border-[#E3E5E8] bg-white p-5 shadow-xl">
        <h3 class="text-base font-semibold text-[#1F2937]">{{ title }}</h3>
        <p v-if="message" class="mt-2 text-sm leading-6 text-[#4B5563]">{{ message }}</p>
        <slot />
        <div class="mt-5 flex justify-end gap-3">
          <button
            class="h-9 cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-4 text-sm text-[#374151] transition-colors hover:bg-[#F7F8F9] disabled:cursor-not-allowed disabled:opacity-50"
            :disabled="loading"
            @click="close"
          >
            取消
          </button>
          <button
            class="h-9 cursor-pointer rounded-lg px-4 text-sm text-white transition-colors disabled:cursor-not-allowed disabled:opacity-60"
            :class="danger ? 'bg-[#A84334] hover:bg-[#8F3626]' : 'bg-[#8C5E38] hover:bg-[#7A4F2E]'"
            :disabled="loading"
            @click="emit('confirm')"
          >
            {{ loading ? '处理中…' : confirmText }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>
