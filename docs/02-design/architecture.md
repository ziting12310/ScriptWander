# 系统架构设计 ARCHITECTURE

| 项目 | ScriptWander｜纸间行迹 |
|------|------------------------|
| 文档类型 | 系统架构设计 |
| 技术栈 | Spring Boot + Vue3 前后端分离 |
| 版本 | v1.1 |
| 日期 | 2026-12-17 |

> 上游依据：[PRD](../01-requirements/PRD.md)、[USER_STORIES](../01-requirements/USER_STORIES.md)、[GLOSSARY](../01-requirements/GLOSSARY.md)

---

## 一、设计目标与约束

| 类别 | 内容 |
|------|------|
| 业务目标 | 支撑"投稿 → 审核 → 点位上线 → 打卡 → 记录展示 → 沿路线聚合进度"完整闭环 |
| 角色约束 | 游客只读；书友可投稿、打卡、自建路线草稿；管理员可审核、维护作品与点位、维护官方路线、封禁用户 |
| 课程约束 | 单人/小组可完成，无需微服务、消息队列等重型中间件 |
| 技术约束 | 前后端分离，后端 Spring Boot，前端 Vue3，数据库 MySQL |
| 非功能约束 | 接口平均响应 ≤ 500ms，支持 ≥ 100 并发，密码加密存储，写操作必须鉴权 |

---

## 二、技术栈

| 层次 | 技术 / 组件 | 版本建议 | 用途 | 选型理由 |
|------|-------------|----------|------|----------|
| 前端框架 | Vue 3 | 3.4+ | SPA 页面渲染 | 组合式 API，生态成熟，课程通用 |
| 构建工具 | Vite | 5.x | 开发服务器与打包 | 启动快、配置简单 |
| 前端语言 | TypeScript | 5.x | 类型约束 | 降低接口字段误用 |
| 状态管理 | Pinia | 2.x | 登录态、用户信息、全局字典 | 官方推荐，轻量 |
| 路由 | Vue Router | 4.x | 页面路由与权限守卫 | 与 Vue3 配套 |
| UI 组件库 | Element Plus | 2.x | 表格、表单、弹窗、上传 | 后台管理页面开箱即用 |
| 图表 | ECharts | 5.x | 后台数据概览 | 课程常用，配置灵活 |
| 地图 | 高德地图 JS API / Leaflet | — | 点位地图展示 | 通过适配层封装，可替换 |
| HTTP 客户端 | Axios | 1.x | 请求封装、拦截器 | 统一处理 token 与错误 |
| 后端框架 | Spring Boot | 3.2.x | Web、依赖注入、事务 | 主流全栈方案 |
| 后端语言 | Java | 17 | 业务实现 | Spring Boot 3 最低要求 |
| 安全 | Spring Security + JWT | 6.x / jjwt 0.12 | 登录鉴权、角色校验 | 无状态，适配前后端分离 |
| 持久层 | MyBatis-Plus | 3.5.x | CRUD、分页、条件构造 | 减少样板 SQL |
| 数据库 | MySQL | 8.0 | 业务数据存储 | 课程环境普及 |
| 连接池 | HikariCP | 内置 | 数据库连接管理 | Spring Boot 默认 |
| 文件存储 | 本地磁盘 + 静态映射（可扩展 OSS） | — | 佐证图、打卡图、封面 | 课程环境无需云服务，接口层做存储抽象 |
| 参数校验 | Spring Validation | 内置 | 请求参数与业务规则校验 | 与全局异常处理配合 |
| 接口文档 | SpringDoc OpenAPI | 2.x | 自动生成接口说明 | 便于答辩演示 |
| 构建/部署 | Maven + Nginx | 3.9 / 1.24 | 打包与反向代理 | 常规部署组合 |

> 缓存（Redis）为可选项，仅在需要提高热门作品/点位查询性能时引入，非必做范围。

---

## 三、分层架构

