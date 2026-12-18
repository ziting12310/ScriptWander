<script setup lang="ts">
/**
 * 全局轻提示容器：挂在 App.vue，显示 useToast 推送的消息
 */
import type { Component } from 'vue'
import { CheckCircle2, Info, X, XCircle } from 'lucide-vue-next'
import { useToast, type ToastType } from '@/composables/useToast'

const { toasts, dismissToast } = useToast()

const icons: Record<ToastType, Component> = {
  info: Info,
  success: CheckCircle2,
  error: XCircle,
}

const tones: Record<ToastType, string> = {
  info: 'bg-[#2C2620]/92 text-[#F8F4EC]',
  success: 'bg-[#3C4F4E]/95 text-[#F8F4EC]',
  error: 'bg-[#8F3626]/95 text-[#F8F4EC]',
}
</script>

<template>
  <Teleport to="body">
    <div class="pointer-events-none fixed inset-x-0 bottom-16 z-[100] flex flex-col items-center gap-2 px-4">
      <TransitionGroup name="toast">
        <div
          v-for="item in toasts"
          :key="item.id"
          class="pointer-events-auto flex max-w-[92vw] items-center gap-2 rounded-full px-4 py-2 text-sm shadow-lg backdrop-blur-sm"
          :class="tones[item.type]"
        >
          <component :is="icons[item.type]" class="h-4 w-4 shrink-0" />
          <span class="break-words">{{ item.message }}</span>
          <button
            class="ml-1 shrink-0 cursor-pointer border-none bg-transparent p-0 text-current opacity-70 transition-opacity hover:opacity-100"
            aria-label="关闭提示"
            @click="dismissToast(item.id)"
          >
            <X class="h-3.5 w-3.5" />
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(8px);
}
</style>
