/**
 * 点位 / 标签接口（docs/02-design/api-spec.md 四、点位模块）
 */
import { http } from '@/api/http'
import type {
  Checkin,
  CheckinCreated,
  CheckinEligibility,
  CityOption,
  LocationBrief,
  LocationDetail,
  LocationMapPoint,
  MapFilters,
  PageResult,
  TagItem,
} from '@/types'

export interface BBox {
  minLng: number
  minLat: number
  maxLng: number
  maxLat: number
}

/** 视野范围 + 筛选条件拉取地图标记点，单次最多 500 个 */
export function fetchLocationsMap(
  box: BBox,
  filters: MapFilters,
  signal?: AbortSignal,
): Promise<LocationMapPoint[]> {
  return http.get<LocationMapPoint[]>(
    '/locations/map',
    {
      bbox: `${box.minLng},${box.minLat},${box.maxLng},${box.maxLat}`,
      tags: filters.tagIds.length ? filters.tagIds : undefined,
      workId: filters.workId,
      city: filters.city,
    },
    signal,
  )
}

/** 城市维度选项（城市 + 省份 + 点位数，按点位数倒序） */
export function fetchLocationCities(): Promise<CityOption[]> {
  return http.get<CityOption[]>('/locations/cities')
}

/** 点位详情（含近期打卡；下架点位返回 404） */
export function fetchLocationDetail(id: number): Promise<LocationDetail> {
  return http.get<LocationDetail>(`/locations/${id}`)
}

/** 点位打卡列表（时间倒序） */
export function fetchLocationCheckins(
  id: number,
  page = 1,
  size = 5,
): Promise<PageResult<Checkin>> {
  return http.get<PageResult<Checkin>>(`/locations/${id}/checkins`, { page, size })
}

export interface CheckinPayload {
  content?: string
  images: string[]
}

/** 提交打卡（图片 1~5 张，管理员不可打卡） */
export function createCheckin(id: number, payload: CheckinPayload): Promise<CheckinCreated> {
  return http.post<CheckinCreated>(`/locations/${id}/checkins`, payload)
}

/** 打卡前置校验：点位是否上线、是否在 100 米围栏内 */
export function fetchCheckinEligibility(id: number): Promise<CheckinEligibility> {
  return http.get<CheckinEligibility>(`/locations/${id}/checkin-eligibility`)
}

/** 点位列表（搜索浮层用） */
export function fetchLocations(params: {
  keyword?: string
  page?: number
  size?: number
}): Promise<PageResult<LocationBrief>> {
  return http.get<PageResult<LocationBrief>>('/locations', {
    keyword: params.keyword,
    page: params.page ?? 1,
    size: params.size ?? 10,
  })
}

/** 全部标签（按 category 分组：题材 / 朝代 / 体裁） */
export function fetchTags(): Promise<TagItem[]> {
  return http.get<TagItem[]>('/tags')
}
