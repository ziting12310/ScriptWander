/**
 * 登录态（Pinia）：token 持久化到 localStorage，刷新后用 /auth/me 还原用户信息
 */
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import type { AuthUser, LoginPayload, LoginResult, RegisterPayload } from '@/api/auth'
import { getToken, setToken } from '@/api/http'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(getToken())
  const user = ref<AuthUser | null>(null)
  const restoring = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))
  const isGuest = computed(() => !isLoggedIn.value)
  const isAdmin = computed(() => user.value?.role === 'ADMIN')
  const displayName = computed(() => user.value?.username ?? '书友')

  function applySession(nextToken: string, nextUser: AuthUser): void {
    token.value = nextToken
    setToken(nextToken)
    user.value = nextUser
  }

  function clearSession(): void {
    token.value = null
    setToken(null)
    user.value = null
  }

  async function login(payload: LoginPayload): Promise<LoginResult> {
    const result = await authApi.login(payload)
    applySession(result.token, result.user)
    return result
  }

  function register(payload: RegisterPayload): Promise<number> {
    return authApi.register(payload)
  }

  /** 刷新页面后用本地 token 还原用户；token 失效则清空会话 */
  async function restore(): Promise<void> {
    if (!token.value) return
    restoring.value = true
    try {
      user.value = await authApi.fetchMe()
    } catch {
      clearSession()
    } finally {
      restoring.value = false
    }
  }

  async function logout(): Promise<void> {
    try {
      if (token.value) await authApi.logout()
    } catch {
      /* 退出接口失败不影响本地登出 */
    } finally {
      clearSession()
    }
  }

  return {
    token,
    user,
    restoring,
    isLoggedIn,
    isGuest,
    isAdmin,
    displayName,
    login,
    register,
    restore,
    logout,
    clearSession,
  }
})
