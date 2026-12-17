export interface WorkBrief {
  id: number
  title: string
}

/** 点位：地域对应的文学地标（对应 GLOSSARY「点位」实体，字段对齐 api-spec） */
export interface LocationPoint {
  id: number
  name: string
  latitude: number
  longitude: number
  checkinCount: number
  /** 1 用户投稿 / 2 官方点位 */
  sourceType: 1 | 2
  /** 1 上线 / 0 下架（下架点位不出现在地图） */
  status: 1 | 0
  dynasty: string
  genre: string
  tags: string[]
  works: WorkBrief[]
  /** 投稿理由：该地点与作品情节的对应关系（PRD SB-01） */
  reason: string
}

export interface MapFilters {
  tags: string[]
  dynasties: string[]
  genres: string[]
  workId?: number
}
