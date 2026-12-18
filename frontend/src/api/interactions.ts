/**
 * 社交互动接口：打卡点赞 / 路线收藏（均需登录，后端幂等 set 语义）
 *
 * POST = 设为已点赞/已收藏，DELETE = 取消；重复调用结果一致，前端可直接用返回值覆盖本地状态。
 */
import { http } from '@/api/http'
import type { PageResult, RouteBrief } from '@/types'

/** 打卡点赞结果（对应 LikeStateVO） */
export interface LikeState {
  liked: boolean
  likeCount: number
}

/** 路线收藏结果（对应 FavoriteStateVO） */
export interface FavoriteState {
  favorited: boolean
  favoriteCount: number
}

/** 点赞打卡 */
export function likeCheckin(id: number): Promise<LikeState> {
  return http.post<LikeState>(`/checkins/${id}/like`)
}

/** 取消点赞 */
export function unlikeCheckin(id: number): Promise<LikeState> {
  return http.delete<LikeState>(`/checkins/${id}/like`)
}

/** 收藏路线（仅已发布） */
export function favoriteRoute(id: number): Promise<FavoriteState> {
  return http.post<FavoriteState>(`/routes/${id}/favorite`)
}

/** 取消收藏路线 */
export function unfavoriteRoute(id: number): Promise<FavoriteState> {
  return http.delete<FavoriteState>(`/routes/${id}/favorite`)
}

/** 我的收藏（路线，按收藏时间倒序） */
export function fetchMyFavorites(page = 1, size = 10): Promise<PageResult<RouteBrief>> {
  return http.get<PageResult<RouteBrief>>('/me/favorites', { page, size })
}