```
┌──────────────────────────────────────────────────────────────┐
│  表现层（浏览器）                                             │
│  Vue3 SPA：页面组件 / 路由 / Pinia / Axios 封装 / 地图组件     │
└───────────────────────────┬──────────────────────────────────┘
                            │ HTTPS + JSON
┌───────────────────────────▼──────────────────────────────────┐
│  接口层 controller                                           │
│  参数接收与校验、登录态解析、权限注解、统一响应封装            │
├──────────────────────────────────────────────────────────────┤
│  应用层 service                                               │
│  业务编排：投稿提交、审核流转、打卡写入、封禁、统计            │
│  事务边界、幂等校验、状态机控制                                │
├──────────────────────────────────────────────────────────────┤
│  领域层 domain（实体 / 枚举 / 业务规则）                       │
│  User / Work / Location / Submission / CheckIn / Route / RouteStop │
│  SubmissionStatus、LocationStatus、UserStatus、RouteStatus    │
├──────────────────────────────────────────────────────────────┤
│  数据访问层 mapper（MyBatis-Plus）                             │
│  单表 CRUD、条件查询、分页、关联查询                          │
├──────────────────────────────────────────────────────────────┤
│  基础设施 infra                                               │
│  MySQL、文件存储、地图坐标工具、JWT、全局异常、日志            │
└──────────────────────────────────────────────────────────────┘
```

### 3.1 分层职责与禁止事项

| 层 | 职责 | 禁止事项 |
|----|------|----------|
| controller | 接收请求、参数校验、调用 service、返回统一结果 | 不写业务判断、不直接访问 mapper |
| service | 业务规则、事务、状态流转、跨表编排 | 不接收 HttpServletRequest、不返回前端视图对象 |
| domain | 实体、枚举、值对象、领域校验 | 不含框架注解以外的业务逻辑 |
| mapper | 数据读写 | 不写业务分支 |
| infra | 技术实现（存储、鉴权、异常、日志） | 不感知具体业务页面 |

---

## 四、模块划分

| 模块 | 后端包 | 前端目录 | 核心职责 | 关联需求 |
|------|--------|----------|----------|----------|
| 认证模块 | `module.auth` | `views/auth` | 注册、登录、退出、当前用户信息 | AC-01 ~ AC-03 |
| 作品模块 | `module.work` | `views/work` | 作品列表、详情、搜索；后台增改与上下架 | WK-01 ~ WK-04、AW-01 ~ AW-03 |
| 点位模块 | `module.location` | `views/location` | 地图点位、点位详情、筛选与搜索 | LC-01 ~ LC-05 |
| 投稿模块 | `module.submission` | `views/submission` | 投稿提交、我的投稿、撤回、失败重试 | SB-01 ~ SB-11 |
| 审核模块 | `module.review` | `views/admin/review` | 待审列表、详情、通过/拒绝、批量审核 | AR-01 ~ AR-09 |
| 打卡模块 | `module.checkin` | `views/location`（内嵌） | 打卡表单、记录生成、记录查询 | CI-01 ~ CI-05 |
| 路线模块 | `module.route` | `views/route` | 路线列表 / 详情 / 进度聚合；自建草稿、提交；管理端维护官方路线与审核自建 | RT-01 ~ RT-06、AR-10 ~ AR-11 |
| 个人中心 | `module.profile` | `views/profile` | 我的投稿、我的打卡、我的路线、资料与统计 | PF-01 ~ PF-03 |
| 用户管理 | `module.admin.user` | `views/admin/user` | 用户列表、封禁/解禁、行为记录 | AU-01 ~ AU-03 |
| 统计模块 | `module.stats` | `views/admin/dashboard` | 概览卡片、待审数量、趋势图 | AO-01 |
| 文件模块 | `module.file` | 组件 `ImageUploader` | 图片上传、格式与大小校验、URL 返回 | NFR-S04 |
| 公共模块 | `common` | `utils` / `components` | 统一响应、异常、分页、鉴权、日志 | — |

---

## 五、关键设计决策

### 5.1 鉴权方案

| 项 | 方案 |
|----|------|
| 登录凭证 | JWT，前端存 localStorage，请求头 `Authorization: Bearer <token>` |
| 角色控制 | `READER` / `ADMIN` 两种角色；管理端接口统一 `/api/admin/**` 前缀并校验 ADMIN |
| 无状态 | 服务端不存 Session，便于前后端分离部署 |
| 封禁处理 | 封禁用户时记录状态；请求过滤器校验用户状态，封禁后旧 token 失效 |
| 密码 | BCrypt 加盐哈希存储 |

### 5.2 审核状态机

```
待审核(PENDING) ──通过──► 审核通过(APPROVED) ──► 生成上线点位
      │
      ├──拒绝(必填意见)──► 审核拒绝(REJECTED)
      └──投稿人撤回──────► 已撤回(WITHDRAWN)
```

- 状态流转只在 service 层集中实现，controller 不直接改状态字段
- 审核通过 = 更新 `submission.status` + 插入 `location` + 建立 `location_work` 关联，同一事务

### 5.3 幂等与重复提交

