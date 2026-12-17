# 接口规范 API SPEC

| 项目 | ScriptWander｜纸间行迹 |
|------|------------------------|
| 风格 | RESTful（JSON over HTTPS） |
| 版本 | v1.0 |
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
| `/api/auth/logout` | POST | 登录 | — | — | 204 | 前端清除 token |
| `/api/auth/me` | GET | 登录 | — | `id, username, email, avatarUrl, role` | 200 / 401 | 获取当前登录人 |
| `/api/me` | GET | 登录 | — | 同上 | 200 / 401 | 个人中心基本信息 |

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
| `/api/works` | GET | 游客 | `keyword` 可选、`sort` 可选（latest/hot）、`page`、`size` | 作品列表：`id, title, author, coverUrl, summary, locationCount` | 200 | 作品列表，仅返回上线作品 |
| `/api/works/{id}` | GET | 游客 | 路径 `id` | `id, title, author, coverUrl, summary, locations[]` | 200 / 404 | 作品详情，含上线点位摘要 |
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
| `/api/locations` | GET | 游客 | `workId, keyword, tagId, tags, city, bbox, sort（hot/new）, page, size` | 点位列表：`id, name, latitude, longitude, coverUrl, checkinCount, works[]` | 200 | 点位列表，仅上线点位 |
| `/api/locations/{id}` | GET | 游客 | 路径 `id` | `id, name, latitude, longitude, reason, description, coverUrl, works[], checkinCount, recentCheckins[]` | 200 / 404 | 点位详情，含近期打卡摘要（最多 5 条），点位下架返回 404 |
| `/api/locations/map` | GET | 游客 | `workId`、`tags` 可选；`bbox` 可选（minLng,minLat,maxLng,maxLat） | `[{ id, name, latitude, longitude, checkinCount, sourceType, tags[] }]` | 200 / 400 | 地图标记点，单次最多 500 个 |
| `/api/locations/hot` | GET | 游客 | `limit` 默认 6 | 点位列表 | 200 | 首页热门点位 |
| `/api/locations/{id}/checkins` | GET | 游客 | `page, size` | 打卡列表：`id, content, checkinTime, images[], user{ id, username, avatarUrl }` | 200 / 404 | 点位详情页"近期打卡"，时间倒序 |

### 4.2 管理端

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/locations` | GET | ADMIN | `keyword, workId, status, page, size` | 点位列表（含下架） | 200 | 点位管理列表 |
| `/api/admin/locations/{id}` | PUT | ADMIN | `name, latitude, longitude, description, coverUrl` | — | 200 / 400 / 404 | 修正点位信息 |
| `/api/admin/locations/{id}/status` | PATCH | ADMIN | `status` 1/0 | — | 200 / 404 | 上线 / 下架点位 |
| `/api/admin/locations/{id}/official` | PATCH | ADMIN | `sourceType` 固定 2 | — | 200 / 404 | 标记为官方点位 |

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
| `/api/locations/{id}/checkins` | GET | 游客 | `page, size` | 打卡列表 | 200 / 404 | 同四、4.1 表格 |
| `/api/me/checkins` | GET | 登录 | `page, size` | 打卡列表（含点位名称、作品名） | 200 | 个人中心"我的打卡" |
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

## 八、用户管理模块（管理端）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/users` | GET | ADMIN | `keyword, status, role, page, size` | 用户列表：`id, username, email, role, status, createdAt, lastLoginAt` | 200 | 用户管理列表 |
| `/api/admin/users/{id}/status` | PATCH | ADMIN | `status` 1/0 | — | 200 / 404 | 封禁 / 解禁；封禁后其 token 失效 |
| `/api/admin/users/{id}/records` | GET | ADMIN | `type（submission/checkin）`、`page, size` | 对应记录列表 | 200 / 404 | 查看用户行为记录 |

---

## 九、统计模块（管理端）

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/admin/stats/overview` | GET | ADMIN | — | `workCount, locationCount, userCount, checkinCount, pendingCount` | 200 | 后台概览卡片 |
| `/api/admin/stats/checkins/trend` | GET | ADMIN | `months` 默认 6 | `[{ month, count }]` | 200 | 月度打卡趋势（加分项） |

---

## 十、文件模块

| 路径 | 方法 | 权限 | 入参 | 出参 | 状态码 | 说明 |
|------|------|------|------|------|--------|------|
| `/api/files/images` | POST | 登录 | `multipart/form-data`，字段 `file` | `{ url, name, size }` | 201 / 400 / 413 | 上传单张图片；仅 jpg/png/webp，≤5MB |
| `/api/files/images/batch` | POST | 登录 | 字段 `files`（≤5 个） | `[{ url, name, size, success }]` | 201 / 400 | 批量上传，返回逐张结果，便于单张重试 |

---

## 十一、接口与需求对照

| 需求编号 | 覆盖接口 |
|----------|----------|
| AC-01 ~ AC-05 | `/api/auth/register`、`/api/auth/login`、`/api/auth/logout`、`/api/auth/me` |
| WK-01 ~ WK-04 | `GET /api/works`、`GET /api/works/{id}`、`GET /api/works/hot` |
| LC-01 ~ LC-05 | `GET /api/locations`、`/api/locations/{id}`、`/api/locations/map`、`/api/locations/hot` |
| SB-01 ~ SB-11 | `POST /api/submissions`、`GET /api/submissions/mine`、`/withdraw`、`/similar` |
| AR-01 ~ AR-09 | `GET /api/admin/submissions`、详情、`/approve`、`/reject`、`/batch-review` |
| CI-01 ~ CI-05 | `POST /api/locations/{id}/checkins`、`GET /api/locations/{id}/checkins`、`/api/me/checkins` |
| PF-01 ~ PF-03 | `/api/me`、`/api/submissions/mine`、`/api/me/checkins`、`/api/me/stats` |
| AU-01 ~ AU-03 | `/api/admin/users`、`/status`、`/records` |
| AO-01 | `/api/admin/stats/overview`、`/checkins/trend` |
| NFR-S04 | `/api/files/images`、`/api/files/images/batch` |

---

## 十二、通用错误示例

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
