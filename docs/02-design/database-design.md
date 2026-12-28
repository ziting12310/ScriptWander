# 数据库设计 DATABASE DESIGN

| 项目 | ScriptWander｜纸间行迹 |
|------|------------------------|
| 数据库 | MySQL 8.0（InnoDB，utf8mb4） |
| 版本 | v1.2 |
| 日期 | 2026-12-17 |

> 上游依据：[PRD](../01-requirements/PRD.md)、[GLOSSARY](../01-requirements/GLOSSARY.md)、[architecture.md](./architecture.md)

---

## 一、设计约定

| 项 | 规则 |
|----|------|
| 命名风格 | 表名、字段名统一小写下划线（snake_case），表名用单数 |
| 主键 | 统一 `id BIGINT UNSIGNED AUTO_INCREMENT` |
| 外键 | 物理外键，命名 `fk_表_字段`；删除策略默认 `RESTRICT` |
| 审计字段 | 业务表统一含 `created_at`、`updated_at` |
| 状态字段 | 用 `TINYINT` 存枚举值，字典在文档第四节说明 |
| 金额/坐标 | 经纬度用 `DECIMAL(10,7)`，不使用 FLOAT，避免精度误差 |
| 字符集 | 库表统一 `utf8mb4` / `utf8mb4_general_ci`，支持中文与 emoji |
| 删除策略 | 作品、点位、用户用状态字段表示上下架/封禁，不做物理删除；投稿、打卡不做物理删除 |
| 时间 | 统一 `DATETIME`，由应用层或数据库默认值写入 |

---

## 二、实体关系（ER）

### 2.1 文字描述

1. **用户（app_user）** 是平台主体，角色分为书友 `READER` 与管理员 `ADMIN`。一个用户可提交多条投稿、可产生多条打卡记录、可创建多条路线草稿。
2. **作品（work）** 是点位与投稿的归类载体。一部作品可收到多条投稿，可关联多个点位，也可作为路线的归属。
3. **投稿（submission）** 由某用户针对某部作品发起，包含名称、经纬度、投稿理由、描述；一条投稿可附带多张佐证图（submission_image）。
4. **点位（location）** 在投稿审核通过后生成，与投稿是一对零/一关系（一条投稿最多生成一个点位）。点位来源分为用户投稿与官方创建。
5. **作品与点位是多对多关系**，通过 **location_work** 关联，支持"一个点位对应多部作品"（如跨作品取景地）。
6. **打卡（checkin）** 由用户针对某个已上线点位发起，必须至少一张现场图片（checkin_image）；一条点位可被多名用户打卡，一名用户可打卡多个点位。**打卡仅锚定单点位，不产生与路线绑定的打卡记录**。
7. **路线（route）** 是点位的有序编排层，按人工指定顺序组合若干已上线点位（route_stop），本身不是打卡对象。官方路线由管理员维护，用户自建路线由书友提交并走与投稿相同的审核流程。
8. **路线完成度**由 service 层在查询时实时聚合：该书友对 route_stop 中每个有效 location 的 checkin 存在性统计（已完成 x / N），不持久化、不新增打卡类型。
9. **操作日志（operation_log）** 记录登录、投稿、审核、打卡、封禁、路线提交等关键动作，用于追溯。

### 2.2 ER 图

```mermaid
erDiagram
    APP_USER ||--o{ SUBMISSION : "提交"
    APP_USER ||--o{ CHECKIN : "打卡"
    APP_USER ||--o{ ROUTE : "创建（自建）"
    APP_USER ||--o{ OPERATION_LOG : "产生"
    WORK ||--o{ SUBMISSION : "接收投稿"
    WORK ||--o{ ROUTE : "归属"
    SUBMISSION ||--o{ SUBMISSION_IMAGE : "包含佐证图"
    SUBMISSION ||--o| LOCATION : "通过后生成"
    LOCATION ||--o{ LOCATION_WORK : "归属"
    WORK ||--o{ LOCATION_WORK : "包含"
    LOCATION ||--o{ CHECKIN : "被打卡"
    CHECKIN ||--o{ CHECKIN_IMAGE : "包含现场图"
    LOCATION ||--o{ LOCATION_TAG : "打标签"
    TAG ||--o{ LOCATION_TAG : "被引用"
    ROUTE ||--o{ ROUTE_STOP : "包含有序成员"
    LOCATION ||--o{ ROUTE_STOP : "被编入路线"
```

