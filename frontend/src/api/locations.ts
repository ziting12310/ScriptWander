import { LOCATIONS } from '@/data/locations'
import type { LocationPoint, MapFilters, WorkBrief } from '@/types'

export interface BBox {
  minLng: number
  minLat: number
  maxLng: number
  maxLat: number
}

/** 模拟网络延迟；接入后端后替换为 axios.get('/api/locations/map', { params }) */
const NETWORK_DELAY = 120
const sleep = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms))

function matches(p: LocationPoint, f: MapFilters): boolean {
  if (p.status !== 1) return false // 下架点位不出现在地图（PRD EX-04）
  if (f.tags.length && !p.tags.some((t) => f.tags.includes(t))) return false
  if (f.dynasties.length && !f.dynasties.includes(p.dynasty)) return false
  if (f.genres.length && !f.genres.includes(p.genre)) return false
  if (f.workId != null && !p.works.some((w) => w.id === f.workId)) return false
  return true
}

/** 视野范围 + 筛选条件拉取点位（api-spec: GET /api/locations/map） */
export async function fetchLocationsMap(box: BBox, filters: MapFilters): Promise<LocationPoint[]> {
  await sleep(NETWORK_DELAY)
  return LOCATIONS.filter(
    (p) =>
      p.latitude >= box.minLat &&
      p.latitude <= box.maxLat &&
      p.longitude >= box.minLng &&
      p.longitude <= box.maxLng &&
      matches(p, filters),
  )
}

/** 作品清单（书库筛选 / 搜索用） */
export async function fetchWorks(): Promise<WorkBrief[]> {
  await sleep(NETWORK_DELAY)
  const seen = new Map<number, WorkBrief>()
  for (const p of LOCATIONS) {
    for (const w of p.works) {
      if (!seen.has(w.id)) seen.set(w.id, w)
    }
  }
  return [...seen.values()]
}
