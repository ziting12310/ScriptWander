<script setup lang="ts">
/**
 * 二次确认弹窗：上下架、封禁、批量审核等危险操作前置确认
 */
import { onBeforeUnmount, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    open: boolean
    title?: string
    message?: string
    confirmText?: string
    cancelText?: string
    danger?: boolean
  }>(),
  {
    title: '确认操作',
    message: '',
    confirmText: '确认',
    cancelText: '取消',
    danger: false,
  },
)

const emit = defineEmits<{
  'update:open': [value: boolean]
  confirm: []
  cancel: []
}>()

function close() {
  emit('update:open', false)
  emit('cancel')
}

function onCancel() {
  close()
}

function onConfirm() {
  emit('confirm')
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
    <Transition name="dialog">
      <div
        v-if="open"
        class="fixed inset-0 z-[90] flex items-center justify-center bg-[#2C2620]/45 px-4"
        role="dialog"
        aria-modal="true"
        @click.self="onCancel"
      >
        <div class="w-full max-w-[400px] rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] p-6 shadow-xl">
          <h3 class="font-display text-lg text-[#2C2620]">{{ title }}</h3>
          <p v-if="message" class="mt-2 text-sm leading-6 text-[#5A625F]">{{ message }}</p>
          <slot />
          <div class="mt-6 flex justify-end gap-3">
            <button
              class="cursor-pointer rounded-full border border-[#D9D0BE] bg-transparent px-5 py-2 text-sm text-[#3B342C] transition-colors hover:bg-[#EFE8DA]"
              @click="onCancel"
            >
              {{ cancelText }}
            </button>
            <button
              class="cursor-pointer rounded-full px-5 py-2 text-sm text-[#F8F4EC] transition-colors"
              :class="danger ? 'bg-[#8F3626] hover:bg-[#7A2C1E]' : 'bg-[#2C2620] hover:bg-[#443C32]'"
              @click="onConfirm"
            >
              {{ confirmText }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.dialog-enter-active,
.dialog-leave-active {
  transition: opacity 0.18s ease;
}
.dialog-enter-from,
.dialog-leave-to {
  opacity: 0;
}
</style>
