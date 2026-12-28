/**
 * 前端领域类型：字段与 backend vo / docs/02-design/api-spec.md 对齐
 */

/** 作品摘要（点位内嵌，对应 WorkBriefVO） */
export interface WorkBrief {
  id: number
  title: string
  author?: string
  /** 关联点位数，用于筛选面板按热度排序 */
  locationCount?: number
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
  /** 所在城市 / 地区 */
  city?: string | null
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
  /** theme 主题 / scene 场景 / genre 体裁 / dynasty 年代 */
  category: string
  /** 关联的上线点位数（筛选面板用于取热门前几个并展示计数） */
  count?: number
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
  /** 点赞总数 */
  likeCount?: number
  /** 当前登录人是否已点赞 */
  liked?: boolean
}

/** 打卡提交结果（对应 CheckinCreatedVO） */
export interface CheckinCreated {
  id: number
  locationId: number
  checkinTime: string
  images: string[]
}

/** 打卡前置校验（对应 CheckinEligibilityVO） */
export interface CheckinEligibility {
  eligible: boolean
  reason: string | null
  distance: number | null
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
  /** 体裁：小说 / 散文 / 诗歌 */
  genre: string
  locationCount: number
}

/** 作品详情（对应 WorkDetailVO） */
export interface WorkDetail extends WorkSummary {
  locations: LocationBrief[]
}

/** 投稿状态：0 待审核 / 1 已通过 / 2 已拒绝 / 3 已撤回 */
export type SubmissionStatus = 0 | 1 | 2 | 3

/** 疑似重复点位（对应 SimilarVO，distance 单位米） */
export interface SimilarPoint {
  id: number
  name: string
  distance: number
}

/** 我的投稿列表项（对应 SubmissionBriefVO） */
export interface SubmissionBrief {
  id: number
  name: string
  workTitle: string | null
  status: SubmissionStatus
  reviewComment: string | null
  createdAt: string
}

/** 投稿详情（对应 SubmissionDetailVO） */
export interface SubmissionDetail extends SubmissionBrief {
  workId: number
  latitude: number
  longitude: number
  reason: string
  description: string | null
  images: string[]
  reviewerName: string | null
  reviewedAt: string | null
}

/** 投稿创建结果（对应 SubmissionCreatedVO） */
export interface SubmissionCreated {
  id: number
  status: SubmissionStatus
  createdAt: string
}

/** 我的打卡列表项（对应 MyCheckinVO） */
export interface MyCheckin {
  id: number
  content: string | null
  checkinTime: string
  images: string[]
  locationId: number
  locationName: string | null
  workTitle: string | null
  /** 点赞总数 */
  likeCount?: number
  /** 当前登录人是否已点赞（本人也可以给自己的打卡点赞） */
  liked?: boolean
}

/** 个人活跃度统计（对应 UserStatsVO） */
export interface UserStats {
  submissionTotal: number
  submissionApproved: number
  checkinTotal: number
  workCount: number
}

/** 书友公开主页资料卡（对应 UserProfileVO，B 档） */
export interface UserProfile {
  id: number
  username: string
  avatarUrl: string | null
  createdAt: string | null
  checkinCount: number
  likeReceived: number
  favoriteCount: number
  routeCount: number
  /** 主页收到的留言数（C 档） */
  messageCount?: number
}

/** 留言列表项（对应 UserMessageVO，C 档） */
export interface UserMessage {
  id: number
  content: string
  createdAt: string
  author: CheckinUser | null
  canDelete: boolean
}

/** 统一分页响应（对应 PageResult） */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

/** 路线来源：1 官方 / 2 书友自建 */
export type RouteSourceType = 1 | 2

/** 路线状态：0 草稿 / 1 待审核 / 2 已发布 / 3 已拒绝 / 4 已撤回 / 5 已下架 */
export type RouteStatus = 0 | 1 | 2 | 3 | 4 | 5

/** 路线摘要（对应 RouteBriefVO） */
export interface RouteBrief {
  id: number
  name: string
  workId: number
  workTitle: string | null
  summary: string | null
  sourceType: RouteSourceType
  stopCount: number
  coverUrl: string | null
  /** 收藏总数 */
  favoriteCount?: number
  /** 当前登录人是否已收藏 */
  favorited?: boolean
}

/** 路线成员站点（对应 RouteStopVO） */
export interface RouteStop {
  order: number
  locationId: number
  name: string | null
  latitude: number | null
  longitude: number | null
  note: string | null
  checked: boolean
  /** 仅草稿详情返回：成员点位已下架 / 不存在 */
  offline?: boolean | null
}

