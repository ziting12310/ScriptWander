/**
 * 全局轻提示：模块级单例，由 App.vue 中的 ToastHost 统一渲染
 */
import { readonly, ref } from 'vue'

export type ToastType = 'info' | 'success' | 'error'

export interface ToastItem {
  id: number
  message: string
  type: ToastType
}

const toasts = ref<ToastItem[]>([])
let seq = 0

export function dismissToast(id: number): void {
  toasts.value = toasts.value.filter((item) => item.id !== id)
}

export function showToast(message: string, type: ToastType = 'info', duration = 2400): void {
  const id = ++seq
  toasts.value = [...toasts.value, { id, message, type }]
  window.setTimeout(() => dismissToast(id), duration)
}

export function useToast() {
  return { toasts: readonly(toasts), showToast, dismissToast }
}
