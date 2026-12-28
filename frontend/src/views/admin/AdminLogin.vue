<script setup lang="ts">
/**
 * 管理后台独立登录页（/admin/login）
 *
 * 后台与书友前台完全分离：管理员从本站专属入口登录，不再经过书友登录页，
 * 登录成功后只允许回跳到 /admin 下的地址；书友账号在此登录会被直接拒绝。
 */
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Loader2, LockKeyhole, ShieldCheck, UserRound } from 'lucide-vue-next'
import { ApiError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const loading = ref(false)
const errorMessage = ref('')

/** 只接受后台内部回跳，避免借登录页跳到前台或站外 */
const redirectTarget = ref((() => {
  const value = route.query.redirect
  if (typeof value !== 'string') return '/admin'
  if (!value.startsWith('/admin') || value.startsWith('//')) return '/admin'
  return value
})())

async function submit() {
  if (loading.value) return
  const name = username.value.trim()
  if (!name || !password.value) {
    errorMessage.value = '请输入管理员用户名和密码'
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    const result = await auth.login({ username: name, password: password.value })
    if (result.user.role !== 'ADMIN') {
      await auth.logout()
      errorMessage.value = '该账号不是管理员账号，无法登录后台'
      return
    }
    await router.replace(redirectTarget.value)
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="flex min-h-svh flex-col items-center justify-center bg-[#F5F6F7] px-4 py-12 text-[#1F2937]">
    <div class="w-full max-w-[380px]">
      <div class="mb-6 flex flex-col items-center text-center">
        <span class="flex h-11 w-11 items-center justify-center rounded-xl bg-white text-[#8C5E38] shadow-sm ring-1 ring-[#E3E5E8]">
          <ShieldCheck class="h-5 w-5" />
        </span>
        <h1 class="mt-4 text-[22px] font-semibold text-[#1F2937]">纸间行迹 · 后台登录</h1>
        <p class="mt-1.5 text-[13px] text-[#6B7280]">仅限管理员账号，书友请前往前台使用</p>
      </div>

      <div class="rounded-2xl border border-[#E3E5E8] bg-white p-7 shadow-sm">
        <form class="space-y-4" @submit.prevent="submit">
          <label class="block">
            <span class="mb-1.5 block text-[13px] font-medium text-[#374151]">管理员账号</span>
            <span class="flex items-center gap-2 rounded-lg border border-[#D1D5DB] bg-white px-3 py-2.5 transition-colors focus-within:border-[#8C5E38]">
              <UserRound class="h-4 w-4 text-[#9CA3AF]" />
              <input
                v-model="username"
                type="text"
                autocomplete="username"
                placeholder="请输入管理员用户名"
                class="w-full border-none bg-transparent text-sm text-[#1F2937] outline-none placeholder:text-[#B6BDC6]"
              />
            </span>
          </label>

          <label class="block">
            <span class="mb-1.5 block text-[13px] font-medium text-[#374151]">密码</span>
            <span class="flex items-center gap-2 rounded-lg border border-[#D1D5DB] bg-white px-3 py-2.5 transition-colors focus-within:border-[#8C5E38]">
              <LockKeyhole class="h-4 w-4 text-[#9CA3AF]" />
              <input
                v-model="password"
                type="password"
                autocomplete="current-password"
                placeholder="请输入密码"
                class="w-full border-none bg-transparent text-sm text-[#1F2937] outline-none placeholder:text-[#B6BDC6]"
              />
            </span>
          </label>

          <p v-if="errorMessage" class="rounded-lg bg-[#FEE2E2] px-3 py-2 text-[13px] text-[#B91C1C]">
            {{ errorMessage }}
          </p>

          <button
            type="submit"
            class="flex w-full cursor-pointer items-center justify-center gap-2 rounded-lg bg-[#2C2620] py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#443C32] disabled:cursor-not-allowed disabled:opacity-60"
            :disabled="loading"
          >
            <Loader2 v-if="loading" class="h-4 w-4 animate-spin" />
            {{ loading ? '登录中…' : '登录后台' }}
          </button>
        </form>
      </div>

      <p class="mt-5 text-center text-xs text-[#9CA3AF]">仅管理员可访问 · 操作将记录管理员账号</p>
    </div>
  </div>
</template>