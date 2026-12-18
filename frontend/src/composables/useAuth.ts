import { computed, ref } from 'vue'

export interface DemoUser {
  username: string
  role: 'READER' | 'ADMIN'
}

/** 演示用会话（模块级单例）：接入 Spring Security + JWT 后替换为真实登录态 */
const user = ref<DemoUser | null>(null)

export function useAuth() {
  const isGuest = computed(() => user.value === null)

  function login(u?: Partial<DemoUser>) {
    user.value = { username: u?.username ?? '书友·demo', role: u?.role ?? 'READER' }
  }

  function logout() {
    user.value = null
  }

  return { user, isGuest, login, logout }
}
