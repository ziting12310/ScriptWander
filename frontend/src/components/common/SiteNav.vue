<script setup lang="ts">
/**
 * 站点导航（唯一来源）：首页浮层导航与二级页吸顶条共用一套
 *
 * - 左组：返回（可选）→ 品牌字标 + 朱砂竖线锚 → 导航书签（当前页朱砂纸签态）
 * - 右组：搜索（可选）→ 用户菜单（个人中心 / 我的主页 / 管理后台 / 退出登录）→ 主行动按钮（可选）
 * - 退出登录走二次确认，避免误触掉登录态
 * - 书友主页入口对登录用户常驻，管理员无公开主页故不显示
 */
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bookmark, ChevronDown, ChevronLeft, LogOut, Search, UserRound } from 'lucide-vue-next'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'

const props = withDefaults(
  defineProps<{
    /** bar：二级页吸顶条，紧凑；overlay：首页地图浮层，字号更大 */
    variant?: 'bar' | 'overlay'
    backTo?: string
    showSearch?: boolean
    /** 主行动按钮：书友为「投稿点位」，管理员为「管理后台」 */
    showCta?: boolean
  }>(),
  { variant: 'bar', backTo: '', showSearch: false, showCta: false },
)

const emit = defineEmits<{ search: [] }>()

const route = useRoute()
const router = useRouter()
const { user, isGuest, displayName, isAdmin, logout } = useAuth()

const menuOpen = ref(false)
const confirmOpen = ref(false)

const isOverlay = computed(() => props.variant === 'overlay')

const navClass = computed(() =>
  isOverlay.value
    ? 'pointer-events-auto relative flex w-full items-center gap-5 px-8 pt-4 pb-3 max-md:px-4 max-md:pt-3'
    : 'pointer-events-auto flex h-14 w-full items-center gap-4',
)

const brandClass = computed(() =>
  isOverlay.value
    ? 'font-display shrink-0 text-[28px] leading-none text-scrollland-ink-dark no-underline select-none max-md:text-[24px]'
    : 'font-display shrink-0 text-[20px] leading-none text-[#2C2620] no-underline select-none',
)

const underlineClass = computed(() => (isOverlay.value ? 'h-6' : 'h-4'))

const navs = computed(() => [
  { label: '文学地图', to: '/' },
  { label: '作品库', to: '/works' },
  { label: '路线', to: '/routes' },
  // 书友公开主页：登录且非管理员时常驻
  ...(user.value && !isAdmin.value ? [{ label: '我的主页', to: `/users/${user.value.id}` }] : []),
])

const linkBase = 'rounded-[3px] px-2.5 py-1.5 text-[14px] font-medium no-underline transition-colors'
const linkIdle = 'text-[#2C2620]/70 hover:bg-[#EFE9DC] hover:text-[#2C2620]'
const linkActive = 'bg-[#EFE9DC] text-[#B0472F] shadow-[inset_0_-2px_0_0_#B0472F]'

const menuItemClass =
  'flex w-full cursor-pointer items-center gap-2 rounded-lg border-none bg-transparent px-3 py-2 text-[13px] text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]'

const initial = computed(() => (displayName.value || '书').slice(0, 1))

function isActive(to: string): boolean {
  if (to === '/') return route.path === '/'
  return route.path === to || route.path.startsWith(`${to}/`)
}

function onSearch() {
  emit('search')
}

function onCta() {
  // 首页的管理员主按钮直接进后台；书友走投稿（游客先登录）
  if (isAdmin.value) {
    void router.push('/admin')
    return
  }
  if (isGuest.value) {
    void router.push({ path: '/login', query: { redirect: '/submit' } })
    return
  }
  void router.push('/submit')
}

async function onLogout() {
  menuOpen.value = false
  await logout()
  showToast('已退出登录')
  await router.push('/')
}

function askLogout() {
  menuOpen.value = false
  confirmOpen.value = true
}

// 路由变化时收起浮层，避免跨页残留
watch(
  () => route.fullPath,
  () => {
    menuOpen.value = false
  },
)
</script>