### 2.3 表清单

| # | 表名 | 中文名 | 必需性 | 说明 |
|---|------|--------|--------|------|
| 1 | app_user | 用户表 | 必需 | 书友与管理员 |
| 2 | work | 作品表 | 必需 | 小说作品 |
| 3 | submission | 投稿表 | 必需 | 带坐标与投稿理由 |
| 4 | submission_image | 投稿佐证图表 | 必需 | 一投稿多图 |
| 5 | location | 点位表 | 必需 | 审核通过后生成 |
| 6 | location_work | 点位-作品关联表 | 必需 | 支持多点位归属 |
| 7 | checkin | 打卡记录表 | 必需 | 含打卡时间 |
| 8 | checkin_image | 打卡现场图表 | 必需 | 一打卡多图 |
| 9 | route | 路线表 | 必需（MUST） | 已上线点位的有序编排层 |
| 10 | route_stop | 路线成员表 | 必需（MUST） | 路线与点位的有序关联 |
| 11 | operation_log | 操作日志表 | 可选 | 关键操作追溯 |
| 12 | tag | 标签表 | 可选 | 加分项：标签筛选 |
| 13 | location_tag | 点位-标签关联表 | 可选 | 加分项 |
| 14 | user_like | 点赞表 | 可选（A 档） | 点赞对象为打卡 |
| 15 | user_favorite | 路线收藏表 | 可选（A 档） | 收藏对象为已发布路线 |
| 16 | user_message | 留言表 | 可选（C 档） | 书友主页留言板 |

---

## 三、表结构

### 3.1 app_user（用户表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| username | VARCHAR(32) | 否 | — | UK | 登录名，唯一 |
| password | VARCHAR(100) | 否 | — | — | BCrypt 哈希，禁止明文 |
| email | VARCHAR(128) | 否 | — | UK | 邮箱，唯一 |
| avatar_url | VARCHAR(255) | 是 | NULL | — | 头像地址 |
| role | VARCHAR(16) | 否 | 'READER' | IDX | READER / ADMIN |
| status | TINYINT | 否 | 1 | IDX | 1 正常 / 0 封禁 |
| last_login_at | DATETIME | 是 | NULL | — | 最近登录时间 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |
| updated_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 更新时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| uk_user_username | UNIQUE | username | 用户名唯一 |
| uk_user_email | UNIQUE | email | 邮箱唯一 |
| idx_user_role | INDEX | role | 按角色筛选 |
| idx_user_status | INDEX | status | 封禁用户查询 |

---

### 3.2 work（作品表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| title | VARCHAR(128) | 否 | — | IDX | 书名 |
| author | VARCHAR(64) | 否 | — | IDX | 原作者 |
| cover_url | VARCHAR(255) | 是 | NULL | — | 封面图地址 |
| summary | TEXT | 是 | NULL | — | 作品简介 |
| genre | VARCHAR(16) | 否 | '小说' | — | 体裁：小说 / 散文 / 诗歌，书库按此筛选（v1.5 新增） |
| status | TINYINT | 否 | 1 | IDX | 1 上线 / 0 下架 |
| created_by | BIGINT UNSIGNED | 否 | — | FK | 创建管理员 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |
| updated_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 更新时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_work_created_by | FK | created_by → app_user.id | 创建人 |
| idx_work_title | INDEX | title | 关键词检索（书名） |
| idx_work_author | INDEX | author | 按作者检索 |
| idx_work_status | INDEX | status | 上架作品列表 |

