<script setup lang="ts">
/**
 * 二级页面通用外壳：顶部导航 + 内容区 + 移动端 Tab
 * 首页（P-01）保持全屏地图，不使用本布局
 */
import { ChevronLeft, LogOut, UserRound } from 'lucide-vue-next'
import { useRouter } from 'vue-router'
import MobileTabBar from '@/components/common/MobileTabBar.vue'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'

withDefaults(defineProps<{ backTo?: string; showTabbar?: boolean }>(), {
  backTo: '',
  showTabbar: true,
})

const router = useRouter()
const { isGuest, displayName, isAdmin, logout } = useAuth()

const navs = [
  { label: '文学地图', to: '/' },
  { label: '作品库', to: '/works' },
  { label: '路线', to: '/routes' },
]

async function onLogout() {
  await logout()
  showToast('已退出登录')
  await router.push('/')
}
</script>

<template>
  <div class="min-h-svh bg-[#F8F4EC] pb-16 md:pb-0">
    <header class="sticky top-0 z-10 border-b border-[#E4DCCB] bg-[#F8F4EC]/92 backdrop-blur-[10px]">
      <div class="mx-auto flex h-14 max-w-[1200px] items-center gap-4 px-4 md:px-8">
        <button
          v-if="backTo"
          class="flex cursor-pointer items-center gap-0.5 border-none bg-transparent p-0 text-sm text-[#7C746A] transition-colors hover:text-[#2C2620]"
          @click="router.push(backTo)"
        >
          <ChevronLeft class="h-4 w-4" />
          返回
        </button>

        <RouterLink to="/" class="font-display shrink-0 text-[20px] leading-none text-[#2C2620] no-underline">
          纸间行迹
        </RouterLink>

        <nav class="ml-4 hidden items-center gap-6 md:flex">
          <RouterLink
            v-for="nav in navs"
            :key="nav.to"
            :to="nav.to"
            class="text-sm text-[#3B342C] no-underline transition-opacity hover:opacity-60"
            active-class="text-[#B0472F]"
          >
            {{ nav.label }}
          </RouterLink>
        </nav>

        <div class="ml-auto flex items-center gap-3">
          <template v-if="isGuest">
            <RouterLink
              to="/login"
              class="rounded-full bg-[#2C2620] px-4 py-1.5 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
            >
              登录
            </RouterLink>
          </template>
          <template v-else>
            <RouterLink
              to="/profile"
              class="flex items-center gap-1.5 text-sm text-[#3B342C] no-underline transition-opacity hover:opacity-60"
            >
              <UserRound class="h-4 w-4" />
              {{ displayName }}
            </RouterLink>
            <RouterLink
              v-if="isAdmin"
              to="/admin"
              class="text-sm text-[#8C5E38] no-underline transition-opacity hover:opacity-60"
            >
              后台
            </RouterLink>
            <button
              class="flex cursor-pointer items-center gap-1 border-none bg-transparent p-0 text-sm text-[#7C746A] transition-colors hover:text-[#2C2620]"
              @click="onLogout"
            >
              <LogOut class="h-4 w-4" />
              退出
            </button>
          </template>
        </div>
      </div>
    </header>

    <main class="mx-auto w-full max-w-[1200px] px-4 py-6 md:px-8">
      <slot />
    </main>

    <MobileTabBar v-if="showTabbar" />
  </div>
</template>
