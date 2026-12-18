/**
 * 统一请求层（对接后端 context-path `/api`）
 *
 * 约定见 docs/02-design/api-spec.md 1.2 / 1.3：
 *  - 响应信封恒为 { code, message, data }，code === 0 视为成功；
 *  - token 以 `Authorization: Bearer <token>` 传递；
 *  - 401 / code 2001 时清除本地会话，并交由上层跳转登录。
 */
export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

export class ApiError extends Error {
  /** 业务码（见 ResultCode）；网络异常时为 -1 */
  readonly code: number
  /** HTTP 状态码；网络异常时为 0 */
  readonly status: number
  /** 错误附带数据，如重复投稿返回的 similar 列表 */
  readonly data: unknown

  constructor(message: string, code: number, status: number, data: unknown = null) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.status = status
    this.data = data
  }
}

const BASE_URL = '/api'
const TOKEN_KEY = 'scriptwander_token'

export function getToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

export function setToken(token: string | null): void {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    /* 隐私模式下 localStorage 不可用，忽略即可 */
  }
}

/** 登录失效回调：由 main.ts 注入路由跳转，避免请求层直接依赖 router */
let unauthorizedHandler: (() => void) | null = null

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler
}

export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export interface RequestOptions {
  method?: HttpMethod
  query?: Record<string, unknown>
  body?: unknown
  formData?: FormData
  headers?: Record<string, string>
  signal?: AbortSignal
}

function buildUrl(path: string, query?: Record<string, unknown>): string {
  const url = path.startsWith('http') ? path : `${BASE_URL}${path.startsWith('/') ? path : `/${path}`}`
  if (!query) return url

  const params = new URLSearchParams()
  Object.entries(query).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return
    if (Array.isArray(value)) {
      if (value.length) params.set(key, value.join(','))
      return
    }
    params.set(key, String(value))
  })

  const queryString = params.toString()
  return queryString ? `${url}?${queryString}` : url
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', query, body, formData, headers = {}, signal } = options

  const finalHeaders: Record<string, string> = { Accept: 'application/json', ...headers }
  const token = getToken()
  if (token) finalHeaders.Authorization = `Bearer ${token}`

  let payload: BodyInit | undefined
  if (formData) {
    payload = formData
  } else if (body !== undefined) {
    finalHeaders['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }

  let response: Response
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      headers: finalHeaders,
      body: payload,
      signal,
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new ApiError('网络连接失败，请检查网络后重试', -1, 0)
  }

  // 204 / 空响应体（如退出登录）
  if (response.status === 204) return undefined as T

  const text = await response.text()
  let envelope: ApiEnvelope<T> | null = null
  if (text) {
    try {
      envelope = JSON.parse(text) as ApiEnvelope<T>
    } catch {
      envelope = null
    }
  }

  if (response.status === 401 || envelope?.code === 2001) {
    setToken(null)
    unauthorizedHandler?.()
    throw new ApiError(
      envelope?.message ?? '登录已失效，请重新登录',
      envelope?.code ?? 2001,
      response.status,
      envelope?.data,
    )
  }

  if (!response.ok || !envelope || envelope.code !== 0) {
    throw new ApiError(
      envelope?.message ?? `请求失败（HTTP ${response.status}）`,
      envelope?.code ?? -1,
      response.status,
      envelope?.data,
    )
  }

  return envelope.data
}

export const http = {
  get: <T>(path: string, query?: Record<string, unknown>, signal?: AbortSignal) =>
    request<T>(path, { query, signal }),
  post: <T>(path: string, body?: unknown, headers?: Record<string, string>) =>
    request<T>(path, { method: 'POST', body, headers }),
  put: <T>(path: string, body?: unknown) => request<T>(path, { method: 'PUT', body }),
  patch: <T>(path: string, body?: unknown) => request<T>(path, { method: 'PATCH', body }),
  delete: <T = void>(path: string) => request<T>(path, { method: 'DELETE' }),
  upload: <T>(path: string, formData: FormData) => request<T>(path, { method: 'POST', formData }),
}
