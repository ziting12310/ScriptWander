# ScriptWander｜纸间行迹

小说实景打卡平台：书友在地图上浏览书中场景点位、打卡分享、投稿新地点，管理员审核后上线。
路线把点位串成主题线路，个人中心按本人打卡聚合探访进度。

- 后端：Spring Boot 3.2 / MyBatis-Plus / MySQL 8 / Spring Security + JWT
- 前端：Vue 3 / TypeScript / Vite / Leaflet（高德瓦片）

## 1. 环境要求

| 依赖 | 版本 | 说明 |
|---|---|---|
| JDK | 17 | 后端编译与运行 |
| Maven | 3.9+ | 或使用 IDE 内置 Maven |
| Node.js | 18+ | 前端构建 |
| MySQL | 8.0 | 本机安装在 `D:\MySQL\mysql-8.0.28-winx64` |

## 2. 启动数据库

本机 MySQL **没有注册为 Windows 服务**，是手动启动的 `mysqld.exe`，所以 `net start` / 服务列表里看不到它。启动方式：

```powershell
Start-Process "D:\MySQL\mysql-8.0.28-winx64\bin\mysqld.exe" -WindowStyle Hidden
# 确认 3306 已监听（有输出即成功）
Get-NetTCPConnection -LocalPort 3306 -State Listen
```

若 MySQL 已注册为服务，直接 `net start MySQL80` 即可。

### 2.1 初始化表与演示数据（顺序不能乱）

在项目根目录用 **cmd** 执行下面 12 个脚本（`07` 是清理脚本，见 2.2）：

```cmd
cd /d D:\courses\SophomoreFallSemester\204\ScriptWander
set MYSQL=D:\MySQL\mysql-8.0.28-winx64\bin\mysql.exe

%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\01_create_database.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\02_create_tables.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\03_indexes.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\04_init_data.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\05_demo_data.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\06_demo_three_roles.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\08_social_tables.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\09_user_message.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\10_tag_taxonomy_and_real_data.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\11_location_city.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\12_bulk_catalog.sql
%MYSQL% -uroot -p123456 --default-character-set=utf8mb4 < db\13_tag_more_dims.sql
```

各脚本作用：

| 脚本 | 内容 |
|---|---|
| 01 | 建库 `scriptwander`（utf8mb4） |
| 02 / 03 | 13 张基础表 + 索引、唯一约束 |
| 04 / 05 | 基础字典与演示数据 |
| 06 | 三角色演示账号（读者 / 待审 / 封禁） |
| 08 | 点赞 `user_like`、收藏 `user_favorite`、冗余计数字段 |
| 09 | 留言表 `user_message` |
| 10 | 标签体系与首批真实点位 |
| 11 | `location.city` 字段 + 城市维度回填 |
| 12 | `location.province`、扩充到 50 部作品 / 79 个点位 |
| 13 | 标签更多维度 |

### 2.2 可选清理

`db/07_clean_fake_checkins.sql` 用于清掉早期造出来的假打卡记录，只在需要恢复干净演示数据时执行，不参与初始化顺序。

### 2.3 校验

```cmd
%MYSQL% -uroot -p123456 -D scriptwander -e "SELECT COUNT(*) AS locations FROM location; SELECT COUNT(*) AS works FROM work;"
```

期望：点位 **79**、作品 **50**。少于这个数说明 12 没执行成功。

## 3. 启动后端

```powershell
cd D:\courses\SophomoreFallSemester\204\ScriptWander\backend
mvn spring-boot:run
# 或打包后运行
mvn -DskipTests package
java -jar target\scriptwander-backend-1.0.0.jar
```

- 接口根路径：`http://localhost:8080/api`
- 开发环境接口文档：`http://localhost:8080/api/swagger-ui.html`
- 上传文件落在 `backend/data/uploads`，通过 `/api/uploads/**` 访问

可配置的环境变量（都有 dev 默认值）：

| 变量 | 默认 | 说明 |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/scriptwander...` | 数据源 |
| `DB_USERNAME` | `root` | 数据库账号 |
| `DB_PASSWORD` | `123456` | 数据库密码 |
| `JWT_SECRET` | dev 有默认值 | **prod 必填**，缺失会启动失败 |
| `JWT_EXPIRE_MINUTES` | `120` | token 有效期 |
| `ADMIN_INIT_PASSWORD` | dev 默认 `123456` | 库中无管理员时的初始密码；prod 不设则不自动建账号 |
| `FILE_LOCAL_DIR` | `./data/uploads` | 图片存储目录 |

## 4. 启动前端

```powershell
cd D:\courses\SophomoreFallSemester\204\ScriptWander\frontend
npm install
npm run dev
```

打开 `http://localhost:5173`。`/api` 已由 Vite 代理到 `http://localhost:8080`，无需额外配置跨域。

## 5. 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `123456` | 管理员（后台 `/admin`） |
| `lin001` | `123456` | 书友 |

两个账号仅用于本地演示。管理员账号在库中无 ADMIN 时由 `AdminInitializer` 创建，密码取自 `ADMIN_INIT_PASSWORD`，首次登录后请修改。

## 6. 测试

```powershell
cd backend
mvn test
```

`MapperSmokeTest` 是持久层冒烟测试：校验数据源可用、13 张表的实体映射能正常查询，**不要求库为空**，导入演示数据后同样通过。

## 7. 目录结构

```
backend/          Spring Boot 服务（controller / service / mapper / entity / dto / vo）
frontend/         Vue 3 前端（views / components / api / router / composables）
db/               数据库脚本，01→13 按序执行
docs/             需求 PRD、接口与库设计、测试计划
```

## 8. 常见问题

| 现象 | 原因与处理 |
|---|---|
| `Connection refused` 连接 3306 失败 | MySQL 未启动。它没有注册服务，需按第 2 节手动起 `mysqld.exe` |
| 启动报 `JWT_SECRET` 无法解析 | 用了 `prod` profile 但没设 `JWT_SECRET`，按第 3 节补环境变量 |
| 后台登录 401 | 未带 `Authorization: Bearer <token>`，或 token 已过期（默认 120 分钟） |
| 书友访问 `/api/admin/**` 返回 403 | 符合预期，后台接口只允许 ADMIN |
| 地图瓦片空白 | 高德瓦片需要外网；内网环境地图底图会加载失败，但点位浮卡仍可用 |
| 点赞 / 收藏 / 留言接口报错 | `08` / `09` 脚本没执行，按 2.1 补齐 |
| 城市筛选没有选项 | `11` 脚本没执行，`location.city` 未回填 |
