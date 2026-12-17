import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 统一请求封装：自动携带 token，成功时直接返回业务数据 data，失败时给出提示
 */
const http = axios.create({
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('sw_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data?.data ?? response.data,
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || '网络异常，请稍后重试'
    if (status === 401) {
      localStorage.removeItem('sw_token')
      localStorage.removeItem('sw_user')
      if (window.location.pathname !== '/login') {
        ElMessage.warning('登录状态已失效，请重新登录')
        window.location.href = `/login?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`
      }
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(Object.assign(error, { message }))
  }
)

export const request = {
  get: <T = any>(url: string, params?: Record<string, any>) =>
    http.get(url, { params }) as unknown as Promise<T>,
  post: <T = any>(url: string, data?: any, config?: Record<string, any>) =>
    http.post(url, data, config) as unknown as Promise<T>,
  put: <T = any>(url: string, data?: any) => http.put(url, data) as unknown as Promise<T>,
  patch: <T = any>(url: string, data?: any) => http.patch(url, data) as unknown as Promise<T>,
  delete: <T = any>(url: string) => http.delete(url) as unknown as Promise<T>,
  upload: <T = any>(url: string, form: FormData) =>
    http.post(url, form, { headers: { 'Content-Type': 'multipart/form-data' } }) as unknown as Promise<T>
}

export default http