| 场景 | 方案 |
|------|------|
| 投稿重复点击 | 前端提交时生成 `idempotencyToken`，服务端唯一索引拦截，重复请求返回首次结果 |
| 打卡重复点击 | 前端按钮置灰 + 服务端 5 秒内同用户同点位重复请求视为一次 |
| 指标更新 | 打卡成功后在同一事务内对 `location.checkin_count` 自增 |
| 路线进度聚合 | **只读实时计算**，不持久化 x/N；路线本身不产生打卡事务，不参与幂等 |

### 5.4 路线模块关键设计

| 项 | 方案 |
|----|------|
| 路线定位 | 路线是点位的有序编排层，**不是打卡对象**：service 不提供"对路线打卡"接口，不新增与 route 绑定的 checkin 记录 |
| 进度聚合 | 查询路线详情 / 我的路线时，service 在内存中按 `route_stop JOIN checkin` 实时统计 x / N；N 自动剔除已下架成员 |
| 成员写入 | 仅允许 `location.status=1` 的点位加入 route_stop；未上线点位不出现在候选列表（EX-08） |
| 成员数下限 | 路线提交发布前 service 校验有效成员 ≥2，不足抛 400（EX-09） |
| 状态机 | 草稿(0) → 待审核(1) → 已发布(2) / 拒绝(3) / 撤回(4) / 下架(5)；官方路线创建即发布 |
| 点位下架联动 | location 下架时不删除 route_stop，仅在聚合时将其从 N 中剔除（EX-07） |

### 5.5 文件存储抽象

```
FileStorageService（接口）
  ├── LocalFileStorage（默认，存 /data/uploads，Nginx 静态映射）
  └── OssFileStorage（可选扩展）
```

- controller 只接收 multipart 文件，返回可访问 URL
- 校验：仅 jpg/png/webp，单文件 ≤ 5MB，单次 ≤ 5 张

### 5.6 地图服务解耦

- 前端封装 `MapAdapter` 组件，对外只暴露 `renderMarkers(points)`、`onMarkerClick`
- 后端只提供经纬度与摘要字段，不感知地图厂商
- 切换高德 / Leaflet 时只改适配层，接口不变（对应 NFR-E01）

---

## 六、部署结构

```mermaid
flowchart LR
    U["浏览器<br/>Chrome / Edge"] -->|"HTTPS"| N["Nginx :443"]
    N -->|"/ 静态资源"| SPA["Vue3 构建产物<br/>dist/"]
    N -->|"/api 反向代理"| A["Spring Boot 应用<br/>:8080"]
    A --> DB[("MySQL 8<br/>:3306")]
    A --> FS[("本地文件存储<br/>/data/uploads")]
    A -. 可选 .-> R[("Redis<br/>:6379")]
```

| 环境 | 组成 | 说明 |
|------|------|------|
| 开发环境 | Vite dev server :5173 + Spring Boot :8080（CORS 放行 5173） | 前端热更新，后端热部署 |
| 演示环境 | Nginx + 前端 dist + Spring Boot jar + MySQL | 单机部署，适合答辩演示 |
| 配置管理 | `application.yml` + 环境变量 | 数据库密码、JWT 密钥不得硬编码 |

---

## 七、数据流

### 7.1 投稿链路

```mermaid
sequenceDiagram
    participant B as 浏览器
    participant C as SubmissionController
    participant S as SubmissionService
    participant F as FileStorageService
    participant M as MySQL

    B->>F: 上传佐证图（1~5 张）
    F-->>B: 返回图片 URL
    B->>C: POST /api/submissions（含坐标、理由、图片 URL、幂等 token）
    C->>S: 参数校验 + 业务校验
    S->>M: 幂等 token 查重
    S->>M: 写入 submission + submission_image
    S-->>C: 返回待审核记录
    C-->>B: code=0，提示等待审核
```

### 7.2 审核链路

```mermaid
sequenceDiagram
    participant A as 管理员端
    participant C as AdminReviewController
    participant S as ReviewService
    participant M as MySQL

    A->>C: POST /api/admin/submissions/{id}/approve
    C->>S: 校验角色与当前状态
    S->>M: 开启事务：更新投稿状态为 APPROVED
    S->>M: 插入 location（状态=上线）并建立 location_work
    S->>M: 提交事务
    S-->>A: 审核成功
```

### 7.3 打卡链路

```mermaid
sequenceDiagram
    participant B as 浏览器
    participant C as CheckinController
    participant S as CheckinService
    participant M as MySQL

    B->>B: 填写表单（图片必填）
    B->>C: POST /api/locations/{id}/checkins
    C->>S: 校验登录态 / 点位是否上线 / 图片合法性
    alt 校验不通过
        S-->>B: 400 + 失败原因，不写库
    else 校验通过
        S->>M: 事务：写 checkin + checkin_image，location.checkin_count+1
        S-->>B: code=0，返回打卡记录
    end
```

