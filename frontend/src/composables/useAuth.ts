/**
 * 登录态的组件侧入口：直接读取 Pinia store，保持既有调用方式
 */
import { storeToRefs } from 'pinia'
import { useAuthStore } from '@/stores/auth'

export function useAuth() {
  const store = useAuthStore()
  const { user, token, restoring, isGuest, isLoggedIn, isAdmin, displayName } = storeToRefs(store)

  return {
    user,
    token,
    restoring,
    isGuest,
    isLoggedIn,
    isAdmin,
    displayName,
    login: store.login,
    register: store.register,
    logout: store.logout,
    restore: store.restore,
  }
}
