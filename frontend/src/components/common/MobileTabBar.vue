<script setup lang="ts">
/**
 * 移动端底部 Tab（设计稿 P-01 移动端）：地图 / 书库 / 投稿 / 我的
 */
import { BookOpen, MapPin, PenLine, User } from 'lucide-vue-next'
import { useRoute } from 'vue-router'

const route = useRoute()

const tabs = [
  { label: '地图', to: '/', icon: MapPin },
  { label: '书库', to: '/works', icon: BookOpen },
  { label: '投稿', to: '/submit', icon: PenLine },
  { label: '我的', to: '/profile', icon: User },
]

function isActive(to: string): boolean {
  if (to === '/') return route.path === '/'
  return route.path === to || route.path.startsWith(`${to}/`)
}
</script>

<template>
  <nav
    class="fixed inset-x-0 bottom-0 z-20 flex items-stretch border-t border-[#D9D0BE] bg-[#F8F4EC]/95 pb-[env(safe-area-inset-bottom)] backdrop-blur-[10px] md:hidden"
    aria-label="移动端导航"
  >
    <RouterLink
      v-for="tab in tabs"
      :key="tab.to"
      :to="tab.to"
      class="flex flex-1 flex-col items-center gap-1 py-2.5 text-[11px] transition-colors"
      :class="isActive(tab.to) ? 'text-[#B0472F]' : 'text-[#7C746A]'"
    >
      <component :is="tab.icon" class="h-5 w-5" />
      {{ tab.label }}
    </RouterLink>
  </nav>
</template>
