<script setup lang="ts">
/**
 * 登录页（P-09）：同时服务用户端 /login 与后台 /admin/login
 */
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChevronLeft, Loader2, LockKeyhole, UserRound } from 'lucide-vue-next'
import PaperBackdrop from '@/components/common/PaperBackdrop.vue'
import { ApiError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const loading = ref(false)
const errorMessage = ref('')

const isAdminEntry = computed(() => Boolean(route.meta.adminEntry))
const redirectTarget = computed(() => {
  const value = route.query.redirect
  return typeof value === 'string' && value.startsWith('/') ? value : ''
})

async function submit() {
  if (loading.value) return
  const name = username.value.trim()
  if (!name || !password.value) {
    errorMessage.value = '请输入用户名和密码'
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    await auth.login({ username: name, password: password.value })
    if (isAdminEntry.value && !auth.isAdmin) {
      await auth.logout()
      errorMessage.value = '该账号不是管理员，无法进入后台'
      return
    }
    await router.replace(redirectTarget.value || (auth.isAdmin ? '/admin' : '/'))
  } catch (error) {
    // 错误提示不区分「账号不存在」与「密码错误」，避免泄露账号是否注册
    errorMessage.value = error instanceof ApiError ? error.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="relative flex min-h-svh flex-col items-center justify-center overflow-hidden bg-[#F8F4EC] px-4 py-12">
    <PaperBackdrop />

    <RouterLink
      to="/"
      class="absolute top-6 left-6 flex items-center gap-1 text-sm text-[#7C746A] no-underline transition-colors hover:text-[#2C2620]"
    >
      <ChevronLeft class="h-4 w-4" />
      回到地图
    </RouterLink>

    <div class="relative z-10 w-full max-w-[400px] rounded-3xl border border-[#E4DCCB] bg-[#FBF8F1] p-8 shadow-sm">
      <h1 class="font-display text-center text-[28px] text-[#2C2620]">
        {{ isAdminEntry ? '后台登录' : '登录纸间行迹' }}
      </h1>
      <p class="mt-2 text-center text-sm text-[#7C746A]">
        {{ isAdminEntry ? '仅管理员账号可进入审核后台' : '登录后可投稿点位、打卡记录' }}
      </p>

      <form class="mt-7 space-y-4" @submit.prevent="submit">
        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">用户名</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <UserRound class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="username"
              type="text"
              autocomplete="username"
              placeholder="请输入用户名"
              class="w-full border-none bg-transparent text-sm text-[#2C2620] outline-none placeholder:text-[#B6BDB8]"
            />
          </span>
        </label>

        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">密码</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <LockKeyhole class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="password"
              type="password"
              autocomplete="current-password"
              placeholder="请输入密码"
              class="w-full border-none bg-transparent text-sm text-[#2C2620] outline-none placeholder:text-[#B6BDB8]"
            />
          </span>
        </label>

        <p v-if="errorMessage" class="rounded-lg bg-[#F7E4DF] px-3 py-2 text-[13px] text-[#8F3626]">
          {{ errorMessage }}
        </p>

        <button
          type="submit"
          class="flex w-full cursor-pointer items-center justify-center gap-2 rounded-full bg-[#2C2620] py-2.5 text-sm text-[#F8F4EC] transition-colors hover:bg-[#443C32] disabled:cursor-not-allowed disabled:opacity-60"
          :disabled="loading"
        >
          <Loader2 v-if="loading" class="h-4 w-4 animate-spin" />
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p v-if="!isAdminEntry" class="mt-5 text-center text-sm text-[#7C746A]">
        还没有账号？
        <RouterLink to="/register" class="text-[#8C5E38] no-underline hover:underline">立即注册</RouterLink>
      </p>
    </div>
  </div>
</template>
