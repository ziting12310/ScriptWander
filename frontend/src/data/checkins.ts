import type { LocationPoint } from '@/types'

export interface CheckinRecord {
  id: number
  username: string
  time: string
  content: string
  /** 现场图占位数量（接入后端后替换为真实图片 URL） */
  imageCount: number
}

const USERS = ['山月', '半卷', '青衫客', '听雨', '南窗', '拾字人']
const WORDS = [
  '和书里写的一样安静，站了很久才舍得走。',
  '按着书中的路线找到了这里，风物依旧。',
  '带了书来重读那一章，忽然就懂了。',
  '傍晚光线最好，拍照时想起主角也在这个时辰到过。',
]

/** 打卡记录演示数据：按点位 id 生成稳定的 3~5 条（接入后端后由 GET /api/locations/{id}/checkins 返回） */
export function mockCheckins(point: LocationPoint): CheckinRecord[] {
  const n = 3 + (point.id % 3)
  return Array.from({ length: n }, (_, i) => {
    const day = 2 + ((point.id * 3 + i * 5) % 20)
    const hour = 9 + ((point.id + i * 4) % 10)
    return {
      id: point.id * 100 + i,
      username: USERS[(point.id + i) % USERS.length],
      time: `2026-12-${String(day).padStart(2, '0')} ${String(hour).padStart(2, '0')}:${i % 2 ? '20' : '45'}`,
      content: WORDS[(point.id + i) % WORDS.length],
      imageCount: 1 + ((point.id + i) % 2),
    }
  })
}