### 7.4 路线进度聚合链路（只读、实时）

```mermaid
sequenceDiagram
    participant B as 浏览器
    participant C as RouteController
    participant S as RouteService
    participant M as MySQL

    B->>C: GET /api/routes/{id}（或 /progress）
    C->>S: 读取已发布路线与 route_stop
    S->>M: 拉取 stops 中仍上线的 location 列表（N）
    alt 已登录用户
        S->>M: 拉取本人对这些 location 的 checkin（status=1）列表（x）
    end
    S-->>C: 组装 stops + 逐站 checked 标记 + progress { x, N }
    C-->>B: 返回详情；不写库、不产生新打卡记录
```

---

## 八、风险点与应对

| # | 风险 | 影响 | 应对措施 |
|---|------|------|----------|
| R1 | 地图 SDK 需要 Key 与配额，答辩现场可能加载失败 | 地图页空白，影响演示 | 地图适配层 + 静态占位图兜底；本地缓存点位数据 |
| R2 | 图片存本地磁盘，换机器演示时图片丢失 | 佐证图/打卡图 404 | 演示前连同 `/data/uploads` 一起迁移；存储接口预留 OSS 扩展 |
| R3 | 重复点击导致重复投稿 | 审核队列出现重复数据 | 幂等 token 唯一索引 + 前端提交置灰 |
| R4 | 打卡计数并发更新丢失 | 热度数值偏低 | `UPDATE ... SET count = count + 1` 原子自增，避免先查后改 |
| R5 | 审核通过与点位创建未在同一事务 | 出现"通过但无点位"脏数据 | 审核操作整体事务化，失败回滚 |
| R6 | 封禁用户后旧 token 仍可用 | 违规用户继续操作 | 请求过滤器校验用户状态，封禁即失效 |
| R7 | 图片过大导致上传超时 | 投稿/打卡失败 | 前端压缩 + 后端 5MB 限制 + 失败逐张重试 |
| R8 | 学员环境端口/域名变化 | 前后端联调失败 | 统一 `.env` / `application.yml` 配置，Nginx 反向代理 |
| R9 | 作品与点位多对多设计理解偏差 | 详情页点位漏查 | 以 `location_work` 关联表为准，详情查询走关联表 |
| R10 | 路线被误做成"可打卡对象" | 与"打卡锚定单点位、按坐标校验"约束冲突 | 领域层明确 route 不产生 checkin；controller 不暴露对路线的打卡接口；进度只读聚合 |
| R11 | 路线内点位被下架后进度混乱 | x/N 口径不一致 | 聚合时只统计 location.status=1 的成员，下架站从 N 中剔除，route_stop 行保留 |
| R12 | 自建路线提交时成员不足 / 混入未上线点位 | 上线后出现空站或死链 | 写入 route_stop 前 service 校验 location.status=1 且有效成员 ≥2，否则 400 拦截 |

---

## 九、工程目录建议

```
ScriptWander/
├── docs/
│   ├── 01-requirements/
│   └── 02-design/
├── backend/
│   └── src/main/java/com/scriptwander/
│       ├── common/           统一响应、异常、分页、鉴权
│       ├── module/
│       │   ├── auth/
│       │   ├── work/
│       │   ├── location/
│       │   ├── submission/
│       │   ├── review/
│       │   ├── checkin/
│       │   ├── route/
│       │   ├── profile/
│       │   ├── admin/
│       │   ├── stats/
│       │   └── file/
│       └── ScriptWanderApplication.java
├── frontend/
│   └── src/
│       ├── api/              按模块拆分的请求封装
│       ├── components/       通用组件（ImageUploader、MapAdapter）
│       ├── router/           路由与权限守卫
│       ├── stores/           Pinia
│       ├── views/            页面
│       └── utils/
└── deploy/
    └── nginx.conf
```

---

## 变更记录

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| v1.0 | 2026-12-17 | 初版：技术栈、分层、模块、部署、数据流、风险点。 |
| v1.1 | 2026-12-17 | 新增「路线模块」：领域实体补 Route / RouteStop / RouteStatus；模块划分增加 `module.route` / `views/route`；新增 5.4 路线关键设计（非打卡对象、进度实时聚合、成员校验、状态机）；数据流新增 7.4 路线进度聚合链路；风险点补 R10~R12；工程目录补 `module/route`。 |
