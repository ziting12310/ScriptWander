<script setup lang="ts">
/**
 * 忘记密码（书友）：注册邮箱验证码 → 设置新密码
 * 约束：仅 READER 书友账号可用；必须先输入与账号匹配的注册邮箱才能获取验证码。
 */
import { computed, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ChevronLeft, KeyRound, Loader2, LockKeyhole, Mail, ShieldCheck, UserRound } from 'lucide-vue-next'
import PaperBackdrop from '@/components/common/PaperBackdrop.vue'
import { ApiError } from '@/api/http'
import { resetPassword, sendPasswordResetCode } from '@/api/auth'
import { showToast } from '@/composables/useToast'

const router = useRouter()

const step = ref<1 | 2>(1)
const username = ref('')
const email = ref('')
const code = ref('')
const newPassword = ref('')
const confirmPassword = ref('')

const sending = ref(false)
const submitting = ref(false)
const errorMessage = ref('')
const noticeMessage = ref('')
const debugCode = ref('')
const cooldown = ref(0)
let cooldownTimer: number | undefined

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const cooldownText = computed(() => (cooldown.value > 0 ? `${cooldown.value}s 后可重新发送` : '重新发送验证码'))

function startCooldown(seconds: number) {
  if (cooldownTimer) window.clearInterval(cooldownTimer)
  cooldown.value = Math.max(0, Math.floor(seconds))
  if (cooldown.value <= 0) return
  cooldownTimer = window.setInterval(() => {
    cooldown.value -= 1
    if (cooldown.value <= 0 && cooldownTimer) {
      window.clearInterval(cooldownTimer)
      cooldownTimer = undefined
    }
  }, 1000)
}

function validateIdentity(): string {
  const name = username.value.trim()
  const mail = email.value.trim()
  if (name.length < 4 || name.length > 20) return '用户名长度需为 4~20 个字符'
  if (!EMAIL_PATTERN.test(mail)) return '请输入有效的邮箱地址'
  return ''
}

async function sendCode(isResend = false) {
  if (sending.value || (isResend && cooldown.value > 0)) return
  const invalid = validateIdentity()
  if (invalid) {
    errorMessage.value = invalid
    return
  }
  sending.value = true
  errorMessage.value = ''
  if (!isResend) noticeMessage.value = ''
  try {
    const result = await sendPasswordResetCode({
      username: username.value.trim(),
      email: email.value.trim(),
    })
    step.value = 2
    debugCode.value = result.debugCode ?? ''
    const minutes = Math.max(1, Math.round(result.expiresInSeconds / 60))
    noticeMessage.value = result.debugCode
      ? `邮箱校验通过，验证码已生成（${minutes} 分钟内有效）`
      : `验证码已发送至 ${email.value.trim()}，${minutes} 分钟内有效`
    startCooldown(result.cooldownSeconds)
    if (isResend) showToast('验证码已重新发送', 'success')
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '验证码发送失败，请稍后重试'
  } finally {
    sending.value = false
  }
}

function editIdentity() {
  step.value = 1
  code.value = ''
  errorMessage.value = ''
  noticeMessage.value = ''
  debugCode.value = ''
}

