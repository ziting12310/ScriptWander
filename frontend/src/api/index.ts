import http, { request } from './http'

export interface PageData<T = any> {
  list: T[]
  total: number
  page: number
  size: number
}

export interface RouteStopPayload {
  locationId: number
  order?: number
  note?: string
}

export interface RoutePayload {
  name: string
  workId: number
  summary?: string
  coverUrl?: string
  stops: RouteStopPayload[]
}

export const authApi = {
  login: (username: string, password: string) =>
    request.post<{ token: string; user: any }>('/api/auth/login', { username, password }),
  register: (username: string, password: string, email: string) =>
    request.post<{ userId: number }>('/api/auth/register', { username, password, email }),
  me: () => request.get<any>('/api/auth/me'),
  logout: () => request.post('/api/auth/logout')
}

export const workApi = {
  page: (params: Record<string, any>) => request.get<PageData>('/api/works', params),
  hot: (limit = 6) => request.get<any[]>('/api/works/hot', { limit }),
  detail: (id: number) => request.get<any>(`/api/works/${id}`),
  adminPage: (params: Record<string, any>) => request.get<PageData>('/api/admin/works', params),
  create: (data: any) => request.post<{ id: number }>('/api/admin/works', data),
  update: (id: number, data: any) => request.put(`/api/admin/works/${id}`, data),
  changeStatus: (id: number, status: number) => request.patch(`/api/admin/works/${id}/status`, { status })
}

export const locationApi = {
  page: (params: Record<string, any>) => request.get<PageData>('/api/locations', params),
  map: (params: Record<string, any>) => request.get<any[]>('/api/locations/map', params),
  hot: (limit = 6) => request.get<any[]>('/api/locations/hot', { limit }),
  detail: (id: number) => request.get<any>(`/api/locations/${id}`),
  checkins: (id: number, params: Record<string, any>) =>
    request.get<PageData>(`/api/locations/${id}/checkins`, params),
  checkin: (id: number, data: { content?: string; images: string[] }) =>
    request.post(`/api/locations/${id}/checkins`, data),
  eligibility: (id: number, params?: Record<string, any>) =>
    request.get<any>(`/api/locations/${id}/checkin-eligibility`, params),
  adminPage: (params: Record<string, any>) => request.get<PageData>('/api/admin/locations', params),
  update: (id: number, data: any) => request.put(`/api/admin/locations/${id}`, data),
  changeStatus: (id: number, status: number) =>
    request.patch(`/api/admin/locations/${id}/status`, { status }),
  markOfficial: (id: number) => request.patch(`/api/admin/locations/${id}/official`)
}

export const submissionApi = {
  create: (data: any, idempotencyKey: string) =>
    request.post('/api/submissions', data, { headers: { 'X-Idempotency-Key': idempotencyKey } }),
  mine: (params: Record<string, any>) => request.get<PageData>('/api/submissions/mine', params),
  detail: (id: number) => request.get<any>(`/api/submissions/${id}`),
  withdraw: (id: number) => request.post(`/api/submissions/${id}/withdraw`),
  similar: (id: number) => request.get<any[]>(`/api/submissions/${id}/similar`)
}

export const reviewApi = {
  submissions: (params: Record<string, any>) => request.get<PageData>('/api/admin/submissions', params),
  submissionDetail: (id: number) => request.get<any>(`/api/admin/submissions/${id}`),
  approve: (id: number, comment?: string) =>
    request.post<{ locationId: number }>(`/api/admin/submissions/${id}/approve`, { comment }),
  reject: (id: number, comment: string) =>
    request.post(`/api/admin/submissions/${id}/reject`, { comment }),
  batch: (ids: number[], action: string, comment?: string) =>
    request.post<{ successCount: number; failIds: number[] }>('/api/admin/submissions/batch-review', {
      ids,
      action,
      comment
    }),
  pendingRoutes: (params: Record<string, any>) => request.get<PageData>('/api/admin/routes/pending', params),
  approveRoute: (id: number, comment?: string) =>
    request.post(`/api/admin/routes/${id}/approve`, { comment }),
  rejectRoute: (id: number, comment: string) =>
    request.post(`/api/admin/routes/${id}/reject`, { comment })
}

export const checkinApi = {
  mine: (params: Record<string, any>) => request.get<PageData>('/api/me/checkins', params),
  remove: (id: number) => request.delete(`/api/me/checkins/${id}`),
  stats: () =>
    request.get<{
      submissionTotal: number
      submissionApproved: number
      checkinTotal: number
      workCount: number
    }>('/api/me/stats')
}

export const routeApi = {
  page: (params: Record<string, any>) => request.get<PageData>('/api/routes', params),
  detail: (id: number) => request.get<any>(`/api/routes/${id}`),
  progress: (id: number) =>
    request.get<{ routeId: number; completed: number; total: number; doneLocationIds: number[] }>(
      `/api/routes/${id}/progress`
    ),
  mine: (params: Record<string, any>) => request.get<PageData>('/api/me/routes', params),
  createDraft: (data: RoutePayload) => request.post<{ id: number; status: number }>('/api/me/routes/drafts', data),
  updateDraft: (id: number, data: RoutePayload) => request.put(`/api/me/routes/drafts/${id}`, data),
  submitDraft: (id: number) => request.post<{ id: number; status: number }>(`/api/me/routes/drafts/${id}/submit`),
  withdrawDraft: (id: number) => request.post(`/api/me/routes/drafts/${id}/withdraw`),
  adminPage: (params: Record<string, any>) => request.get<PageData>('/api/admin/routes', params),
  adminCreate: (data: RoutePayload) => request.post<{ id: number }>('/api/admin/routes', data),
  adminUpdate: (id: number, data: RoutePayload) => request.put(`/api/admin/routes/${id}`, data),
  adminChangeStatus: (id: number, status: number) =>
    request.patch(`/api/admin/routes/${id}/status`, { status })
}

export const userApi = {
  page: (params: Record<string, any>) => request.get<PageData>('/api/admin/users', params),
  changeStatus: (id: number, status: number) =>
    request.patch(`/api/admin/users/${id}/status`, { status }),
  records: (id: number, params: Record<string, any>) =>
    request.get<PageData>(`/api/admin/users/${id}/records`, params)
}

export const statsApi = {
  overview: () => request.get<any>('/api/admin/stats/overview'),
  trend: (months = 6) => request.get<any[]>('/api/admin/stats/checkins/trend', { months })
}

export const fileApi = {
  upload: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request.upload<{ url: string; name: string; size: number }>('/api/files/images', form)
  }
}

export { http }