> 检索使用 `LIKE '%关键词%'` 时普通索引不生效，数据量小可接受；如需优化可改前缀索引或全文索引。

---

### 3.3 submission（投稿表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| user_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 投稿人 |
| work_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 所属作品 |
| name | VARCHAR(64) | 否 | — | — | 点位名称 |
| latitude | DECIMAL(10,7) | 否 | — | IDX | 纬度，-90 ~ 90 |
| longitude | DECIMAL(10,7) | 否 | — | IDX | 经度，-180 ~ 180 |
| reason | VARCHAR(500) | 否 | — | — | 投稿理由（与作品情节对应关系） |
| description | TEXT | 是 | NULL | — | 详细描述 |
| status | TINYINT | 否 | 0 | IDX | 0 待审核 / 1 通过 / 2 拒绝 / 3 撤回 |
| review_comment | VARCHAR(500) | 是 | NULL | — | 审核意见，拒绝时必填 |
| reviewer_id | BIGINT UNSIGNED | 是 | NULL | FK | 审核人 |
| reviewed_at | DATETIME | 是 | NULL | — | 审核时间 |
| idempotency_token | VARCHAR(64) | 否 | — | UK | 幂等标识，防重复提交 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | IDX | 提交时间 |
| updated_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 更新时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_submission_user | FK | user_id → app_user.id | 投稿人 |
| fk_submission_work | FK | work_id → work.id | 所属作品 |
| fk_submission_reviewer | FK | reviewer_id → app_user.id | 审核人 |
| uk_submission_token | UNIQUE | idempotency_token | 幂等去重 |
| idx_submission_user_status | INDEX | (user_id, status) | 我的投稿 + 状态筛选 |
| idx_submission_status_created | INDEX | (status, created_at) | 待审核队列排序 |
| idx_submission_geo | INDEX | (latitude, longitude) | 坐标相近查询（重复校验） |

**约束**

| 名称 | 类型 | 内容 |
|------|------|------|
| ck_submission_lat | CHECK | latitude BETWEEN -90 AND 90 |
| ck_submission_lng | CHECK | longitude BETWEEN -180 AND 180 |
| ck_submission_status | CHECK | status IN (0,1,2,3) |

---

### 3.4 submission_image（投稿佐证图表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| submission_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 所属投稿 |
| url | VARCHAR(255) | 否 | — | — | 图片访问地址 |
| sort_order | INT | 否 | 0 | — | 展示顺序 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_subimg_submission | FK | submission_id → submission.id | 级联删除随投稿 |
| idx_subimg_submission | INDEX | submission_id | 按投稿查图 |

---

### 3.5 location（点位表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| name | VARCHAR(64) | 否 | — | IDX | 点位名称 |
| latitude | DECIMAL(10,7) | 否 | — | IDX | 纬度 |
| longitude | DECIMAL(10,7) | 否 | — | IDX | 经度 |
| reason | VARCHAR(500) | 否 | — | — | 投稿理由（继承自投稿） |
| description | TEXT | 是 | NULL | — | 点位描述 |
| cover_url | VARCHAR(255) | 是 | NULL | — | 展示图 |
| source_type | TINYINT | 否 | 1 | IDX | 1 用户投稿 / 2 官方创建 |
| submitter_id | BIGINT UNSIGNED | 是 | NULL | FK | 投稿人（官方创建可为空） |
| submission_id | BIGINT UNSIGNED | 是 | NULL | FK, UK | 来源投稿，一对一 |
| status | TINYINT | 否 | 1 | IDX | 1 上线 / 0 下架 |
| checkin_count | INT UNSIGNED | 否 | 0 | — | 累计打卡次数 |
| city | VARCHAR(32) | 是 | NULL | IDX | 所在城市 / 地区，地图城市维度筛选依据（v1.6 新增，脚本 `11_location_city.sql`） |
| province | VARCHAR(32) | 是 | NULL | — | 所属省份 / 直辖市，城市筛选按省份两级分组的依据（v1.7 新增，脚本 `12_bulk_catalog.sql`） |
| hotness | INT UNSIGNED | 否 | 0 | IDX | 热度值（打卡权重计算） |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |
| updated_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 更新时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_location_submitter | FK | submitter_id → app_user.id | 投稿人 |
| fk_location_submission | FK | submission_id → submission.id | 来源投稿 |
| uk_location_submission | UNIQUE | submission_id | 一条投稿最多生成一个点位 |
| idx_location_status | INDEX | status | 上线点位列表 |
| idx_location_geo | INDEX | (latitude, longitude) | 地图范围查询 |
| idx_location_name | INDEX | name | 名称检索 |
| idx_location_hotness | INDEX | hotness | 热门点位排序 |

