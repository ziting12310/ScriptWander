/**
 * 书友公开主页接口（B 档，docs/02-design/api-spec.md 十五）
 *
 * 游客可访问；带 token 时打卡返回 liked、路线返回 favorited。
 */
import { http } from '@/api/http'
import type { MyCheckin, PageResult, RouteBrief, UserMessage, UserProfile } from '@/types'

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

/** 主页留言列表（公开，时间倒序） */
export function fetchUserMessages(
  id: number,
  page = 1,
  size = 10,
): Promise<PageResult<UserMessage>> {
  return http.get<PageResult<UserMessage>>(`/users/${id}/messages`, { page, size })
}

/** 给书友留言（返回新留言 id） */
export function createUserMessage(id: number, content: string): Promise<number> {
  return http.post<number>(`/users/${id}/messages`, { content })
}

/** 删除留言（留言作者本人或留言板主人） */
export function deleteUserMessage(id: number, messageId: number): Promise<void> {
  return http.delete<void>(`/users/${id}/messages/${messageId}`)
}
