<script setup lang="ts">
/**
 * 后台右侧抽屉：作品 / 点位 / 路线 新建编辑共用
 */
import { onBeforeUnmount, watch } from 'vue'
import { X } from 'lucide-vue-next'

const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    description?: string
    width?: string
  }>(),
  {
    description: '',
    width: 'max-w-[560px]',
  },
)

const emit = defineEmits<{ 'update:open': [value: boolean] }>()

function close() {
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
    <Transition name="drawer">
      <div v-if="open" class="fixed inset-0 z-[80] flex justify-end bg-[#111827]/40" @click.self="close">
        <aside
          class="flex h-full w-full flex-col bg-white shadow-2xl"
          :class="width"
          role="dialog"
          aria-modal="true"
        >
          <header class="flex items-start justify-between gap-4 border-b border-[#E3E5E8] px-5 py-4">
            <div class="min-w-0">
              <h2 class="truncate text-base font-semibold text-[#1F2937]">{{ title }}</h2>
              <p v-if="description" class="mt-1 text-xs text-[#6B7280]">{{ description }}</p>
            </div>
            <button
              class="flex h-8 w-8 shrink-0 cursor-pointer items-center justify-center rounded-lg border-none bg-transparent text-[#6B7280] transition-colors hover:bg-[#F3F4F6]"
              aria-label="关闭"
              @click="close"
            >
              <X class="h-4 w-4" />
            </button>
          </header>

          <div class="min-h-0 flex-1 overflow-y-auto px-5 py-4">
            <slot />
          </div>

          <footer v-if="$slots.footer" class="flex justify-end gap-3 border-t border-[#E3E5E8] px-5 py-3">
            <slot name="footer" />
          </footer>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.drawer-enter-active,
.drawer-leave-active {
  transition: opacity 0.2s ease;
}

.drawer-enter-active aside,
.drawer-leave-active aside {
  transition: transform 0.22s ease;
}

.drawer-enter-from,
.drawer-leave-to {
  opacity: 0;
}

.drawer-enter-from aside,
.drawer-leave-to aside {
  transform: translateX(24px);
}
</style>