**约束**

| 名称 | 类型 | 内容 |
|------|------|------|
| ck_location_lat | CHECK | latitude BETWEEN -90 AND 90 |
| ck_location_lng | CHECK | longitude BETWEEN -180 AND 180 |
| ck_location_status | CHECK | status IN (0,1) |

---

### 3.6 location_work（点位-作品关联表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| location_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 点位 |
| work_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 作品 |
| is_primary | TINYINT | 否 | 1 | — | 1 主属作品 / 0 关联作品 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_lw_location | FK | location_id → location.id | 点位 |
| fk_lw_work | FK | work_id → work.id | 作品 |
| uk_lw_location_work | UNIQUE | (location_id, work_id) | 防止重复关联 |
| idx_lw_work | INDEX | work_id | 作品详情页查点位 |

---

### 3.7 checkin（打卡记录表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| user_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 打卡用户 |
| location_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 打卡点位 |
| content | VARCHAR(500) | 是 | NULL | — | 文字感想（可选） |
| status | TINYINT | 否 | 1 | IDX | 1 正常 / 0 隐藏 |
| like_count | INT UNSIGNED | 否 | 0 | — | 点赞数（冗余计数，与 user_like 明细同事务增减） |
| checkin_time | DATETIME | 否 | CURRENT_TIMESTAMP | IDX | 打卡时间 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_checkin_user | FK | user_id → app_user.id | 打卡用户 |
| fk_checkin_location | FK | location_id → location.id | 打卡点位 |
| idx_checkin_location_time | INDEX | (location_id, checkin_time) | 点位详情页"近期打卡"倒序 |
| idx_checkin_user_time | INDEX | (user_id, checkin_time) | 个人中心"我的打卡"倒序 |
| ck_checkin_status | CHECK | status IN (0,1) |

> 同一用户可对同一点位多次打卡（如不同日期再次到访），因此不设唯一约束；如需"每日一次"可在 service 层按日期校验。

---

### 3.8 checkin_image（打卡现场图表）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| checkin_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 所属打卡记录 |
| url | VARCHAR(255) | 否 | — | — | 图片地址 |
| sort_order | INT | 否 | 0 | — | 展示顺序 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_cimg_checkin | FK | checkin_id → checkin.id | 随打卡记录删除 |
| idx_cimg_checkin | INDEX | checkin_id | 按打卡查图 |

> 业务上"打卡至少一张图"由服务端校验保证：一条 checkin 必须存在 ≥1 条 checkin_image，否则事务回滚。

---

### 3.9 route（路线表）

