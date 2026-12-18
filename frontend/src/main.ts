import { createApp } from 'vue'
import { createPinia } from 'pinia'
import './index.css'
import App from './App.vue'
import router from '@/router'
import { useAuthStore } from '@/stores/auth'
import { setUnauthorizedHandler } from '@/api/http'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

const auth = useAuthStore(pinia)

// 任意请求返回 401 时清空本地会话，并把当前受限页面导回登录页
setUnauthorizedHandler(() => {
  auth.clearSession()
  const current = router.currentRoute.value
  if (current.meta.requiresAuth || current.meta.requiresAdmin) {
    void router.replace({
      path: current.meta.requiresAdmin ? '/admin/login' : '/login',
      query: { redirect: current.fullPath },
    })
  }
})

// 先还原登录态再挂载，避免刷新后管理员被守卫误判为游客
void auth.restore().finally(() => {
  app.use(router)
  app.mount('#app')
})
