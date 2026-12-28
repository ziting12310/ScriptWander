/**
 * 地点检索（地理编码）· 供投稿页「按名称定位」使用
 *
 * 数据源为 Photon（https://photon.komoot.io，底库 OpenStreetMap），公开接口、无需密钥，
 * 返回坐标即 WGS84，与点位入库坐标系一致，不需要再做 GCJ-02 反算。
 * 若后续换成高德 / 天地图等商用服务，只需替换 searchPlaces 的实现，上层不用改。
 *
 * 检索策略（模糊搜索）：
 *   1. 原词直查：Photon 自带拼写容错，「人民公圆」也能命中「人民公园」；
 *   2. 原词没有强相关结果时自动降级：
 *      - 城市 + 地名切分：「成都人民公园」→「成都 人民公园」
 *      - 只留结尾中心词：「成都人民公园」→「人民公园」
 *      - 漏字容错：去掉首字 / 尾字
 *   3. 合并结果按「名称相似度 + 城市匹配」排序。
 *
 * 全部地点只用中文表示：拼音 / 英文名称直接丢弃，中英并列的只留中文部分。
 */

/** 一条候选地点 */
export interface GeoPlace {
  /** osm_type + osm_id，用于列表 key 与去重 */
  id: string
  /** 中文地点名称，可直接作为点位名称 */
  name: string
  /** 省级（如「河北省」） */
  province: string
  /** 市级（如「石家庄市」） */
  city: string
  /** 街道 / 乡镇（如「中山街道」） */
  street: string
  /** 道路名（如「中山西路」），可能为空 */
  road: string
  /** 拼好的地址，用于列表副标题；没有行政区划信息时退回社区名或「北纬 x° · 东经 y°」 */
  address: string
  latitude: number
  longitude: number
}

/** 一次检索的结果 */
export interface PlaceSearchResult {
  places: GeoPlace[]
  /** 是否走了模糊匹配（原词没搜到，换了检索词） */
  fuzzy: boolean
  /** 实际使用并命中的检索词；fuzzy 为 true 时与用户输入不同 */
  usedKeyword: string
}

/** Photon 返回结构里用得到的字段 */
interface PhotonFeature {
  properties?: {
    osm_type?: string
    osm_id?: number
    name?: string
    street?: string
    housenumber?: string
    city?: string
    county?: string
    district?: string
    locality?: string
    state?: string
    countrycode?: string
  }
  geometry?: {
    coordinates?: number[]
  }
}

interface PhotonResponse {
  features?: PhotonFeature[]
}

const ENDPOINT = 'https://photon.komoot.io/api/'

/**
 * 中国范围 bbox（minLon, minLat, maxLon, maxLat）
 * 同名地点（如「人民公园」）遍布全国，限定范围后结果更贴近国内搜索习惯
 */
const CHINA_BBOX = '73.5,18.0,135.0,53.6'

/** 单次返回条数；Photon 上限 50，取 30 兼顾筛选余量与响应速度 */
const RESULT_LIMIT = 30

/** 名称相似度达到这个分数，就认为已经搜到了想要的地点，不再触发模糊降级 */
const STRONG_SCORE = 70

/** 一次检索最多追加的模糊查询次数（加上原词直查共 4 次） */
const MAX_FUZZY_ATTEMPTS = 3

/** 常用汉字区间：判断一个名称是否是中文 */
const CJK = /[\u3400-\u4DBF\u4E00-\u9FFF]/

/**
 * 其他语种文字区间：西里尔、阿拉伯（维吾尔）、天城文、藏文、缅甸文、高棉文、蒙古文等
 * OSM 里民族地区的地名常写成并列形式，「西藏自治区 བོད་རང་སྐྱོང་ལྗོངས།」这类要整段丢掉
 */
const PARALLEL_SCRIPT = /[\u0400-\u04FF\u0600-\u06FF\u0900-\u097F\u0F00-\u0FFF\u1000-\u109F\u1780-\u17FF\u1800-\u18AF]/

