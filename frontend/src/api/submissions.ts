/**
 * 投稿接口（docs/02-design/api-spec.md 五、投稿模块）
 *
 * 提交需携带 X-Idempotency-Key（前端每次表单生成 UUID）；
 * 疑似重复点位返回 422 / code 3001，data.similar 为相似点位列表。
 */
import { http } from '@/api/http'
import type {
  PageResult,
  SimilarPoint,
  SubmissionBrief,
  SubmissionCreated,
  SubmissionDetail,
  SubmissionStatus,
} from '@/types'

export interface SubmitPayload {
  workId: number
  name: string
  latitude: number
  longitude: number
  reason: string
  description?: string
  images: string[]
  /** 疑似重复确认后置为 true，后端跳过重复校验 */
  confirmDuplicate?: boolean
}

export interface MySubmissionQuery {
  status?: SubmissionStatus
  page?: number
  size?: number
}

/** 提交投稿（幂等键由调用方生成，重试时复用同一个） */
export function createSubmission(
  payload: SubmitPayload,
  idempotencyKey: string,
): Promise<SubmissionCreated> {
  return http.post<SubmissionCreated>('/submissions', payload, {
    'X-Idempotency-Key': idempotencyKey,
  })
}

/** 我的投稿（按提交时间倒序） */
export function fetchMySubmissions(query: MySubmissionQuery = {}): Promise<PageResult<SubmissionBrief>> {
  return http.get<PageResult<SubmissionBrief>>('/submissions/mine', {
    status: query.status,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

/** 我的投稿详情 */
export function fetchSubmissionDetail(id: number): Promise<SubmissionDetail> {
  return http.get<SubmissionDetail>(`/submissions/${id}`)
}

/** 撤回投稿（仅待审核可用） */
export function withdrawSubmission(id: number): Promise<void> {
  return http.post<void>(`/submissions/${id}/withdraw`)
}

/** 按坐标 / 名称查询疑似重复点位（提交前的可选预检） */
export function fetchSimilarPoints(params: {
  latitude: number
  longitude: number
  name?: string
}): Promise<SimilarPoint[]> {
  return http.get<SimilarPoint[]>('/submissions/similar', {
    latitude: params.latitude,
    longitude: params.longitude,
    name: params.name,
  })
}
