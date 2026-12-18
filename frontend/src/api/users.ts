/**
 * 书友公开主页接口（B 档，docs/02-design/api-spec.md 十五）
 *
 * 游客可访问；带 token 时打卡返回 liked、路线返回 favorited。
 */
import { http } from '@/api/http'
import type { MyCheckin, PageResult, RouteBrief, UserProfile } from '@/types'

/** 公开资料卡（打卡数 / 收赞数 / 收藏数 / 自建路线数） */
export function fetchUserProfile(id: number): Promise<UserProfile> {
  return http.get<UserProfile>(`/users/${id}`)
}

/** 该用户的公开打卡列表 */
export function fetchUserCheckins(
  id: number,
  page = 1,
  size = 8,
): Promise<PageResult<MyCheckin>> {
  return http.get<PageResult<MyCheckin>>(`/users/${id}/checkins`, { page, size })
}

/** 该用户已发布的自建路线 */
export function fetchUserRoutes(id: number, page = 1, size = 6): Promise<PageResult<RouteBrief>> {
  return http.get<PageResult<RouteBrief>>(`/users/${id}/routes`, { page, size })
}

/** 该用户收藏的路线 */
export function fetchUserFavorites(
  id: number,
  page = 1,
  size = 6,
): Promise<PageResult<RouteBrief>> {
  return http.get<PageResult<RouteBrief>>(`/users/${id}/favorites`, { page, size })
}
