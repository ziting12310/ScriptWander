/**
 * 城市名的拼音首字母（用于「全部筛选」窗按 A–Z 分组）
 * 只收录城市名首字；未收录的字回落到 '#' 组，新增城市时补一行即可。
 */
const INITIALS: Record<string, string> = {
  上: 'S',
  北: 'B',
  南: 'N',
  重: 'C',
  湘: 'X',
  成: 'C',
  苏: 'S',
  武: 'W',
  西: 'X',
  哈: 'H',
  昆: 'K',
  根: 'G',
  台: 'T',
  阿: 'A',
  济: 'J',
  广: 'G',
  扬: 'Y',
  杭: 'H',
  绍: 'S',
  厦: 'X',
  延: 'Y',
  新: 'X',
  黄: 'H',
  娄: 'L',
  怀: 'H',
  商: 'S',
  长: 'C',
  天: 'T',
  沈: 'S',
  大: 'D',
  青: 'Q',
  福: 'F',
  合: 'H',
  郑: 'Z',
  洛: 'L',
  开: 'K',
  银: 'Y',
  兰: 'L',
  乌: 'W',
  拉: 'L',
  贵: 'G',
}

/** 取城市名的拼音首字母；兼容「湘西」「阿勒泰」这类多字地名 */
export function cityInitial(name: string): string {
  for (const ch of name) {
    const hit = INITIALS[ch]
    if (hit) return hit
  }
  return '#'
}

/** A–Z 分组后的城市，组间按字母升序，'#' 置尾 */
export function groupByInitial<T extends { city: string }>(
  list: T[],
): { letter: string; items: T[] }[] {
  const map = new Map<string, T[]>()
  for (const item of list) {
    const letter = cityInitial(item.city)
    const bucket = map.get(letter)
    if (bucket) bucket.push(item)
    else map.set(letter, [item])
  }
  return Array.from(map, ([letter, items]) => ({
    letter,
    items: items.slice().sort((a, b) => a.city.localeCompare(b.city, 'zh-Hans-CN')),
  })).sort((a, b) => {
    if (a.letter === '#') return 1
    if (b.letter === '#') return -1
    return a.letter < b.letter ? -1 : 1
  })
}
