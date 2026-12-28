/**
 * 路线接口（docs/02-design/api-spec.md 八、路线模块）
 *
 * 路线是指点位的有序编排层，不是打卡对象；完成度由后端基于打卡实时聚合。
 */
import { http } from '@/api/http'
import type {
  MyRoute,
  PageResult,
  RouteBrief,
  RouteCreated,
  RouteDetail,
  RouteDraftDetail,
  RouteProgress,
  RouteStatus,
} from '@/types'

export interface RouteListQuery {
  workId?: number
  keyword?: string
  /** official 官方 / user 书友自建 */
  sourceType?: 'official' | 'user'
  page?: number
  size?: number
}

export interface RouteStopPayload {
  locationId: number
  order: number
  note?: string
}

export interface RouteDraftPayload {
  name: string
  workId: number
  summary?: string
  stops: RouteStopPayload[]
}

/** 已发布路线列表（官方优先） */
export function fetchRoutes(query: RouteListQuery = {}): Promise<PageResult<RouteBrief>> {
  return http.get<PageResult<RouteBrief>>('/routes', {
    workId: query.workId,
    keyword: query.keyword,
    sourceType: query.sourceType,
    page: query.page ?? 1,
    size: query.size ?? 9,
  })
}

/** 路线详情（游客可访问；登录后 stops[].checked 返回本人打卡状态） */
export function fetchRouteDetail(id: number): Promise<RouteDetail> {
  return http.get<RouteDetail>(`/routes/${id}`)
}

/** 本人完成度（x / N，N 已剔除下架成员） */
export function fetchRouteProgress(id: number): Promise<RouteProgress> {
  return http.get<RouteProgress>(`/routes/${id}/progress`)
}

/** 我的路线（自建：草稿 / 待审 / 已发布 / 被拒 / 撤回） */
export function fetchMyRoutes(params: {
  status?: RouteStatus
  page?: number
  size?: number
} = {}): Promise<PageResult<MyRoute>> {
  return http.get<PageResult<MyRoute>>('/me/routes', {
    status: params.status,
    page: params.page ?? 1,
    size: params.size ?? 10,
  })
}

/** 我浏览过的路线（个人主页探访进度，按最近浏览时间倒序） */
export function fetchMyViewedRoutes(params: { page?: number; size?: number } = {}): Promise<PageResult<RouteBrief>> {
  return http.get<PageResult<RouteBrief>>('/me/routes/viewed', {
    page: params.page ?? 1,
    size: params.size ?? 6,
  })
}

/** 我的路线草稿详情（编辑页回填，含已下架成员标记） */
export function fetchRouteDraftDetail(id: number): Promise<RouteDraftDetail> {
  return http.get<RouteDraftDetail>(`/me/routes/drafts/${id}`)
}

/** 保存草稿（status=0） */
export function createRouteDraft(payload: RouteDraftPayload): Promise<RouteCreated> {
  return http.post<RouteCreated>('/me/routes/drafts', payload)
}

/** 修改草稿（仅草稿状态可改） */
export function updateRouteDraft(id: number, payload: RouteDraftPayload): Promise<void> {
  return http.put<void>(`/me/routes/drafts/${id}`, payload)
}

/** 提交发布：有效成员 ≥2 才能进入待审核 */
export function submitRouteDraft(id: number): Promise<RouteCreated> {
  return http.post<RouteCreated>(`/me/routes/drafts/${id}/submit`)
}

/** 撤回待审核路线 */
export function withdrawRouteDraft(id: number): Promise<void> {
  return http.post<void>(`/me/routes/drafts/${id}/withdraw`)
}