/** 纯拉丁字母词（可带撇号、点、连字符），即拼音或英文单词 */
const LATIN_WORD = /^[A-Za-z\u00C0-\u024F’'.\-]+$/

/** 全角字符转半角 */
function toHalfWidth(value: string): string {
  return value.replace(/[\uFF01-\uFF5E]/g, (ch) => String.fromCharCode(ch.charCodeAt(0) - 0xfee0))
}

/** 去掉并列的其他语种片段，中文与「K11 购物中心」这类通用写法原样保留 */
function stripParallelScript(value: string | undefined): string {
  if (!value) return ''
  return value
    .trim()
    .split(/\s+/)
    .filter((token) => !PARALLEL_SCRIPT.test(token))
    .join(' ')
    .trim()
}

/**
 * 以中文表示的地名：去掉拼音、英文等纯拉丁词以及非中文的括号补充，
 * 只剩中文（可带「K11」这类数字编号）；清洗后没有汉字则视为无效返回空串。
 */
function chineseName(value: string | undefined): string {
  const text = stripParallelScript(value)
  if (!text) return ''
  // 括号里的补充说明：含汉字保留（如「人民公园（东门）」），否则去掉（如「人民公园(Renmin Park)」）
  const withoutForeignParen = text.replace(/[（(][^）)]*[）)]/g, (segment) => (CJK.test(segment) ? segment : ' '))
  const kept = withoutForeignParen
    .split(/\s+/)
    .filter((token) => token && !LATIN_WORD.test(token))
  const name = kept.join(' ').replace(/\s{2,}/g, ' ').trim()
  return CJK.test(name) ? name : ''
}

function buildAddress(parts: string[]): string {
  return parts.filter((part, index) => part && parts.indexOf(part) === index).join(' · ')
}

/** 没有行政区划时用坐标兜底，保证每条候选都有可读的位置说明 */
function coordinateLabel(latitude: number, longitude: number): string {
  const latHemisphere = latitude >= 0 ? '北纬' : '南纬'
  const lngHemisphere = longitude >= 0 ? '东经' : '西经'
  return `${latHemisphere} ${Math.abs(latitude).toFixed(4)}° · ${lngHemisphere} ${Math.abs(longitude).toFixed(4)}°`
}

function toPlace(feature: PhotonFeature): GeoPlace | null {
  const props = feature.properties
  const coords = feature.geometry?.coordinates
  if (!props || !coords || coords.length < 2) return null
  if (props.countrycode && props.countrycode !== 'CN') return null

  const [longitude, latitude] = coords
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  // 过滤 (0,0) 这类脏数据，否则地图会飞到几内亚湾
  if (Math.abs(latitude) < 0.01 && Math.abs(longitude) < 0.01) return null

  const province = chineseName(props.state)
  const city = chineseName(props.city) || chineseName(props.county)
  const street = chineseName(props.district)
  const locality = chineseName(props.locality)
  const road = [chineseName(props.street), props.housenumber].filter(Boolean).join('')
  // 名称必须落回中文：拼音名、英文名不展示也不作为候选
  const name = chineseName(props.name) || road || street || city || province
  if (!name) return null

  // 沙漠、河流等自然地理要素在 OSM 里没有行政区划字段，依次退回社区名、经纬度，
  // 避免列表下方出现「暂无详细地址」这种与其它候选不一致的空提示
  const address = buildAddress([province, city, street, road]) || locality || coordinateLabel(latitude, longitude)

  return {
    id: `${props.osm_type ?? 'X'}${props.osm_id ?? `${latitude},${longitude}`}`,
    name,
    province,
    city,
    street,
    road,
    address,
    latitude: Number(latitude.toFixed(6)),
    longitude: Number(longitude.toFixed(6)),
  }
}

/** 同一地点常对应多个 OSM 对象（节点 / 关系），按名称 + 百米级坐标去重 */
function placeKey(place: GeoPlace): string {
  return `${place.name}|${place.latitude.toFixed(3)}|${place.longitude.toFixed(3)}`
}

function parseFeatures(data: PhotonResponse): GeoPlace[] {
  const places: GeoPlace[] = []
  const seen = new Set<string>()
  for (const feature of data.features ?? []) {
    const place = toPlace(feature)
    if (!place) continue
    const key = placeKey(place)
    if (seen.has(key)) continue
    seen.add(key)
    places.push(place)
  }
  return places
}

function mergePlaces(base: GeoPlace[], extra: GeoPlace[]): GeoPlace[] {
  const seen = new Set(base.map(placeKey))
  const merged = base.slice()
  for (const place of extra) {
    const key = placeKey(place)
    if (seen.has(key)) continue
    seen.add(key)
    merged.push(place)
  }
  return merged
}