> 路线是「点位的有序编排层」，**不是打卡对象**：本表不存在 `checkin_id` 或独立打卡记录，完成度由 service 层基于 checkin 实时聚合（已完成 x / N）。

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| name | VARCHAR(128) | 否 | — | IDX | 路线名称 |
| work_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 归属作品 |
| summary | VARCHAR(500) | 是 | NULL | — | 背景介绍 |
| cover_url | VARCHAR(255) | 是 | NULL | — | 路线封面图（可选） |
| source_type | TINYINT | 否 | 1 | IDX | 1 官方路线 / 2 用户自建 |
| creator_id | BIGINT UNSIGNED | 是 | NULL | FK | 自建创建人（官方路线可为空） |
| status | TINYINT | 否 | 0 | IDX | 0 草稿 / 1 待审核 / 2 已发布 / 3 审核拒绝 / 4 已撤回 / 5 已下架 |
| stop_count | INT UNSIGNED | 否 | 0 | — | 成员数冗余（写入时同步维护） |
| favorite_count | INT UNSIGNED | 否 | 0 | — | 收藏数（冗余计数，与 user_favorite 明细同事务增减） |
| review_comment | VARCHAR(500) | 是 | NULL | — | 审核意见（拒绝时必填） |
| reviewer_id | BIGINT UNSIGNED | 是 | NULL | FK | 审核人 |
| reviewed_at | DATETIME | 是 | NULL | — | 审核时间 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | IDX | 创建时间 |
| updated_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 更新时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_route_work | FK | work_id → work.id | 归属作品 |
| fk_route_creator | FK | creator_id → app_user.id | 自建创建人 |
| fk_route_reviewer | FK | reviewer_id → app_user.id | 审核人 |
| idx_route_status | INDEX | status | 已发布路线列表 |
| idx_route_work_status | INDEX | (work_id, status) | 作品详情页列出该作品路线 |
| idx_route_creator_status | INDEX | (creator_id, status) | 个人中心"我的路线"草稿区 |
| idx_route_name | INDEX | name | 路线名称检索 |

**约束**

| 名称 | 类型 | 内容 |
|------|------|------|
| ck_route_status | CHECK | status IN (0,1,2,3,4,5) |
| ck_route_source | CHECK | source_type IN (1,2) |

> 状态枚举与投稿保持一致的业务语义：草稿（用户未提交）→ 待审核 → 已发布；拒绝/撤回保留可查看。官方路线由管理员直接创建即 `status=2 已发布`、`source_type=1`，不经过审核队列。

---

### 3.10 route_stop（路线成员表）

> 记录路线与点位的有序关联，`stop_order` 即人工指定的探访顺序。同一点位可出现在多条路线中。

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| route_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 所属路线 |
| location_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 成员点位（仅可选已上线点位） |
| stop_order | INT | 否 | — | — | 探访顺序，从 1 开始 |
| note | VARCHAR(255) | 是 | NULL | — | 该站备注（如"建议停留 30 分钟"） |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_stop_route | FK | route_id → route.id | 级联删除随路线 |
| fk_stop_location | FK | location_id → location.id | 点位被引用时 RESTRICT，下架由 service 处理 |
| uk_stop_route_order | UNIQUE | (route_id, stop_order) | 同一路线内序号不重复 |
| uk_stop_route_location | UNIQUE | (route_id, location_id) | 同一路线内同一点位不重复 |
| idx_stop_location | INDEX | location_id | 反向查"该点位被哪些路线收录" |

**关键规则**

| 规则 | 说明 |
|------|------|
| 只允许上线点位入稿 | service 层在写入 route_stop 前校验 `location.status = 1`；未上线点位不可选（对应 PRD EX-08） |
| 成员数下限 | 路线提交发布时，有效成员 ≥ 2 才允许 status 进入"待审核/已发布"；不足 2 时阻止提交（对应 PRD EX-09） |
| 点位下架联动 | location 下架（status=0）时，service 在计算路线进度时将其从 N 中剔除；route_stop 行保留不删除，便于恢复后还原 |
| 完成度实时聚合 | 查询时 `N = count(route_stop WHERE location 仍上线)`；`x = count(route_stop JOIN checkin ON user_id=? AND checkin.location_id=route_stop.location_id AND checkin.status=1)`；不持久化 x/N |

