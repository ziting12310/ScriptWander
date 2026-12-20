/**
 * 管理后台接口（docs/02-design/api-spec.md 六 / 八.3 / 九 / 十）
 *
 * 仅管理员可访问；作品、点位管理为课程实现补充的 additive 接口。
 */
import { http } from '@/api/http'
import type {
  AdminCheckin,
  AdminLocation,
  AdminRouteBrief,
  AdminRouteDetail,
  AdminStatsOverview,
  AdminSubmission,
  AdminSubmissionDetail,
  AdminUser,
  AdminWork,
  BatchReviewResult,
  CheckinTrendPoint,
  PageResult,
  RouteCreated,
  RouteStatus,
  SubmissionStatus,
} from '@/types'
import type { RouteStopPayload } from '@/api/routes'

/* ── 作品管理 ─────────────────────────────────────────── */

export interface AdminWorkQuery {
  keyword?: string
  status?: 0 | 1
  page?: number
  size?: number
}

export interface AdminWorkPayload {
  title: string
  author: string
  coverUrl?: string | null
  summary?: string | null
}

/** 作品列表（含下架） */
export function fetchAdminWorks(query: AdminWorkQuery = {}): Promise<PageResult<AdminWork>> {
  return http.get<PageResult<AdminWork>>('/admin/works', {
    keyword: query.keyword,
    status: query.status,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

/** 新建作品，返回作品 ID */
export function createAdminWork(payload: AdminWorkPayload): Promise<number> {
  return http.post<number>('/admin/works', payload)
}

export function updateAdminWork(id: number, payload: AdminWorkPayload): Promise<void> {
  return http.put<void>(`/admin/works/${id}`, payload)
}

/** 作品上架 / 下架 */
export function updateAdminWorkStatus(id: number, status: 0 | 1): Promise<void> {
  return http.patch<void>(`/admin/works/${id}/status`, { status })
}

/* ── 点位管理 ─────────────────────────────────────────── */

export interface AdminLocationQuery {
  keyword?: string
  status?: 0 | 1
  workId?: number
  page?: number
  size?: number
}

export interface AdminLocationPayload {
  name: string
  latitude: number
  longitude: number
  reason: string
  description?: string | null
  coverUrl?: string | null
}

/** 点位列表（含下架） */
export function fetchAdminLocations(
  query: AdminLocationQuery = {},
): Promise<PageResult<AdminLocation>> {
  return http.get<PageResult<AdminLocation>>('/admin/locations', {
    keyword: query.keyword,
    status: query.status,
    workId: query.workId,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

export function updateAdminLocation(id: number, payload: AdminLocationPayload): Promise<void> {
  return http.put<void>(`/admin/locations/${id}`, payload)
}

/** 点位上架 / 下架 */
export function updateAdminLocationStatus(id: number, status: 0 | 1): Promise<void> {
  return http.patch<void>(`/admin/locations/${id}/status`, { status })
}

/** 标记官方（2）/ 取消官方（1） */
export function updateAdminLocationSource(id: number, sourceType: 1 | 2): Promise<void> {
  return http.patch<void>(`/admin/locations/${id}/source-type`, { sourceType })
}

/* ── 投稿审核 ─────────────────────────────────────────── */

export interface AdminSubmissionQuery {
  status?: SubmissionStatus
  workId?: number
  keyword?: string
  page?: number
  size?: number
}

export function fetchAdminSubmissions(
  query: AdminSubmissionQuery = {},
): Promise<PageResult<AdminSubmission>> {
  return http.get<PageResult<AdminSubmission>>('/admin/submissions', {
    status: query.status ?? 0,
    workId: query.workId,
    keyword: query.keyword,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

export function fetchAdminSubmission(id: number): Promise<AdminSubmissionDetail> {
  return http.get<AdminSubmissionDetail>(`/admin/submissions/${id}`)
}

/** 审核通过：返回生成的点位 ID */
export function approveAdminSubmission(id: number, comment?: string): Promise<{ locationId: number }> {
  return http.post<{ locationId: number }>(`/admin/submissions/${id}/approve`, { comment })
}

/** 审核拒绝：意见必填 */
export function rejectAdminSubmission(id: number, comment: string): Promise<void> {
  return http.post<void>(`/admin/submissions/${id}/reject`, { comment })
}

export interface BatchReviewPayload {
  ids: number[]
  action: 'approve' | 'reject'
  comment?: string
}

export function batchReviewAdminSubmissions(payload: BatchReviewPayload): Promise<BatchReviewResult> {
  return http.post<BatchReviewResult>('/admin/submissions/batch-review', payload)
}

/* ── 用户管理 ─────────────────────────────────────────── */

export interface AdminUserQuery {
  keyword?: string
  status?: 0 | 1
  page?: number
  size?: number
}

export function fetchAdminUsers(query: AdminUserQuery = {}): Promise<PageResult<AdminUser>> {
  return http.get<PageResult<AdminUser>>('/admin/users', {
    keyword: query.keyword,
    status: query.status,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

/** 封禁（0）/ 解禁（1） */
export function updateAdminUserStatus(id: number, status: 0 | 1): Promise<void> {
  return http.patch<void>(`/admin/users/${id}/status`, { status })
}

/* ── 打卡管理 ─────────────────────────────────────────── */

export interface AdminCheckinQuery {
  keyword?: string
  status?: 0 | 1
  locationId?: number
  page?: number
  size?: number
}

/** 打卡列表（含已隐藏） */
export function fetchAdminCheckins(
  query: AdminCheckinQuery = {},
): Promise<PageResult<AdminCheckin>> {
  return http.get<PageResult<AdminCheckin>>('/admin/checkins', {
    keyword: query.keyword,
    status: query.status,
    locationId: query.locationId,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

/** 隐藏（0）/ 恢复（1）打卡 */
export function updateAdminCheckinStatus(id: number, status: 0 | 1): Promise<void> {
  return http.patch<void>(`/admin/checkins/${id}/status`, { status })
}

/* ── 路线管理与审核 ───────────────────────────────────── */

export interface AdminRouteQuery {
  keyword?: string
  status?: RouteStatus
  page?: number
  size?: number
}

export interface OfficialRoutePayload {
  name: string
  workId: number
  summary?: string | null
  coverUrl?: string | null
  stops: RouteStopPayload[]
}

/** 官方路线列表（含下架） */
export function fetchAdminRoutes(query: AdminRouteQuery = {}): Promise<PageResult<AdminRouteBrief>> {
  return http.get<PageResult<AdminRouteBrief>>('/admin/routes', {
    keyword: query.keyword,
    status: query.status,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

/** 路线详情（编辑官方路线 / 查看待审自建路线时回填成员） */
export function fetchAdminRouteDetail(id: number): Promise<AdminRouteDetail> {
  return http.get<AdminRouteDetail>(`/admin/routes/${id}`)
}

export function createOfficialRoute(payload: OfficialRoutePayload): Promise<RouteCreated> {
  return http.post<RouteCreated>('/admin/routes', payload)
}

export function updateOfficialRoute(id: number, payload: OfficialRoutePayload): Promise<void> {
  return http.put<void>(`/admin/routes/${id}`, payload)
}

/** 官方路线发布（2）/ 下架（5） */
export function updateOfficialRouteStatus(id: number, status: 2 | 5): Promise<void> {
  return http.patch<void>(`/admin/routes/${id}/status`, { status })
}

/** 待审自建路线队列 */
export function fetchPendingRoutes(
  page = 1,
  size = 10,
): Promise<PageResult<AdminRouteBrief>> {
  return http.get<PageResult<AdminRouteBrief>>('/admin/routes/pending', { page, size })
}

export function approvePendingRoute(id: number, comment?: string): Promise<void> {
  return http.post<void>(`/admin/routes/${id}/approve`, { comment })
}

/** 拒绝自建路线：意见必填 */
export function rejectPendingRoute(id: number, comment: string): Promise<void> {
  return http.post<void>(`/admin/routes/${id}/reject`, { comment })
}

/* ── 统计 ─────────────────────────────────────────────── */

export function fetchAdminOverview(): Promise<AdminStatsOverview> {
  return http.get<AdminStatsOverview>('/admin/stats/overview')
}

export function fetchAdminCheckinTrend(months = 6): Promise<CheckinTrendPoint[]> {
  return http.get<CheckinTrendPoint[]>('/admin/stats/checkins/trend', { months })
}