/** 向 Photon 发一次请求；遇到限流（429 / 503）先等 700ms 重试一次再报错 */
async function fetchPhoton(query: string, signal?: AbortSignal): Promise<GeoPlace[]> {
  for (let attempt = 0; ; attempt += 1) {
    const url = new URL(ENDPOINT)
    url.searchParams.set('q', query)
    url.searchParams.set('limit', String(RESULT_LIMIT))
    url.searchParams.set('bbox', CHINA_BBOX)

    let response: Response
    try {
      response = await fetch(url.toString(), { signal, headers: { Accept: 'application/json' } })
    } catch (error) {
      if (error instanceof DOMException && error.name === 'AbortError') throw error
      throw new Error('地点检索服务连接失败，可直接在地图上落点')
    }

    if (response.status === 429 || response.status === 503) {
      if (attempt === 0) {
        await pause(700, signal)
        continue
      }
      throw new Error('检索过于频繁，请稍等几秒再试，或直接点击地图落点')
    }

    if (!response.ok) {
      throw new Error(`地点检索失败（HTTP ${response.status}），请稍后重试`)
    }

    const data = (await response.json()) as PhotonResponse
    return parseFeatures(data)
  }
}

/** 把标点与全角字符归一成普通空格分隔的中文检索词 */
function normalizeKeyword(raw: string): string {
  return toHalfWidth(raw)
    .replace(/[,.、;:：；/|\\#&+~!?_\-()[\]【】「」『』“”"'‘’]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

function compactText(text: string): string {
  return text.replace(/\s+/g, '')
}

/** 编辑距离（Levenshtein），用于容错「差一个字」的拼写 */
function editDistance(a: string, b: string): number {
  const rows = a.length + 1
  const cols = b.length + 1
  const dp: number[] = new Array(cols)
  for (let j = 0; j < cols; j += 1) dp[j] = j
  for (let i = 1; i < rows; i += 1) {
    let prev = dp[0]
    dp[0] = i
    for (let j = 1; j < cols; j += 1) {
      const temp = dp[j]
      dp[j] = Math.min(dp[j] + 1, dp[j - 1] + 1, prev + (a[i - 1] === b[j - 1] ? 0 : 1))
      prev = temp
    }
  }
  return dp[cols - 1]
}

/** query 中出现的不同汉字，在 name 里出现的比例（0~1） */
function overlapRatio(query: string, name: string): number {
  const chars = new Set(query)
  if (!chars.size) return 0
  let hit = 0
  chars.forEach((ch) => {
    if (name.includes(ch)) hit += 1
  })
  return hit / chars.size
}

/**
 * 名称相似度 0~100：
 * 完全相等 > 名称就是这个词 > 名称包含这个词（长度相近）> 前缀 > 差一字（且重合够高）> 字符重合率
 */
function matchScore(query: string, name: string): number {
  const q = compactText(query)
  const n = compactText(name)
  if (!q || !n) return 0
  if (n === q) return 100
  // 名称包含查询词，但比查询词长出不少（如「上海外滩 酒店」「杭州西湖矿石粉剂有限公司」），
  // 只算弱相关，继续走模糊匹配
  if (q.length >= 2 && n.includes(q)) return n.length <= q.length + 1 ? 90 : 65
  if (n.length >= 2 && q.includes(n)) return 80
  if (n.startsWith(q) || q.startsWith(n)) return 75
  // 差一个字（拼写容错，如「人民公圆」→「人民公园」），要求另外的字大多重合，避免「民公园」误配「民公路」
  if (Math.abs(n.length - q.length) <= 1 && editDistance(q, n) <= 1 && overlapRatio(q, n) >= 0.75) return 70
  return Math.round(overlapRatio(q, n) * 60)
}

/** 查询里带了城市 / 省份名时，给当地的候选加分（「成都人民公园」优先成都的点位） */
function regionBoost(query: string, place: GeoPlace): number {
  const q = compactText(query)
  let boost = 0
  const cityNames = [place.city, place.city.replace(/市$/, '')]
  for (const name of cityNames) {
    const key = compactText(name)
    if (key.length >= 2 && q.includes(key)) boost = Math.max(boost, 15)
  }
  const provinceKey = compactText(place.province).replace(/(省|市|自治区|壮族自治区|回族自治区|维吾尔自治区|特别行政区)$/, '')
  if (provinceKey.length >= 2 && q.includes(provinceKey)) boost = Math.max(boost, 10)
  return boost
}

function rankPlaces(query: string, places: GeoPlace[]): GeoPlace[] {
  const scored = places.map((place, index) => ({
    place,
    index,
    score: matchScore(query, place.name) + regionBoost(query, place),
  }))
  scored.sort((a, b) => b.score - a.score || a.index - b.index)
  return scored.map((item) => item.place)
}

function hasStrongMatch(query: string, places: GeoPlace[]): boolean {
  return places.some((place) => matchScore(query, place.name) >= STRONG_SCORE)
}

/**
 * 原词没搜到时，生成降级检索词（按可能性从高到低）
 * 覆盖：连写城市+地名、只记得中心词、漏字
 */
function fuzzyVariants(text: string): string[] {
  const compact = compactText(text)
  const length = compact.length
  const variants: string[] = []
  const add = (value: string) => {
    const trimmed = value.trim()
    if (trimmed && trimmed !== text && !variants.includes(trimmed)) variants.push(trimmed)
  }

  // 城市 + 地名连写：「成都人民公园」→「成都 人民公园」
  if (length >= 4) add(`${compact.slice(0, 2)} ${compact.slice(2)}`)
  // 只留结尾中心词：「成都人民公园」→「人民公园」
  if (length > 4) add(compact.slice(-4))
  // 3 字城市名：「石家庄解放广场」→「石家庄 解放广场」
  if (length >= 5) add(`${compact.slice(0, 3)} ${compact.slice(3)}`)
  // 漏字：「民公园」→「公园」、「人民公」→「人民公」
  if (length >= 3) {
    add(compact.slice(1))
    add(compact.slice(0, -1))
  }
  // 带空格输入，去掉空格再试一次
  if (text.includes(' ')) add(compact)
  return variants
}

function pause(ms: number, signal?: AbortSignal): Promise<void> {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) {
      reject(new DOMException('Aborted', 'AbortError'))
      return
    }
    const timer = setTimeout(() => {
      signal?.removeEventListener('abort', onAbort)
      resolve()
    }, ms)
    const onAbort = () => {
      clearTimeout(timer)
      reject(new DOMException('Aborted', 'AbortError'))
    }
    signal?.addEventListener('abort', onAbort, { once: true })
  })
}