---

### 3.11 operation_log（操作日志表，可选）

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| user_id | BIGINT UNSIGNED | 是 | NULL | FK, IDX | 操作人 |
| action | VARCHAR(32) | 否 | — | IDX | LOGIN / SUBMIT / REVIEW / CHECKIN / BAN / ROUTE |
| target_type | VARCHAR(32) | 是 | NULL | — | 目标类型 |
| target_id | BIGINT UNSIGNED | 是 | NULL | — | 目标 ID |
| detail | VARCHAR(500) | 是 | NULL | — | 摘要 |
| ip | VARCHAR(45) | 是 | NULL | — | 客户端 IP |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | IDX | 发生时间 |

---

### 3.12 tag / location_tag（可选，加分项）

**tag**

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| name | VARCHAR(32) | 否 | — | UK | 标签名，如"茶馆""码头" |
| category | VARCHAR(16) | 否 | 'theme' | IDX | 标签分类：theme 题材 / scene 场景 / genre 体裁 / dynasty 年代。四类固定枚举，前端筛选抽屉按此分组，新增标签只需插数据 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

**location_tag**

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| location_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 点位 |
| tag_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 标签 |

约束：`UNIQUE (location_id, tag_id)`。

---

### 3.13 user_like（点赞表，A 档）

> 点赞对象固定为打卡（`target_type = 'checkin'`），保留 `target_type` 便于后续扩展到其他对象。

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| user_id | BIGINT UNSIGNED | 否 | — | FK | 点赞用户 |
| target_type | VARCHAR(16) | 否 | 'checkin' | UK, IDX | 点赞目标类型 |
| target_id | BIGINT UNSIGNED | 否 | — | UK, IDX | 目标 ID（当前为 checkin.id） |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | — | 点赞时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_like_user | FK | user_id → app_user.id | 随用户删除 |
| uk_like_user_target | UNIQUE | (user_id, target_type, target_id) | 同一用户对同一目标只能点一次 |
| idx_like_target | INDEX | (target_type, target_id) | 按目标统计 / 批量查"我是否点赞" |

> 业务规则：允许给自己的打卡点赞（service 层不做自赞限制）；`checkin.like_count` 与明细在同一事务内 +1 / -1，且减号一侧用 `GREATEST(x-1, 0)` 兜底。

---

### 3.14 user_favorite（路线收藏表，A 档）

> 收藏对象固定为已发布路线（`route.status = 2`）；下架后明细保留，列表不再展示。

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| user_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 收藏用户 |
| route_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 收藏路线 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | IDX | 收藏时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_fav_user | FK | user_id → app_user.id | 随用户删除 |
| fk_fav_route | FK | route_id → route.id | 随路线删除 |
| uk_fav_user_route | UNIQUE | (user_id, route_id) | 同一路线只收藏一次 |
| idx_fav_user_time | INDEX | (user_id, created_at) | "我的收藏"按时间倒序 |
| idx_fav_route | INDEX | route_id | 按路线统计收藏数 |

---

### 3.15 user_message（留言表，C 档）

> 书友主页的留言板：一条留言 = 一个作者写给一个留言板主人。留言不支持编辑，只支持删除。

| 字段 | 类型 | 允许空 | 默认 | 键/索引 | 说明 |
|------|------|:------:|------|---------|------|
| id | BIGINT UNSIGNED | 否 | 自增 | PK | 主键 |
| target_user_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 被留言的书友（留言板主人） |
| author_id | BIGINT UNSIGNED | 否 | — | FK, IDX | 留言人 |
| content | VARCHAR(300) | 否 | — | — | 留言内容（1~300 字） |
| status | TINYINT | 否 | 1 | — | 1 正常 / 0 隐藏（违规处理用，用户端只查 1） |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | IDX | 留言时间 |

**索引与约束**

