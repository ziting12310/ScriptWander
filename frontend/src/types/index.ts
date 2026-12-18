/**
 * 前端领域类型：字段与 backend vo / docs/02-design/api-spec.md 对齐
 */

/** 作品摘要（点位内嵌，对应 WorkBriefVO） */
export interface WorkBrief {
  id: number
  title: string
  author?: string
}

/** 地图标记点（对应 LocationMapVO，仅含地图渲染所需字段） */
export interface LocationMapPoint {
  id: number
  name: string
  latitude: number
  longitude: number
  checkinCount: number
  /** 1 用户投稿 / 2 官方点位 */
  sourceType: 1 | 2
  tags: string[]
}

/** 点位列表项（对应 LocationBriefVO） */
export interface LocationBrief {
  id: number
  name: string
  latitude: number
  longitude: number
  coverUrl: string | null
  checkinCount: number
  /** 作品详情内嵌的点位可能不返回 works，使用时需兜底 */
  works?: WorkBrief[]
}

/** 标签（对应 TagVO） */
export interface TagItem {
  id: number
  name: string
  /** theme 题材 / dynasty 朝代 / genre 体裁 */
  category: string
}

/** 打卡人摘要（对应 CheckinUserVO） */
export interface CheckinUser {
  id: number
  username: string
  avatarUrl?: string | null
}

/** 打卡记录（对应 CheckinVO） */
export interface Checkin {
  id: number
  content: string | null
  checkinTime: string
  images: string[]
  user: CheckinUser | null
}

/** 点位详情（对应 LocationDetailVO） */
export interface LocationDetail extends LocationBrief {
  reason: string
  description: string | null
  sourceType: 1 | 2
  tags: TagItem[]
  recentCheckins: Checkin[]
}

/** 作品列表项（对应 WorkVO） */
export interface WorkSummary {
  id: number
  title: string
  author: string
  coverUrl: string | null
  summary: string | null
  locationCount: number
}

/** 作品详情（对应 WorkDetailVO） */
export interface WorkDetail extends WorkSummary {
  locations: LocationBrief[]
}

/** 统一分页响应（对应 PageResult） */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

/** 地图筛选条件：标签 ID + 所属作品 */
export interface MapFilters {
  tagIds: number[]
  workId?: number
}
