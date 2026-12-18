/**
 * 点位 / 标签接口（docs/02-design/api-spec.md 四、点位模块）
 */
import { http } from '@/api/http'
import type {
  Checkin,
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
    },
    signal,
  )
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
