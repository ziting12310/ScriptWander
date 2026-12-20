# ScriptWander 测试计划与回归记录

> 对应 docs/02-design/api-spec.md 全量接口；执行环境为本地 dev，数据库 MySQL 8，服务上下文 `/api`。

## 1. 测试范围

| 层级 | 内容 | 方式 |
|---|---|---|
| 数据层 | 13 张表映射与数据源连通 | `MapperSmokeTest`（真实连库 selectCount） |
| 接口层 | 认证、作品、点位、标签、投稿、审核、打卡、路线、个人中心、用户管理 | HTTP 回归脚本（PowerShell + curl） |
| 业务规则 | 幂等、疑似重复、状态机、权限、限频、计数一致性 | 各块专项验收 + 数据库校验 |
| 构建 | 编译与打包 | `mvn package` |

## 2. 环境与准备

```bash
# 1. 建库
mysql -uroot -p < db/01_create_database.sql
# 2. 建表（仅字段与主键）
mysql -uroot -p < db/02_create_tables.sql
# 3. 索引、外键与 CHECK 约束（只执行一次）
mysql -uroot -p < db/03_indexes.sql
# 4. 标签字典
mysql -uroot -p < db/04_init_data.sql
# 5. 演示数据（可选，仅开发环境；含演示账号）
mysql -uroot -p < db/05_demo_data.sql
# 6. 三角色演示账号
mysql -uroot -p < db/06_demo_three_roles.sql
# 7. 社交层：点赞 / 收藏 / 计数字段
mysql -uroot -p < db/08_social_tables.sql
# 8. 留言表
mysql -uroot -p < db/09_user_message.sql
# 9. 标签体系与首批真实点位
mysql -uroot -p < db/10_tag_taxonomy_and_real_data.sql
# 10. location.city 字段与城市回填
mysql -uroot -p < db/11_location_city.sql
# 11. location.province + 扩充到 50 部作品 / 79 个点位
mysql -uroot -p < db/12_bulk_catalog.sql
# 12. 标签更多维度
mysql -uroot -p < db/13_tag_more_dims.sql
# 13. 打包并启动
cd backend && mvn clean package && java -jar target/scriptwander-backend-1.0.0.jar
```

> `db/07_clean_fake_checkins.sql` 是清理脚本（清掉早期造的假打卡），只在需要还原干净演示数据时单独执行，不属于初始化顺序。

演示账号：`admin / 123456`（ADMIN）、`lin001 / 123456`（READER），仅限本地演示。管理员账号在库中无 ADMIN 时由 `AdminInitializer` 创建，初始密码取 `ADMIN_INIT_PASSWORD`（dev 默认 `123456`；未配置则不创建），密码不会写入日志。

## 3. 接口回归结果（33 项，全部通过）

| 模块 | 用例 | 期望 | 结果 |
|---|---|---|---|
| 认证 | 登录 POST | 200 | PASS |
| 认证 | GET 访问 /auth/login | 405 | PASS |
| 认证 | /auth/me 带 token | 200 | PASS |
| 认证 | /me 无 token | 401 | PASS |
| 认证 | 退出 | 204 | PASS |
| 作品 | 列表 / 详情 / 热门 | 200 | PASS |
| 作品 | 下架作品详情 | 404 | PASS |
| 作品 | page=0 归一化 | 200 | PASS |
| 点位 | 列表 / 详情 / 地图 / 热门 / 打卡列表 | 200 | PASS |
| 点位 | bbox 格式非法 | 400 | PASS |
| 点位 | 打卡围栏校验（登录） | 200 | PASS |
| 标签 | 列表（游客） | 200 | PASS |
| 路线 | 列表 / 详情 | 200 | PASS |
| 路线 | 进度（登录） | 200 | PASS |
| 路线 | 进度（未登录） | 401 | PASS |
| 投稿 | 我的投稿 / 相似查询 | 200 | PASS |
| 打卡 | 我的打卡 | 200 | PASS |
| 统计 | 个人活跃度 | 200 | PASS |
| 路线 | 我的路线 | 200 | PASS |
| 审核 | 待审队列 | 200 | PASS |
| 路线管理 | 待审路线 | 200 | PASS |
| 用户管理 | 用户列表 | 200 | PASS |
| 打卡管理 | 打卡列表（含已隐藏、内容 / 用户名搜索、状态筛选） | 200 | PASS |
| 权限 | 非管理员访问 /admin/** | 403 | PASS |
| 文件 | 不存在的静态资源 | 404 | PASS |
| 文档 | /v3/api-docs | 200 | PASS |

## 4. 关键业务规则验证

| 规则 | 用例 | 结果 |
|---|---|---|
| 幂等 | 同 `X-Idempotency-Key` 重复提交 | 409 + 首次 `id/status` |
| 疑似重复 | 100m 内或名称包含 | 422 + `similar[]`；`confirmDuplicate=true` 可继续 |
| 投稿状态机 | 待审 → 通过/拒绝/撤回 | 非待审操作返回 409 |
| 审核通过 | 同一事务生成点位 + 作品关联 | 点位立即可公开访问 |
| 打卡限频 | 5 秒内同点位重复 | 429 |
| 打卡权限 | 管理员打卡 | 403 |
| 计数一致性 | 打卡 +1 / 删除 -1 | 库中 `checkin_count/hotness` 正确回落 |
| 打卡隐藏 | 管理员隐藏某条打卡 | `status=0`，点位 `checkin_count -1`、`hotness -3`（下限 0），点位详情「近期打卡」不再返回该条 |
| 打卡恢复 | 隐藏后再恢复 | `status=1`，点位计数与热度对称回补，重复恢复不重复计数（幂等） |
| 打卡管理权限 | 书友 / 匿名访问 `/api/admin/checkins` | 403 / 401；非法 `status`（如 2）返回 400，不存在的 id 返回 404 |
| 路线进度 | 下架点位剔除后重算 | 有效成员数为分母 |
| 草稿提交 | 有效成员 < 2 | 400 |
| 封禁联动 | 封禁后旧 token 访问 | 401 |
| 封禁限制 | 管理员封禁自己 | 400 |

## 5. 缺陷记录

| 编号 | 现象 | 原因 | 修复 |
|---|---|---|---|
| BUG-01 | 对已映射路径使用不支持的 HTTP 方法返回 500 | 缺少 `HttpRequestMethodNotSupportedException` 处理，落入兜底 | 新增 405 / 415 处理器与业务码 4004 / 4005 |

## 6. 已知限制

- 热门作品按点位打卡总量排序，课程数据量下采用内存聚合分页；数据量增长后应改为 SQL 聚合排序。
- 点位 `city` 参数已接收但未参与过滤（表结构无城市字段）。
- JWT 无状态，退出登录仅由前端清除 token；服务端不维护黑名单。
- 演示数据中的图片 URL 为示例路径，未附带真实文件。
- `hotness` 权重固定为每次打卡 +3（与 seed 数据一致），后续可按运营策略调整。