async function submitReset() {
  if (submitting.value) return
  const name = username.value.trim()
  const mail = email.value.trim()
  if (!/^\d{6}$/.test(code.value.trim())) {
    errorMessage.value = '请输入 6 位数字验证码'
    return
  }
  if (newPassword.value.length < 6 || newPassword.value.length > 32) {
    errorMessage.value = '新密码长度需为 6~32 个字符'
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    errorMessage.value = '两次输入的新密码不一致'
    return
  }

  submitting.value = true
  errorMessage.value = ''
  try {
    await resetPassword({ username: name, email: mail, code: code.value.trim(), newPassword: newPassword.value })
    showToast('密码已重置，请使用新密码登录', 'success')
    await router.replace('/login')
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '密码重置失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}

onBeforeUnmount(() => {
  if (cooldownTimer) window.clearInterval(cooldownTimer)
})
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

    <div class="relative z-10 w-full max-w-[420px] rounded-3xl border border-[#E4DCCB] bg-[#FBF8F1] p-8 shadow-sm">
      <h1 class="font-display text-center text-[28px] text-[#2C2620]">找回密码</h1>
      <p class="mt-2 text-center text-sm text-[#7C746A]">通过注册邮箱验证身份，重新设置书友账号密码</p>

      <!-- 步骤指示 -->
      <div class="mt-6 flex items-center justify-center gap-2 text-[12px]">
        <span
          class="flex items-center gap-1 rounded-full px-3 py-1"
          :class="step === 1 ? 'bg-[#3C4F4E] text-[#F8F4EC]' : 'bg-[#EFE9DC] text-[#5A625F]'"
        >
          <Mail class="h-3.5 w-3.5" />
          1. 验证邮箱
        </span>
        <span class="h-px w-6 bg-[#D9D0BE]"></span>
        <span
          class="flex items-center gap-1 rounded-full px-3 py-1"
          :class="step === 2 ? 'bg-[#3C4F4E] text-[#F8F4EC]' : 'bg-[#EFE9DC] text-[#9AA29C]'"
        >
          <KeyRound class="h-3.5 w-3.5" />
          2. 设置新密码
        </span>
      </div>

      <!-- 第一步：用户名 + 注册邮箱 -->
      <form v-if="step === 1" class="mt-6 space-y-4" @submit.prevent="sendCode(false)">
        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">用户名</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <UserRound class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="username"
              type="text"
              autocomplete="username"
              placeholder="请输入要找回的书友用户名"
              class="w-full border-none bg-transparent text-sm text-[#2C2620] outline-none placeholder:text-[#B6BDB8]"
            />
          </span>
        </label>

        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">注册邮箱</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <Mail class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="email"
              type="email"
              autocomplete="email"
              placeholder="需与注册时填写的邮箱一致"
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
          :disabled="sending"
        >
          <Loader2 v-if="sending" class="h-4 w-4 animate-spin" />
          {{ sending ? '正在校验邮箱…' : '验证邮箱并获取验证码' }}
        </button>
        <p class="text-center text-[12px] leading-5 text-[#7C746A]">
          只有用户名与注册邮箱完全匹配，才会向该邮箱发送验证码；管理员账号不支持自助重置。
        </p>
      </form>

      <!-- 第二步：验证码 + 新密码 -->
      <form v-else class="mt-6 space-y-4" @submit.prevent="submitReset">
        <div class="flex items-center gap-2 rounded-xl border border-[#E4DCCB] bg-[#F8F4EC] px-3 py-2 text-[12px] text-[#5A625F]">
          <ShieldCheck class="h-4 w-4 shrink-0 text-[#4F7A5A]" />
          <span class="min-w-0 flex-1 truncate">账号 {{ username.trim() }} · 邮箱 {{ email.trim() }}</span>
          <button
            type="button"
            class="shrink-0 cursor-pointer text-[#8C5E38] underline-offset-2 hover:underline"
            @click="editIdentity"
          >
            修改
          </button>
        </div>

        <p v-if="noticeMessage" class="rounded-lg bg-[#E8F0E6] px-3 py-2 text-[13px] text-[#3F6B4B]">
          {{ noticeMessage }}
        </p>
        <div
          v-if="debugCode"
          class="rounded-lg border border-dashed border-[#C9A66B] bg-[#FBF3E2] px-3 py-2 text-[13px] text-[#7A5A22]"
        >
          本地开发验证码（未配置邮件服务时显示）：<strong class="font-mono tracking-widest">{{ debugCode }}</strong>
        </div>

        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">邮箱验证码</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <ShieldCheck class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="code"
              type="text"
              inputmode="numeric"
              maxlength="6"
              autocomplete="one-time-code"
              placeholder="请输入 6 位数字验证码"
              class="w-full border-none bg-transparent font-mono text-sm tracking-[0.2em] text-[#2C2620] outline-none placeholder:font-sans placeholder:tracking-normal placeholder:text-[#B6BDB8]"
            />
            <button
              type="button"
              class="shrink-0 cursor-pointer text-[12px] text-[#8C5E38] underline-offset-2 hover:underline disabled:cursor-not-allowed disabled:text-[#B6BDB8] disabled:no-underline"
              :disabled="sending || cooldown > 0"
              @click="sendCode(true)"
            >
              {{ sending ? '发送中…' : cooldownText }}
            </button>
          </span>
        </label>

        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">新密码</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <LockKeyhole class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="newPassword"
              type="password"
              autocomplete="new-password"
              placeholder="6~32 个字符"
              class="w-full border-none bg-transparent text-sm text-[#2C2620] outline-none placeholder:text-[#B6BDB8]"
            />
          </span>
        </label>

        <label class="block">
          <span class="mb-1.5 block text-sm text-[#3B342C]">确认新密码</span>
          <span class="flex items-center gap-2 rounded-xl border border-[#D9D0BE] bg-white px-3 py-2.5 focus-within:border-[#8C5E38]">
            <LockKeyhole class="h-4 w-4 text-[#9AA29C]" />
            <input
              v-model="confirmPassword"
              type="password"
              autocomplete="new-password"
              placeholder="请再次输入新密码"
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
          :disabled="submitting"
        >
          <Loader2 v-if="submitting" class="h-4 w-4 animate-spin" />
          {{ submitting ? '正在重置密码…' : '确认重置密码' }}
        </button>
      </form>

      <p class="mt-5 text-center text-sm text-[#7C746A]">
        想起密码了？
        <RouterLink to="/login" class="text-[#8C5E38] no-underline hover:underline">返回登录</RouterLink>
      </p>
    </div>
  </div>
</template>