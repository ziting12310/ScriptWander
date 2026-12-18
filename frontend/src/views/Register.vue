<script setup lang="ts">
/**
 * 注册页（P-09）：用户名 4~20 位、密码 6~32 位、邮箱唯一
 */
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ChevronLeft, Loader2, LockKeyhole, Mail, UserRound } from 'lucide-vue-next'
import PaperBackdrop from '@/components/common/PaperBackdrop.vue'
import { ApiError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { showToast } from '@/composables/useToast'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const email = ref('')
const loading = ref(false)
const errorMessage = ref('')

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function validate(name: string): string {
  if (name.length < 4 || name.length > 20) return '用户名长度需为 4~20 个字符'
  if (password.value.length < 6 || password.value.length > 32) return '密码长度需为 6~32 个字符'
  if (!EMAIL_PATTERN.test(email.value.trim())) return '请输入有效的邮箱地址'
  return ''
}

async function submit() {
  if (loading.value) return
  const name = username.value.trim()
  const invalid = validate(name)
  if (invalid) {
    errorMessage.value = invalid
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    await auth.register({ username: name, password: password.value, email: email.value.trim() })
    // 注册成功后直接登录，减少一次跳转
    await auth.login({ username: name, password: password.value })
    showToast('注册成功，已自动登录', 'success')
    await router.replace('/')
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '注册失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="relative flex min-h-svh flex-col items-center justify-center overflow-hidden bg-[#F8F4EC] px-4 py-12">
    <PaperBackdrop />

    <RouterLink
      to="/login"
      class="absolute top-6 left-6 flex items-center gap-1 text-sm text-[#7C746A] no-underline transition-colors hover:text-[#2C2620]"
    >
      <ChevronLeft class="h-4 w-4" />
      返回登录
    </RouterLink>

    <div class="relative z-10 w-full max-w-[400px] rounded-3xl border border-[#E4DCCB] bg-[#FBF8F1] p-8 shadow-sm">
      <h1 class="font-display text-center text-[28px] text-[#2C2620]">注册书友账号</h1>
      <p class="mt-2 text-center text-sm text-[#7C746A]">注册后即可投稿文学点位、打卡留念</p>

      <form class="mt-7 space-y-4" @submit.prevent="submit">
        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">用户名</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <UserRound class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="username"
              type="text"
              autocomplete="username"
              placeholder="4~20 个字符"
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
              autocomplete="new-password"
              placeholder="6~32 个字符"
              class="w-full border-none bg-transparent text-sm text-[#2C2620] outline-none placeholder:text-[#B6BDB8]"
            />
          </span>
        </label>

        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">邮箱</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <Mail class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="email"
              type="email"
              autocomplete="email"
              placeholder="用于找回账号"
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
          {{ loading ? '注册中…' : '注册并登录' }}
        </button>
      </form>

      <p class="mt-5 text-center text-sm text-[#7C746A]">
        已有账号？
        <RouterLink to="/login" class="text-[#8C5E38] no-underline hover:underline">去登录</RouterLink>
      </p>
    </div>
  </div>
</template>