/** 简单内存缓存：同一检索词不重复打接口（也顺带躲开 Photon 的限流） */
const cache = new Map<string, PlaceSearchResult>()
const CACHE_LIMIT = 40

function remember(key: string, result: PlaceSearchResult): void {
  if (cache.size >= CACHE_LIMIT) {
    const oldest = cache.keys().next().value
    if (oldest !== undefined) cache.delete(oldest)
  }
  cache.set(key, result)
}

/**
 * 按名称检索地点（带模糊匹配）。
 *
 * @param keyword 中文地点名称，如「人民公园」「成都人民公园」「人民公圆」
 * @param signal  取消信号：输入变化时中止上一次请求
 */
export async function searchPlaces(keyword: string, signal?: AbortSignal): Promise<PlaceSearchResult> {
  const text = normalizeKeyword(keyword)
  if (!text) return { places: [], fuzzy: false, usedKeyword: '' }
  if (!CJK.test(text)) {
    throw new Error('请输入中文地点名称，如「人民公园」')
  }

  const cached = cache.get(text)
  if (cached) return cached

  // 第一次：原词直查（失败会直接抛出友好提示）
  let collected = await fetchPhoton(text, signal)
  if (!hasStrongMatch(text, collected)) {
    const variants = fuzzyVariants(text).slice(0, MAX_FUZZY_ATTEMPTS)
    let usedVariant = ''
    let fuzzySucceeded = false
    for (const variant of variants) {
      let extra: GeoPlace[]
      try {
        // 两次查询间隔 200ms，减少触发公开接口限流的概率
        await pause(200, signal)
        extra = await fetchPhoton(variant, signal)
      } catch (error) {
        if (error instanceof DOMException && error.name === 'AbortError') throw error
        // 模糊扩展遇到限流 / 网络抖动：保留已有的原词结果，不再继续追加
        break
      }
      collected = mergePlaces(collected, extra)
      usedVariant = variant
      if (hasStrongMatch(text, collected)) {
        fuzzySucceeded = true
        break
      }
    }
    if (fuzzySucceeded) {
      const result: PlaceSearchResult = {
        places: rankPlaces(text, collected),
        fuzzy: true,
        usedKeyword: usedVariant,
      }
      remember(text, result)
      return result
    }
  }

  const result: PlaceSearchResult = {
    places: rankPlaces(text, collected),
    fuzzy: false,
    usedKeyword: text,
  }
  remember(text, result)
  return result
}