/** 路线详情（对应 RouteDetailVO） */
export interface RouteDetail extends RouteBrief {
  stops: RouteStop[]
  /** 自建路线作者（官方路线为 null），用于跳转书友公开主页 */
  creatorId?: number | null
  creatorName?: string | null
}

/** 我的路线草稿详情（对应 RouteDraftDetailVO） */
export interface RouteDraftDetail extends RouteDetail {
  status: RouteStatus
  reviewComment: string | null
}

/** 路线完成度（对应 RouteProgressVO，实时聚合） */
export interface RouteProgress {
  routeId: number
  completed: number
  total: number
  doneLocationIds: number[]
}

/** 我的路线（对应 MyRouteVO） */
export interface MyRoute extends RouteBrief {
  status: RouteStatus
  reviewComment: string | null
  progress: RouteProgress
}

/** 路线创建 / 提交结果（对应 RouteCreatedVO） */
export interface RouteCreated {
  id: number
  status: RouteStatus
}

/** 地图筛选条件：标签 ID + 所属作品 */
export interface MapFilters {
  tagIds: number[]
  workId?: number
  /** 城市 / 地区维度（单选） */
  city?: string
}

/** 城市筛选选项（对应 CityOptionVO）：城市 + 省份 + 点位数 */
export interface CityOption {
  city: string
  province: string
  count: number
}

/* ── 管理后台（A-01 ~ A-07） ───────────────────────────── */

/** 管理端作品（对应 AdminWorkVO） */
export interface AdminWork extends WorkSummary {
  /** 1 上线 / 0 下架 */
  status: 0 | 1
  createdAt: string
}

/** 管理端打卡（对应 AdminCheckinVO） */
export interface AdminCheckin {
  id: number
  content: string | null
  images: string[]
  checkinTime: string
  likeCount: number
  /** 1 正常 / 0 已隐藏 */
  status: 0 | 1
  userId: number
  username: string | null
  locationId: number
  locationName: string | null
  workTitle: string | null
}

/** 管理端点位（对应 AdminLocationVO） */
export interface AdminLocation {
  id: number
  name: string
  latitude: number
  longitude: number
  reason: string
  description: string | null
  coverUrl: string | null
  /** 1 用户投稿 / 2 官方点位 */
  sourceType: 1 | 2
  /** 1 上线 / 0 下架 */
  status: 0 | 1
  checkinCount: number
  workId: number | null
  workTitle: string | null
  workCount: number
  createdAt: string
}

/** 后台概览卡片（对应 StatsOverviewVO） */
export interface AdminStatsOverview {
  workCount: number
  locationCount: number
  userCount: number
  checkinCount: number
  pendingCount: number
  routeCount: number
  pendingSubmissionCount: number
  pendingRouteCount: number
}

/** 月度打卡趋势点（对应 CheckinTrendVO） */
export interface CheckinTrendPoint {
  month: string
  count: number
}

/** 管理端投稿列表项（对应 AdminSubmissionBriefVO） */
export interface AdminSubmission {
  id: number
  name: string
  workTitle: string | null
  submitterName: string | null
  status: SubmissionStatus
  createdAt: string
}

/** 管理端投稿详情（对应 AdminSubmissionDetailVO） */
export interface AdminSubmissionDetail {
  id: number
  workId: number
  workTitle: string | null
  name: string
  latitude: number
  longitude: number
  reason: string
  description: string | null
  status: SubmissionStatus
  reviewComment: string | null
  createdAt: string
  images: string[]
  submitterId: number
  submitterName: string | null
  reviewerName: string | null
  reviewedAt: string | null
  similar: SimilarPoint[]
}

/** 批量审核结果（对应 BatchReviewVO） */
export interface BatchReviewResult {
  successCount: number
  failIds: number[]
}

/** 管理端用户（对应 AdminUserVO） */
export interface AdminUser {
  id: number
  username: string
  email: string
  role: 'READER' | 'ADMIN'
  status: 0 | 1
  submissionCount: number
  checkinCount: number
  createdAt: string
}

/** 管理端路线摘要（对应 AdminRouteBriefVO） */
export interface AdminRouteBrief extends RouteBrief {
  status: RouteStatus
  creatorName: string | null
  createdAt: string
}

/** 管理端路线详情（对应 RouteDraftDetailVO：含状态与全部成员） */
export interface AdminRouteDetail extends RouteDetail {
  status: RouteStatus
  reviewComment: string | null
}
