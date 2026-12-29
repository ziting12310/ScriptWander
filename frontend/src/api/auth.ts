/**
 * 认证接口（docs/02-design/api-spec.md 二、认证模块）
 */
import { http } from '@/api/http'

export type UserRole = 'READER' | 'ADMIN'

export interface AuthUser {
  id: number
  username: string
  email: string
  avatarUrl?: string | null
  role: UserRole
}

export interface LoginResult {
  token: string
  user: AuthUser
}

export interface LoginPayload {
  username: string
  password: string
}

export interface RegisterPayload {
  username: string
  password: string
  email: string
}

export interface PasswordResetCodePayload {
  username: string
  email: string
}

export interface PasswordResetCodeResult {
  expiresInSeconds: number
  cooldownSeconds: number
  /** 仅本地开发且未配置 SMTP 时返回，用于页面提示验证码 */
  debugCode?: string
}

export interface PasswordResetConfirmPayload {
  username: string
  email: string
  code: string
  newPassword: string
}

export function login(payload: LoginPayload): Promise<LoginResult> {
  return http.post<LoginResult>('/auth/login', payload)
}

export function sendPasswordResetCode(payload: PasswordResetCodePayload): Promise<PasswordResetCodeResult> {
  return http.post<PasswordResetCodeResult>('/auth/password-reset/send-code', payload)
}

export function resetPassword(payload: PasswordResetConfirmPayload): Promise<void> {
  return http.post<void>('/auth/password-reset/confirm', payload)
}

export function register(payload: RegisterPayload): Promise<number> {
  return http.post<number>('/auth/register', payload)
}

export function fetchMe(): Promise<AuthUser> {
  return http.get<AuthUser>('/auth/me')
}

export function logout(): Promise<void> {
  return http.post<void>('/auth/logout')
}