| 名称 | 类型 | 字段 | 说明 |
|------|------|------|------|
| fk_msg_target | FK | target_user_id → app_user.id | 随留言板主人删除 |
| fk_msg_author | FK | author_id → app_user.id | 随留言人删除 |
| idx_msg_target_time | INDEX | (target_user_id, created_at) | 留言板按时间倒序分页 |
| idx_msg_author | INDEX | author_id | 按作者追溯留言 |

> 业务规则：不能给自己留言（service 层 400）；删除权限只有「留言作者本人」与「留言板主人」，其余 403；`status=0` 为隐藏态，仅后端/管理员使用。

---

## 四、状态字典

| 字段 | 值 | 含义 | 说明 |
|------|----|------|------|
| app_user.status | 1 | 正常 | 可登录、可操作 |
| app_user.status | 0 | 封禁 | 无法登录；历史投稿/打卡保留 |
| app_user.role | READER | 普通书友 | 可投稿、打卡 |
| app_user.role | ADMIN | 管理员 | 可审核、维护、封禁 |
| work.status | 1 | 上线 | 用户端可见 |
| work.status | 0 | 下架 | 用户端不可见 |
| submission.status | 0 | 待审核 | 进入审核队列 |
| submission.status | 1 | 审核通过 | 已生成上线点位 |
| submission.status | 2 | 审核拒绝 | 必须含审核意见 |
| submission.status | 3 | 已撤回 | 投稿人主动撤回 |
| location.status | 1 | 上线 | 可展示、可打卡 |
| location.status | 0 | 下架 | 用户端不可见，不可打卡 |
| location.source_type | 1 | 用户投稿 | 由审核通过生成 |
| location.source_type | 2 | 官方创建 | 管理员直接创建 |
| checkin.status | 1 | 正常 | 正常展示 |
| checkin.status | 0 | 隐藏 | 违规内容被隐藏 |
| route.source_type | 1 | 官方路线 | 管理员维护，直接发布 |
| route.source_type | 2 | 用户自建 | 书友创建，需审核 |
| route.status | 0 | 草稿 | 书友自建未提交 |
| route.status | 1 | 待审核 | 自建路线已提交，等待管理员审核 |
| route.status | 2 | 已发布 | 对普通用户可见 |
| route.status | 3 | 审核拒绝 | 需含审核意见 |
| route.status | 4 | 已撤回 | 创建人主动撤回 |
| route.status | 5 | 已下架 | 管理员下架，用户端不可见 |

---

## 五、关键数据规则

| 规则 | 说明 |
|------|------|
| 审核通过原子性 | 更新 submission + 插入 location + 插入 location_work 处于同一事务，任一失败全部回滚 |
| 不产生半成品| submission 必须至少有 1 张 submission_image 才允许提交；checkin 必须至少有 1 张 checkin_image 才允许落库 |
| 幂等 | submission.idempotency_token 唯一索引拦截重复提交 |
| 计数原子性 | `UPDATE location SET checkin_count = checkin_count + 1 WHERE id = ?`，避免读写竞争 |
| 封禁不删数据 | 封禁仅改 app_user.status，历史内容保留可见（投稿人显示为已封禁用户） |
| 下架点位 | location.status = 0；其历史打卡记录保留，但点位详情页不可访问 |
| 路线进度实时聚合 | 不持久化 x/N；查询时按"route_stop 中 location 仍上线"为 N、"本人对这些 location 存在 status=1 的 checkin"为 x；路线本身不产生打卡记录 |
| 路线成员有效性 | route_stop 只允许引用 location.status=1 的点位；写入前 service 校验，未上线点位候选列表不出现 |
| 路线成员数下限 | route 提交发布（status 0→1）或管理员创建发布（status→2）时，有效成员 ≥ 2，否则拒绝（EX-09） |
| 坐标校验 | 经纬度由 CHECK 约束 + 服务端双重校验 |

---

## 六、容量与性能估算（课程范围）

