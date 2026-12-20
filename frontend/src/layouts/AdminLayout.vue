<script setup lang="ts">
/**
 * 管理后台外壳（A-01）：中性浅色后台风格，不使用宣纸地图主题
 */
import {
  BookOpen,
  CalendarCheck,
  ClipboardCheck,
  LayoutDashboard,
  LogOut,
  MapPin,
  Route as RouteIcon,
  Users,
} from 'lucide-vue-next'
import { useRoute, useRouter } from 'vue-router'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const { displayName, logout } = useAuth()

const navs = [
  { label: '数据概览', to: '/admin', icon: LayoutDashboard, exact: true },
  { label: '作品管理', to: '/admin/works', icon: BookOpen },
  { label: '投稿审核', to: '/admin/reviews', icon: ClipboardCheck },
  { label: '点位管理', to: '/admin/locations', icon: MapPin },
  { label: '用户管理', to: '/admin/users', icon: Users },
  { label: '打卡管理', to: '/admin/checkins', icon: CalendarCheck },
  { label: '路线管理', to: '/admin/routes', icon: RouteIcon },
]

function isActive(to: string, exact = false): boolean {
  return exact ? route.path === to : route.path === to || route.path.startsWith(`${to}/`)
}

async function onLogout() {
  await logout()
  showToast('已退出后台', 'success')
  // 全站统一登录页；登录后由守卫决定能否回到后台
  await router.replace({ path: '/login', query: { redirect: '/admin' } })
}
</script>

<template>
  <div class="flex min-h-svh bg-[#F5F6F7] text-[#1F2937]">
    <aside class="hidden w-56 shrink-0 flex-col border-r border-[#E3E5E8] bg-white md:flex">
      <div class="flex h-14 items-center border-b border-[#E3E5E8] px-5">
        <span class="text-[15px] font-semibold">纸间行迹 · 后台</span>
      </div>

      <nav class="flex-1 space-y-1 p-3">
        <RouterLink
          v-for="nav in navs"
          :key="nav.to"
          :to="nav.to"
          class="flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm no-underline transition-colors"
          :class="
            isActive(nav.to, nav.exact)
              ? 'bg-[#F3EDE4] font-medium text-[#8C5E38]'
              : 'text-[#4B5563] hover:bg-[#F7F8F9]'
          "
        >
          <component :is="nav.icon" class="h-4 w-4" />
          {{ nav.label }}
        </RouterLink>
      </nav>

      <div class="space-y-1 border-t border-[#E3E5E8] p-3">
        <RouterLink
          to="/"
          class="flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-[#4B5563] no-underline transition-colors hover:bg-[#F7F8F9]"
        >
          回到前台
        </RouterLink>
        <button
          class="flex w-full cursor-pointer items-center gap-2 rounded-lg border-none bg-transparent px-3 py-2 text-sm text-[#4B5563] transition-colors hover:bg-[#F7F8F9]"
          @click="onLogout"
        >
          <LogOut class="h-4 w-4" />
          退出登录
        </button>
      </div>
    </aside>

    <div class="flex min-w-0 flex-1 flex-col">
      <header class="flex h-14 items-center justify-between gap-3 border-b border-[#E3E5E8] bg-white px-4 md:px-6">
        <div class="flex min-w-0 items-center gap-2">
          <span
            class="shrink-0 rounded-full bg-[#F3EDE4] px-2 py-0.5 text-[11px] font-medium text-[#8C5E38]"
          >
            管理员模式
          </span>
          <span class="truncate text-sm text-[#6B7280]">
            {{ route.meta.title ?? '后台' }}
          </span>
        </div>
        <div class="flex shrink-0 items-center gap-3 text-sm text-[#4B5563]">
          <RouterLink
            to="/"
            class="rounded-lg border border-[#E3E5E8] bg-white px-3 py-1 text-xs text-[#4B5563] no-underline transition-colors hover:bg-[#F7F8F9]"
          >
            返回前台
          </RouterLink>
          <span class="max-sm:hidden">{{ displayName }}</span>
          <button
            class="cursor-pointer rounded-lg border border-[#E3E5E8] bg-white px-3 py-1 text-xs text-[#4B5563] transition-colors hover:bg-[#F7F8F9]"
            @click="onLogout"
          >
            退出
          </button>
        </div>
      </header>

      <main class="min-w-0 flex-1 p-4 md:p-6">
        <RouterView />
      </main>
    </div>
  </div>
</template>