<template>
  <nav :class="navClass" aria-label="站点导航">
    <button
      v-if="backTo"
      class="flex cursor-pointer items-center gap-0.5 border-none bg-transparent p-0 text-sm text-[#7C746A] transition-colors hover:text-[#2C2620]"
      @click="router.push(backTo)"
    >
      <ChevronLeft class="h-4 w-4" />
      返回
    </button>

    <!-- 品牌字标 + 朱砂竖线锚：把字标和导航连成一组，宽屏不散 -->
    <RouterLink to="/" :class="brandClass">纸间行迹</RouterLink>
    <span
      :class="['w-[3px] shrink-0 rounded-full bg-[#B0472F]/60', underlineClass]"
      aria-hidden="true"
    ></span>

    <div class="flex items-center gap-1 max-md:hidden">
      <RouterLink
        v-for="nav in navs"
        :key="nav.to"
        :to="nav.to"
        :class="[linkBase, isActive(nav.to) ? linkActive : linkIdle]"
      >
        {{ nav.label }}
      </RouterLink>
    </div>

    <div class="ml-auto flex items-center gap-3">
      <button
        v-if="showSearch"
        class="flex h-9 w-9 cursor-pointer items-center justify-center rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/80 text-[#3C4F4E] transition-colors hover:border-[#3C4F4E]"
        aria-label="搜索地点或作品"
        @click="onSearch"
      >
        <Search class="h-4 w-4" />
      </button>

      <RouterLink
        v-if="isGuest"
        to="/login"
        class="rounded-full bg-[#2C2620] px-4 py-1.5 text-[13px] text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        登录
      </RouterLink>

      <div v-else class="relative">
        <button
          class="flex cursor-pointer items-center gap-1.5 rounded-full border border-[#D9D0BE] bg-[#F8F4EC]/80 py-1 pl-1 pr-2.5 text-[13px] text-[#2C2620] transition-colors hover:border-[#3C4F4E]"
          :aria-expanded="menuOpen"
          aria-haspopup="menu"
          @click="menuOpen = !menuOpen"
        >
          <span
            class="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-[#3C4F4E] text-[12px] text-[#F8F4EC]"
          >
            {{ initial }}
          </span>
          <span class="max-md:hidden">{{ displayName }}</span>
          <ChevronDown class="h-3.5 w-3.5 text-[#7C746A] transition-transform" :class="menuOpen ? 'rotate-180' : ''" />
        </button>

        <!-- 点击空白处收起 -->
        <div v-if="menuOpen" class="fixed inset-0 z-[40]" @click="menuOpen = false"></div>

        <Transition name="menu">
          <div
            v-if="menuOpen"
            class="absolute right-0 top-[calc(100%+8px)] z-[41] w-44 rounded-xl border border-[#E4DCCB] bg-[#FBF8F1] p-1.5 shadow-[0_10px_30px_rgba(44,38,32,0.12)]"
            role="menu"
          >
            <RouterLink
              v-if="user && !isAdmin"
              :to="`/users/${user.id}`"
              :class="menuItemClass"
              role="menuitem"
            >
              <Bookmark class="h-3.5 w-3.5 text-[#7C746A]" />
              我的主页
            </RouterLink>
            <RouterLink to="/settings" :class="menuItemClass" role="menuitem">
              <Settings class="h-3.5 w-3.5 text-[#7C746A]" />
              账号设置
            </RouterLink>
            <RouterLink v-if="isAdmin && !showCta" to="/admin" :class="menuItemClass" role="menuitem">
              <UserRound class="h-3.5 w-3.5 text-[#8C5E38]" />
              管理后台
            </RouterLink>
            <div class="my-1 h-px bg-[#E4DCCB]"></div>
            <button :class="[menuItemClass, 'text-[#B0472F]']" role="menuitem" @click="askLogout">
              <LogOut class="h-3.5 w-3.5" />
              退出登录
            </button>
          </div>
        </Transition>
      </div>

      <button
        v-if="showCta"
        class="cursor-pointer rounded-full px-4 py-2 text-[13px] transition-colors"
        :class="
          isAdmin
            ? 'border border-[#2C2620] bg-transparent text-[#2C2620] hover:bg-[#2C2620] hover:text-[#F8F4EC]'
            : 'border-none bg-[#2C2620] text-[#F8F4EC] hover:bg-[#443C32]'
        "
        @click="onCta"
      >
        {{ isAdmin ? '管理后台' : '投稿点位' }}
      </button>
    </div>

    <ConfirmDialog
      v-model:open="confirmOpen"
      title="退出登录"
      message="退出后需要重新登录才能打卡、投稿和留言，确认退出当前账号？"
      confirm-text="退出登录"
      danger
      @confirm="onLogout"
    />
  </nav>
</template>

<style scoped>
.menu-enter-active,
.menu-leave-active {
  transition:
    opacity 0.16s ease,
    transform 0.16s ease;
}
.menu-enter-from,
.menu-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
