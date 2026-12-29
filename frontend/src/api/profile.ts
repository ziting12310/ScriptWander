/**
 * 个人中心接口（docs/02-design/api-spec.md 二、七）
 */
import { http } from '@/api/http'
import type { MyCheckin, PageResult, UserStats } from '@/types'

export interface ProfileInfo {
  id: number
  username: string
  email: string | null
  avatarUrl: string | null
  role: 'READER' | 'ADMIN'
  /** 注册时间（yyyy-MM-dd HH:mm:ss），后端未返回时按缺失处理 */
  createdAt?: string | null
}

/** 个人中心基本信息 */
export function fetchProfile(): Promise<ProfileInfo> {
  return http.get<ProfileInfo>('/me')
}

/** 我的打卡（时间倒序，含点位名称与作品名） */
export function fetchMyCheckins(page = 1, size = 10): Promise<PageResult<MyCheckin>> {
  return http.get<PageResult<MyCheckin>>('/me/checkins', { page, size })
}

/** 删除我的打卡记录 */
export function deleteMyCheckin(id: number): Promise<void> {
  return http.delete(`/me/checkins/${id}`)
}

/** 个人活跃度统计 */
export function fetchUserStats(): Promise<UserStats> {
  return http.get<UserStats>('/me/stats')
}

/** 资料更新入参（后端 ProfileUpdateRequest） */
export interface ProfileUpdatePayload {
  username: string
  email?: string | null
  avatarUrl?: string | null
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

/** 修改密码（需提供旧密码） */
export function changePassword(payload: ChangePasswordPayload): Promise<void> {
  return http.put<void>('/me/password', payload)
}

/** 更新个人资料（用户名 / 邮箱 / 头像） */
export function updateProfile(payload: ProfileUpdatePayload): Promise<ProfileInfo> {
  return http.put<ProfileInfo>('/me', payload)
}
