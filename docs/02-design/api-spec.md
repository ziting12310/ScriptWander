# 接口规范 API SPEC

| 项目 | ScriptWander｜纸间行迹 |
|------|------------------------|
| 风格 | RESTful（JSON over HTTPS） |
| 版本 | v1.2 |
| 日期 | 2026-12-17 |

> 上游依据：[PRD](../01-requirements/PRD.md)、[database-design.md](./database-design.md)、[architecture.md](./architecture.md)

---

## 一、通用约定

### 1.1 基础信息

| 项 | 说明 |
|----|------|
| Base URL | `/api` |
| 请求格式 | `Content-Type: application/json`（文件上传除外） |
| 响应格式 | 统一信封 `{ code, message, data }` |
| 认证方式 | 请求头 `Authorization: Bearer <JWT>` |
| 幂等键 | 投稿提交需携带 `X-Idempotency-Key`（前端每次表单生成 UUID） |
| 分页参数 | `page`（从 1 开始，默认 1）、`size`（默认 10，最大 50） |
| 分页响应 | `{ list: [], total, page, size }` |
| 时间格式 | `yyyy-MM-dd HH:mm:ss` |
| 角色 | `READER` 普通书友、`ADMIN` 管理员、匿名游客可访问公开接口 |

### 1.2 统一响应示例

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "list": [],
    "total": 0,
    "page": 1,
    "size": 10
  }
}
```

### 1.3 业务码与 HTTP 状态码

| HTTP | 业务码 | 含义 | 典型场景 |
|:----:|:------:|------|----------|
| 200 | 0 | 成功 | 查询、更新成功 |
| 201 | 0 | 创建成功 | 注册、投稿、打卡 |
| 204 | — | 无内容 | 退出登录 |
| 400 | 1001 | 参数校验失败 | 缺坐标、缺图片、格式不合法 |
| 401 | 2001 | 未登录或 token 失效 | 未带 token、token 过期、用户被封禁 |
| 403 | 2002 | 无权限 | 书友调用 `/api/admin/**` |
| 404 | 4001 | 资源不存在 | 点位不存在、已被下架 |
| 409 | 4002 | 状态冲突 | 重复审核、撤回非待审投稿 |
| 409 | 4003 | 幂等重复 | 同 token 重复提交，返回首次结果 |
| 413 | 1002 | 文件过大 | 单图 > 5MB |
| 422 | 3001 | 业务规则不通过 | 疑似重复点位需二次确认 |
| 429 | 3002 | 请求过于频繁 | 打卡/登录频率限制 |
| 500 | 9001 | 服务端异常 | 未捕获异常 |

---

## 二、认证模块

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/auth/register` | POST | 游客 | `username` 4-20 位、`password` 6-32 位、`email` | `userId` | 201 / 400 / 409 | 注册书友账号，用户名与邮箱唯一 |
| `/api/auth/login` | POST | 游客 | `username`、`password` | `token`、`user{ id, username, email, role }` | 200 / 400 / 401 | 登录，封禁用户返回 401 |
| `/api/auth/password-reset/send-code` | POST | 游客 | `username`、`email` | `expiresInSeconds`、`cooldownSeconds`、`debugCode`（仅开发环境且未配置 SMTP 时返回） | 200 / 422 / 429 / 500 | 书友忘记密码：校验用户名与注册邮箱匹配后发送 6 位验证码（10 分钟有效、60 秒冷却） |
| `/api/auth/password-reset/confirm` | POST | 游客 | `username`、`email`、`code`、`newPassword` 6-32 位 | — | 200 / 400 / 422 | 校验邮箱验证码并更新 BCrypt 密码；仅 READER 书友账号可用，管理员不支持自助重置 |
| `/api/auth/logout` | POST | 登录 | — | — | 204 | 前端清除 token |
| `/api/auth/me` | GET | 登录 | — | `id, username, email, avatarUrl, role` | 200 / 401 | 获取当前登录人 |
| `/api/me` | GET | 登录 | — | 同上 | 200 / 401 | 个人中心基本信息 |
| `/api/me/password` | PUT | 登录 | `oldPassword`、`newPassword` 6-32 位 | — | 200 / 400 / 422 | 记得旧密码时修改新密码：校验旧密码（BCrypt），错误或新旧相同返回 422；入口在「账号设置 / 修改资料」页 |

**登录响应示例**

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "token": "eyJhbGciOi...",
    "user": { "id": 12, "username": "lin", "email": "lin@example.com", "role": "READER" }
  }
}
```

---

## 三、作品模块

### 3.1 用户端（公开）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/works` | GET | 游客 | `keyword` 可选、`genre` 可选（小说/散文/诗歌，v1.6 新增）、`sort` 可选（latest/hot）、`page`、`size` | 作品列表：`id, title, author, coverUrl, summary, genre, locationCount` | 200 | 作品列表，仅返回上线作品 |
| `/api/works/{id}` | GET | 游客 | 路径 `id` | `id, title, author, coverUrl, summary, genre, locations[]` | 200 / 404 | 作品详情，含上线点位摘要 |
| `/api/works/hot` | GET | 游客 | `limit` 默认 6 | 作品列表 | 200 | 首页热门作品（按点位打卡总量） |

### 3.2 管理端

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/works` | POST | ADMIN | `title, author, summary, coverUrl` | `id` | 201 / 400 | 新增作品 |
| `/api/admin/works` | GET | ADMIN | `keyword, status, page, size` | 作品列表（含下线） | 200 | 作品管理列表 |
| `/api/admin/works/{id}` | PUT | ADMIN | `title, author, summary, coverUrl` | — | 200 / 404 | 编辑作品 |
| `/api/admin/works/{id}/status` | PATCH | ADMIN | `status` 1/0 | — | 200 / 404 | 上架 / 下架 |

---

## 四、点位模块

### 4.1 用户端（公开）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/locations` | GET | 游客 | `workId, keyword, tagId, tags, city, bbox, sort（hot/new）, page, size` | 点位列表：`id, name, city, latitude, longitude, coverUrl, checkinCount, works[]` | 200 | 点位列表，仅上线点位 |
| `/api/locations/{id}` | GET | 游客 | 路径 `id` | `id, name, city, latitude, longitude, reason, description, coverUrl, works[], checkinCount, recentCheckins[]` | 200 / 404 | 点位详情，含近期打卡摘要（最多 5 条），点位下架返回 404 |
| `/api/locations/map` | GET | 游客 | `workId`、`tags`、`city` 可选；`bbox` 可选（minLng,minLat,maxLng,maxLat） | `[{ id, name, latitude, longitude, checkinCount, sourceType, tags[] }]` | 200 / 400 | 地图标记点，单次最多 500 个；三个筛选维度取交集 |
| `/api/locations/cities` | GET | 游客 | — | `[{"city":"南京","province":"江苏","count":6},…]` | 200 | 地区维度选项：城市 + 省份 + 上线点位数，按点位数倒序（v1.7 新增，v1.8 改为对象并补 `province` / `count`） |
| `/api/locations/hot` | GET | 游客 | `limit` 默认 6 | 点位列表 | 200 | 首页热门点位 |
| `/api/locations/{id}/checkins` | GET | 游客 | `page, size` | 打卡列表：`id, content, checkinTime, images[], user{ id, username, avatarUrl }` | 200 / 404 | 点位详情页"近期打卡"，时间倒序 |

### 4.2 管理端

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/locations` | GET | ADMIN | `keyword, workId, status, page, size` | 点位列表（含下架） | 200 | 点位管理列表 |
| `/api/admin/locations/{id}` | PUT | ADMIN | `name, latitude, longitude, description, coverUrl` | — | 200 / 400 / 404 | 修正点位信息 |
| `/api/admin/locations/{id}/status` | PATCH | ADMIN | `status` 1/0 | — | 200 / 404 | 上线 / 下架点位 |
| `/api/admin/locations/{id}/source-type` | PATCH | ADMIN | `sourceType` 1 用户投稿 / 2 官方 | — | 200 / 400 / 404 | 标记为官方点位，或把官方点位改回用户投稿 |

---

## 五、投稿模块（书友端）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/submissions` | POST | 登录 | Header `X-Idempotency-Key`；Body `workId, name, latitude, longitude, reason, description, images[]`（1~5 个 URL） | `id, status, createdAt` | 201 / 400 / 409 / 422 | 提交投稿；缺坐标/理由/图片返回 400；疑似重复返回 422 |
| `/api/submissions/mine` | GET | 登录 | `status` 可选、`page, size` | 投稿列表：`id, name, workTitle, status, reviewComment, createdAt` | 200 | 我的投稿 |
| `/api/submissions/{id}` | GET | 登录（本人） | 路径 `id` | 投稿详情：字段同创建 + `images[], reviewerName, reviewedAt` | 200 / 403 / 404 | 查看自己的投稿详情 |
| `/api/submissions/{id}/withdraw` | POST | 登录（本人） | 路径 `id` | — | 200 / 409 | 仅"待审核"可撤回，撤回后状态=3 |
| `/api/submissions/{id}/similar` | GET | 登录 | 路径 `id`；或查询参数 `latitude, longitude, name` | 相似点位列表 `[{ id, name, distance }]` | 200 | 重复投稿检测，距离 ≤ 100m 或名称相似 |

**创建投稿请求示例**

```json
{
  "workId": 3,
  "name": "老城茶馆",
  "latitude": 30.2596,
  "longitude": 120.1302,
  "reason": "书中第三章主角与友人在此喝茶长谈，现实中对应西湖边的这间茶馆。",
  "description": "木质二层小楼，门前有石阶。",
  "images": ["/uploads/sub/2026/12/a.jpg", "/uploads/sub/2026/12/b.jpg"]
}
```

**重复投稿响应（422）**

```json
{
  "code": 3001,
  "message": "检测到疑似重复点位",
  "data": { "similar": [{ "id": 18, "name": "老城茶馆", "distance": 32.5 }] }
}
```

---

## 六、审核模块（管理端）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/submissions` | GET | ADMIN | `status` 默认 0、`workId, keyword, page, size` | 投稿列表：`id, name, workTitle, submitterName, status, createdAt` | 200 | 待审核队列，按提交时间倒序 |
| `/api/admin/submissions/{id}` | GET | ADMIN | 路径 `id` | 完整详情：坐标、理由、描述、图片、投稿人、相似点位 | 200 / 404 | 审核详情页数据 |
| `/api/admin/submissions/{id}/approve` | POST | ADMIN | `comment` 可选 | `locationId` | 200 / 404 / 409 | 通过：更新投稿 + 生成上线点位（同一事务） |
| `/api/admin/submissions/{id}/reject` | POST | ADMIN | `comment` 必填（≤500 字） | — | 200 / 400 / 404 / 409 | 拒绝：状态=2，保留意见 |
| `/api/admin/submissions/batch-review` | POST | ADMIN | `ids[], action（approve/reject）, comment` | `successCount, failIds[]` | 200 / 400 | 批量审核，逐条返回结果 |

**审核通过响应示例**

```json
{ "code": 0, "message": "ok", "data": { "locationId": 57 } }
```

---

## 七、打卡模块

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/locations/{id}/checkins` | POST | 书友 | 路径 `id`；Body `content` 可选（≤500 字）、`images[]` 必填（1~5 个 URL） | `id, locationId, checkinTime, images[]` | 201 / 400 / 404 / 429 | 提交打卡；点位未上线返回 404；无图片返回 400；管理员不可打卡 |
| `/api/locations/{id}/checkins` | GET | 游客（带 token 返回 liked） | `page, size` | 打卡列表（含 `likeCount`、`liked`） | 200 / 404 | 同四、4.1 表格 |
| `/api/me/checkins` | GET | 登录 | `page, size` | 打卡列表（含点位名称、作品名、`likeCount`、`liked`） | 200 | 个人中心"我的打卡" |
| `/api/me/checkins/{id}` | DELETE | 登录（本人） | 路径 `id` | — | 204 / 403 / 404 | 删除自己的打卡记录（可选实现） |
| `/api/me/stats` | GET | 登录 | — | `submissionTotal, submissionApproved, checkinTotal, workCount` | 200 | 个人活跃度统计 |
| `/api/locations/{id}/checkin-eligibility` | GET | 登录 | 路径 `id` | `{ eligible, reason, distance }` | 200 | 打卡前置校验：点位是否上线、是否在围栏内（可选） |

**打卡请求示例**

```json
{
  "content": "傍晚到的，和书里写的一样安静。",
  "images": ["/uploads/checkin/2026/12/c1.jpg"]
}
```

---

## 八、路线模块（ROUTE）

> **设计约束**：路线是点位的有序编排层，**不是打卡对象**。本组接口不提供"对路线打卡"；`progress` 字段由后端基于 checkin 实时聚合返回，不新增与路线绑定的打卡记录。

### 8.1 用户端（公开浏览）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/routes` | GET | 游客（带 token 返回 favorited） | `workId` 可选、`keyword` 可选、`sourceType` 可选（official/user）、`page, size` | 路线列表：`id, name, workId, workTitle, summary, sourceType, stopCount, coverUrl, favoriteCount, favorited` | 200 | 已发布路线列表，官方优先 |
| `/api/routes/{id}` | GET | 游客（带 token 返回 favorited） | 路径 `id` | `id, name, workId, workTitle, summary, sourceType, coverUrl, favoriteCount, favorited, creatorId, creatorName, stops[{ order, locationId, name, latitude, longitude, note, checked }]` | 200 / 404 | 路线详情，按 stop_order 升序；`checked` 仅登录用户返回本人是否已打卡该站，游客恒 false；`creatorId/creatorName` 仅自建路线返回，用于跳转书友主页 |
| `/api/routes/{id}/progress` | GET | 登录 | 路径 `id` | `{ routeId, completed, total, doneLocationIds[] }` | 200 / 404 | 本人完成度 x / N；N 自动剔除已下架成员 |
| `/api/me/routes` | GET | 登录 | `page, size` | 路线摘要 + 本人 progress 列表 | 200 | 个人中心"我的路线"区块 |
| `/api/me/favorites` | GET | 登录 | `page, size` | 路线摘要列表（`favorited` 恒 true） | 200 | 我的收藏：按收藏时间倒序；已下架路线不在列表内展示 |

### 8.2 书友端（自建路线，SHOULD）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/me/routes/drafts` | POST | 登录 | `name, workId, summary, stops[{ locationId, order, note }]` | `id, status` | 201 / 400 | 保存草稿（status=0）；自动校验成员仅为已上线点位 |
| `/api/me/routes/drafts/{id}` | PUT | 登录（本人） | 同上 | — | 200 / 403 / 404 | 修改草稿 |
| `/api/me/routes/drafts/{id}/submit` | POST | 登录（本人） | 路径 `id` | `id, status` | 200 / 400 / 403 / 404 / 409 | 提交发布：有效成员 ≥2 才允许进入待审核；不足返回 400（EX-09） |
| `/api/me/routes/drafts/{id}/withdraw` | POST | 登录（本人） | 路径 `id` | — | 200 / 409 | 撤回待审核草稿 |
| `/api/me/routes` | GET | 登录 | `status` 可选 | 草稿 + 已发布自建路线，含审核意见 | 200 | 我的路线管理 |

### 8.3 管理端

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/routes` | POST | ADMIN | `name, workId, summary, coverUrl, stops[{ locationId, order, note }]` | `id` | 201 / 400 | 直接创建官方路线并发布（status=2） |
| `/api/admin/routes/{id}` | PUT | ADMIN | 同上 | — | 200 / 400 / 404 | 编辑官方路线（成员、顺序、简介） |
| `/api/admin/routes/{id}/status` | PATCH | ADMIN | `status` 2/5 | — | 200 / 404 | 发布 / 下架官方路线 |
| `/api/admin/routes/pending` | GET | ADMIN | `page, size` | 自建待审核路线列表 | 200 | 待审核自建路线队列 |
| `/api/admin/routes/{id}/approve` | POST | ADMIN | `comment` 可选 | — | 200 / 404 / 409 | 自建路线通过：status=2 |
| `/api/admin/routes/{id}/reject` | POST | ADMIN | `comment` 必填 | — | 200 / 400 / 404 / 409 | 自建路线拒绝：status=3，保留意见 |

**路线详情响应示例**

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 12,
    "name": "西湖边的《江南旧事》一日游走线",
    "workId": 3,
    "workTitle": "江南旧事",
    "summary": "从老茶馆出发，沿湖走到码头，最后在老宅收尾。",
    "sourceType": 1,
    "stops": [
      { "order": 1, "locationId": 57, "name": "老城茶馆", "latitude": 30.2596, "longitude": 120.1302, "note": "建议上午前往", "checked": true },
      { "order": 2, "locationId": 61, "name": "西桥码头", "latitude": 30.2612, "longitude": 120.1418, "note": null, "checked": false }
    ]
  }
}
```

---

## 九、用户管理与打卡管理模块（管理端）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/users` | GET | ADMIN | `keyword, status, role, page, size` | 用户列表：`id, username, email, role, status, createdAt, lastLoginAt` | 200 | 用户管理列表 |
| `/api/admin/users/{id}/status` | PATCH | ADMIN | `status` 1/0 | — | 200 / 404 | 封禁 / 解禁；封禁后其 token 失效 |
| `/api/admin/users/{id}/records` | GET | ADMIN | `type（submission/checkin）`、`page, size` | 对应记录列表 | 200 / 404 | 查看用户行为记录 |
| `/api/admin/checkins` | GET | ADMIN | `keyword, status, locationId, page, size` | 打卡列表：`id, content, images, checkinTime, likeCount, status, userId, username, locationId, locationName, workTitle` | 200 | 打卡管理列表；含 `status=0` 的已隐藏记录，`keyword` 同时匹配打卡内容与作者用户名 |
| `/api/admin/checkins/{id}/status` | PATCH | ADMIN | `status` 1/0 | — | 200 / 400 / 404 | 隐藏（0）/ 恢复（1）打卡；隐藏后不进入点位「近期打卡」、个人中心与路线进度聚合，并同步点位 `checkinCount -1`、`hotness -3`（下限 0），恢复对称回补；状态未变化时幂等不重复计数 |

---

## 十、统计模块（管理端）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/stats/overview` | GET | ADMIN | — | `workCount, locationCount, userCount, checkinCount, pendingCount, routeCount` | 200 | 后台概览卡片（v1.2 增加 routeCount） |
| `/api/admin/stats/checkins/trend` | GET | ADMIN | `months` 默认 6 | `[{ month, count }]` | 200 | 月度打卡趋势（加分项） |

---

## 十一、文件模块

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/files/images` | POST | 登录 | `multipart/form-data`，字段 `file` | `{ url, name, size }` | 201 / 400 / 413 | 上传单张图片；仅 jpg/png/webp，≤5MB |
| `/api/files/images/batch` | POST | 登录 | 字段 `files`（≤5 个） | `[{ url, name, size, success }]` | 201 / 400 | 批量上传，返回逐张结果，便于单张重试 |

---

## 十二、社交互动模块（点赞 / 收藏，A 档）

> **口径**：点赞对象固定为**打卡**，收藏对象固定为**已发布路线**；均为登录接口，采用**幂等 set 语义**（POST = 确保为真，DELETE = 确保为假），重复调用或前端双击不会出现计数漂移。

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/checkins/{id}/like` | POST | 登录 | 路径 `id` | `{ liked, likeCount }` | 200 / 404 | 点赞打卡；允许给自己的打卡点赞；打卡不存在或已隐藏返回 404 |
| `/api/checkins/{id}/like` | DELETE | 登录 | 路径 `id` | `{ liked, likeCount }` | 200 / 404 | 取消点赞（未点赞时同样返回 200，结果一致） |
| `/api/routes/{id}/favorite` | POST | 登录 | 路径 `id` | `{ favorited, favoriteCount }` | 200 / 404 | 收藏路线；仅已发布路线可收藏，否则 404 |
| `/api/routes/{id}/favorite` | DELETE | 登录 | 路径 `id` | `{ favorited, favoriteCount }` | 200 / 404 | 取消收藏（未收藏时同样返回 200） |

**计数口径**：`checkin.like_count`、`route.favorite_count` 为冗余计数，与 `user_like` / `user_favorite` 明细在同一事务内增减；以明细条数为准，可随时重算。

---

## 十三、书友公开主页模块（B / C 档）

> **可见性口径**：任何 `status=1` 的正常用户都可被游客查看；不存在或已封禁统一返回 404「该用户不存在或已停用」，不对外提示封禁状态。资料卡不返回邮箱、角色、账号状态。带 token 访问时，打卡返回 `liked`、路线返回 `favorited`，前端可直接点赞 / 收藏。

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/users/{id}` | GET | 游客 | 路径 `id` | `id, username, avatarUrl, createdAt, checkinCount, likeReceived, favoriteCount, routeCount, messageCount` | 200 / 404 | 公开资料卡；`likeReceived` 为本人打卡 `like_count` 之和 |
| `/api/users/{id}/checkins` | GET | 游客 | `page, size` | 打卡列表（`content, checkinTime, images[], locationId, locationName, workTitle, likeCount, liked`） | 200 / 404 | 仅 `status=1` 的公开打卡，时间倒序 |
| `/api/users/{id}/routes` | GET | 游客 | `page, size` | 路线摘要（含 `favoriteCount, favorited`） | 200 / 404 | 该用户 `status=2` 且 `source_type=2` 的自建路线 |
| `/api/users/{id}/favorites` | GET | 游客 | `page, size` | 路线摘要（`favorited` 按查看人计算） | 200 / 404 | 与「我的收藏」同一份数据、同一分页口径 |
| `/api/users/{id}/messages` | GET | 游客 | `page, size` | 留言列表：`id, content, createdAt, author{ id, username, avatarUrl }, canDelete` | 200 / 404 | 主页留言板，时间倒序；`canDelete` 仅登录后可能为 true |
| `/api/users/{id}/messages` | POST | 登录 | Body `content`（1~300 字） | 新留言 `id` | 200 / 400 / 404 | 给书友留言；**不能给自己留言**（400）；被留言人不存在或已封禁 404 |
| `/api/users/{id}/messages/{messageId}` | DELETE | 登录 | 路径参数 | — | 204 / 403 / 404 | 仅「留言作者本人」或「留言板主人」可删；其余 403 |

**入口**：点位详情打卡流中的书友昵称、自建路线详情页的「编排者」、个人中心「我的公开主页」按钮。

---

## 十四、接口与需求对照

| 需求编号 | 覆盖接口 |
|----------|----------|
| AC-01 ~ AC-05 | `/api/auth/register`、`/api/auth/login`、`/api/auth/logout`、`/api/auth/me` |
| WK-01 ~ WK-04 | `GET /api/works`、`GET /api/works/{id}`、`GET /api/works/hot` |
| LC-01 ~ LC-05 | `GET /api/locations`、`/api/locations/{id}`、`/api/locations/map`、`/api/locations/hot` |
| SB-01 ~ SB-11 | `POST /api/submissions`、`GET /api/submissions/mine`、`/withdraw`、`/similar` |
| AR-01 ~ AR-09 | `GET /api/admin/submissions`、详情、`/approve`、`/reject`、`/batch-review` |
| AR-10 ~ AR-11 | `POST /api/admin/routes`、`PUT /api/admin/routes/{id}`、`/status`、`/routes/pending`、`/approve`、`/reject` |
| RT-01 ~ RT-06 | `GET /api/routes`、`/api/routes/{id}`、`/api/routes/{id}/progress`、`/api/me/routes`、`/api/me/routes/drafts`、`/submit`、`/withdraw` |
| CI-01 ~ CI-05 | `POST /api/locations/{id}/checkins`、`GET /api/locations/{id}/checkins`、`/api/me/checkins` |
| PF-01 ~ PF-03 | `/api/me`、`/api/submissions/mine`、`/api/me/checkins`、`/api/me/stats` |
| 社交互动（A 档） | `POST/DELETE /api/checkins/{id}/like`、`POST/DELETE /api/routes/{id}/favorite`、`GET /api/me/favorites` |
| 书友公开主页（B 档） | `GET /api/users/{id}`、`/checkins`、`/routes`、`/favorites` |
| AU-01 ~ AU-03 | `/api/admin/users`、`/status`、`/records` |
| CI-06（AU-04） | `GET /api/admin/checkins`、`PATCH /api/admin/checkins/{id}/status` |
| AO-01 | `/api/admin/stats/overview`、`/checkins/trend` |
| NFR-S04 | `/api/files/images`、`/api/files/images/batch` |

---

## 十五、通用错误示例

```json
{ "code": 1001, "message": "纬度不能为空", "data": null }
```

```json
{ "code": 4001, "message": "点位不存在或已下架", "data": null }
```

```json
{ "code": 4003, "message": "重复提交，已返回首次结果", "data": { "id": 102, "status": 0 } }
```

---

## 变更记录

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| v1.0 | 2026-12-17 | 初版：10 个模块共 43 个接口，含统一响应、错误码与需求对照。 |
| v1.1 | 2026-12-17 | 点位列表 / 地图接口增加 `tags`、`bbox` 参数，支持地图视野优先筛选。 |
| v1.2 | 2026-12-17 | 新增「八、路线模块」（路线浏览 / 详情 / 完成度 / 我的路线 / 自建草稿 / 管理端审核），原八~十二章顺延为九~十三章；`stats/overview` 增加 `routeCount`；需求对照表增加 RT-01~RT-06、AR-10~AR-11 映射。 |
| v1.3 | 2026-12-18 | 新增「十二、社交互动模块（A 档）」：打卡点赞 / 路线收藏（幂等 set）+ `GET /api/me/favorites`；打卡与路线响应补充 `likeCount`、`liked`、`favoriteCount`、`favorited`；原十二~十三章顺延为十三~十四章。 |
| v1.4 | 2026-12-18 | 新增「十三、书友公开主页模块（B 档）」：`/api/users/{id}` 及其打卡 / 自建路线 / 收藏子列表；路线详情增加 `creatorId`、`creatorName`；原十三~十四章顺延为十四~十五章。明确「不做好友关系」，社交关系如需扩展只考虑单向关注。 |
| v1.5 | 2026-12-18 | 主页模块扩展为 B / C 两档：新增留言板 `GET/POST /api/users/{id}/messages`、`DELETE /api/users/{id}/messages/{messageId}`（不能给自己留言；删除仅限留言作者或留言板主人）；资料卡增加 `messageCount`。登录入口统一为 `/login`，`/admin/login` 降级为重定向。 |
| v1.6 | 2026-12-18 | `GET /api/works` 增加 `genre` 体裁筛选；作品列表 / 详情返回体补 `genre`（小说 / 散文 / 诗歌），管理端新增、编辑作品入参同步支持 `genre`，留空默认小说。 |
| v1.7 | 2026-12-19 | 补齐地图「城市」筛选维度（LC-04 / B-08）：`/api/locations`、`/api/locations/map` 生效 `city` 参数（与标签、作品取交集）；新增 `GET /api/locations/cities` 返回城市选项；点位列表 / 详情返回体补 `city`。 |
| v1.8 | 2026-12-19 | 书目与点位大规模扩充（`12_bulk_catalog.sql`：作品 6 → 50 部、点位 13 → 79 个、城市 7 → 27 个、省份 18 个、标签 19 → 21 条）：`GET /api/locations/cities` 返回体由 `string[]` 改为 `CityOptionVO[]`（`city` / `province` / `count`），供前端按省份两级分组；`/api/works` 体裁取值扩为 小说 / 散文 / 诗歌。 |
| v1.9 | 2026-12-19 | 筛选面板精简（`13_tag_more_dims.sql`：tag 新增 theme 乡土 / 人文 / 都市 / 科幻 与 genre 随笔，标签 21 → 26 条）：`GET /api/tags` 返回体补 `count`（关联的上线点位数），供前端取「热门前几个」与「更多」小窗按热度排序；`GET /api/locations/cities` 已含 `province`，前端据此按拼音首字母分组。 |
