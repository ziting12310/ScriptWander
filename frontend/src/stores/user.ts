import { defineStore } from 'pinia'
import { authApi } from '@/api'

export interface UserInfo {
  id: number
  username: string
  email: string
  avatarUrl?: string | null
  role: string
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('sw_token') || '',
    profile: JSON.parse(localStorage.getItem('sw_user') || 'null') as UserInfo | null
  }),
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => state.profile?.role === 'ADMIN'
  },
  actions: {
    setAuth(token: string, user: UserInfo) {
      this.token = token
      this.profile = user
      localStorage.setItem('sw_token', token)
      localStorage.setItem('sw_user', JSON.stringify(user))
    },
    async login(username: string, password: string) {
      const data = await authApi.login(username, password)
      this.setAuth(data.token, data.user)
    },
    async refresh() {
      if (!this.token) return
      const me = await authApi.me()
      this.profile = me as UserInfo
      localStorage.setItem('sw_user', JSON.stringify(me))
    },
    logout() {
      this.token = ''
      this.profile = null
      localStorage.removeItem('sw_token')
      localStorage.removeItem('sw_user')
    }
  }
})
