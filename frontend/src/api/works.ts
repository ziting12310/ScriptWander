/**
 * 作品接口（docs/02-design/api-spec.md 三、作品模块）
 */
import { http } from '@/api/http'
import type { PageResult, WorkDetail, WorkSummary } from '@/types'

export interface WorkListQuery {
  keyword?: string
  /** 体裁：小说 / 散文 / 诗歌，留空为全部 */
  genre?: string
  /** latest 最新 / hot 热门 */
  sort?: 'latest' | 'hot'
  page?: number
  size?: number
}

/** 作品列表（仅上线作品） */
export function fetchWorks(query: WorkListQuery = {}): Promise<PageResult<WorkSummary>> {
  return http.get<PageResult<WorkSummary>>('/works', {
    keyword: query.keyword,
    genre: query.genre,
    sort: query.sort,
    page: query.page ?? 1,
    size: query.size ?? 12,
  })
}

/** 作品详情（含上线点位摘要） */
export function fetchWorkDetail(id: number): Promise<WorkDetail> {
  return http.get<WorkDetail>(`/works/${id}`)
}