| 表 | 预估数据量 | 说明 |
|----|------------|------|
| app_user | 千级 | 演示环境数百 |
| work | 百级 | 演示 3~10 部 |
| location | 千级 | 演示 20~100 个 |
| submission | 万级以内 | 含历史 |
| checkin | 十万级以内 | 演示数百 |
| route | 百级 | 演示 2~5 条官方 + 若干自建 |
| route_stop | 千级以内 | 每路线 3~10 站 |
| user_like | 十万级以内 | 演示数百 |
| user_favorite | 万级以内 | 演示数十 |
| user_message | 万级以内 | 演示数十 |

- 列表页统一分页（默认 10 条/页，最大 50）
- 地图页一次最多返回 500 个点位摘要，超出按视野范围查询
- 热点查询（热门作品/点位）可在后续引入 Redis 缓存

---

## 变更记录

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| v1.0 | 2026-12-17 | 初版：11 张表（8 必需 + 3 可选），含 ER 描述、索引、约束、状态字典。 |
| v1.1 | 2026-12-17 | tag 表增加 `category` 字段，支持题材 / 朝代 / 体裁三类筛选（配合地图优先 UI）。 |
| v1.2 | 2026-12-17 | 新增 route / route_stop 两张表（MUST），定义"路线 = 点位有序编排层、非打卡对象"；ER 图、表清单、状态字典、关键数据规则、容量估算同步刷新；operation_log.action 增加 ROUTE 动作。 |
| v1.3 | 2026-12-18 | 新增社交层（A 档，增量脚本 `08_social_tables.sql`）：`user_like` 点赞表、`user_favorite` 路线收藏表，并为 `checkin` / `route` 增加 `like_count` / `favorite_count` 冗余计数；表清单、状态字典、容量估算同步刷新。 |
| v1.4 | 2026-12-18 | 新增留言表 `user_message`（C 档，增量脚本 `09_user_message.sql`）：一条留言归属「留言板主人 + 留言人」，不支持编辑、删除仅限作者或板主；表清单、容量估算同步刷新。 |
| v1.5 | 2026-12-18 | 增量脚本 `10_tag_taxonomy_and_real_data.sql`：tag.category 口径改为四类：theme 题材 / scene 场景 / genre 体裁 / dynasty 年代（书店由 genre 纠正为 scene），标签由 3 条扩到 19 条；`work` 增 `genre` 字段支持书库按体裁筛选；同时修正 2 条早期导入丢字的脏数据（location#5 → 洪安古镇老街、work#3 → 湘行散记），补 4 部真实作品与 5 个真实点位。 |
| v1.6 | 2026-12-19 | 增量脚本 `11_location_city.sql`：`location` 增 `city` 字段 + `idx_location_city` 索引，13 个点位按实际所在地回填（湘西 / 重庆 / 南京 / 上海 / 北京 / 哈尔滨 / 怀化），支撑地图城市维度筛选。 |
| v1.7 | 2026-12-19 | 增量脚本 `12_bulk_catalog.sql`：`location` 增 `province`；新增 45 部真实作品（作品 6 → 50 部，体裁扩出「诗歌」）与 66 个真实点位（点位 13 → 79 个，覆盖 18 个省份 / 27 个城市），每个点位均挂 4 个标签并关联主属作品；`tag` 补 2 条：桥（scene）、诗歌（genre），标签 19 → 21 条。 |
| v1.8 | 2026-12-19 | 增量脚本 `13_tag_more_dims.sql`：`tag` 增 theme 乡土 / 人文 / 都市 / 科幻 与 genre 随笔（21 → 26 条）；按既有标签派生主题（田园 → 乡土、旧居/书店 → 人文、市井/夜游 → 都市）；3 部随笔性作品的 `work.genre` 由散文改为随笔（扬州的夏日 / 云南看云 / 浮生六记），对应点位体裁标签同步为随笔。科幻暂无点位，前端置灰不可选。 |
