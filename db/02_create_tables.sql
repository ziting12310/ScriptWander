-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：02_create_tables.sql
-- 作用：创建全部业务表（仅字段与主键）
-- 语法：MySQL 8.0
-- 执行顺序：第 2 个（共 5 个），依赖 01_create_database.sql
-- 说明：
--   1. 唯一索引、普通索引、外键、CHECK 约束统一在 03_indexes.sql 中创建
--   2. 脚本可重复执行（会先 DROP 再建表，业务数据会丢失）
--   3. 表按外键依赖顺序排列：用户 → 作品 → 投稿 → 点位 → 打卡 → 路线 → 标签
-- =============================================================

USE `scriptwander`;

SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. app_user 用户表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `app_user`;
CREATE TABLE `app_user` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`      VARCHAR(32)     NOT NULL                COMMENT '登录名',
    `password`      VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 密码哈希',
    `email`         VARCHAR(128)    NOT NULL                COMMENT '邮箱',
    `avatar_url`    VARCHAR(255)             DEFAULT NULL   COMMENT '头像地址',
    `role`          VARCHAR(16)     NOT NULL DEFAULT 'READER' COMMENT '角色：READER 书友 / ADMIN 管理员',
    `status`        TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 正常 / 0 封禁',
    `last_login_at` DATETIME                 DEFAULT NULL   COMMENT '最近登录时间',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户表';

-- -------------------------------------------------------------
-- 2. work 作品表（小说 / 文学作品）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `work`;
CREATE TABLE `work` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`      VARCHAR(128)    NOT NULL                COMMENT '书名',
    `author`     VARCHAR(64)     NOT NULL                COMMENT '原作者',
    `cover_url`  VARCHAR(255)             DEFAULT NULL   COMMENT '封面图地址',
    `summary`    TEXT                     DEFAULT NULL   COMMENT '作品简介',
    `status`     TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 上线 / 0 下架',
    `created_by` BIGINT UNSIGNED NOT NULL                COMMENT '创建管理员',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '作品表';

-- -------------------------------------------------------------
-- 3. submission 投稿表（用户提交的书内地点）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `submission`;
CREATE TABLE `submission` (
    `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`           BIGINT UNSIGNED NOT NULL                COMMENT '投稿人',
    `work_id`           BIGINT UNSIGNED NOT NULL                COMMENT '所属作品',
    `name`              VARCHAR(64)     NOT NULL                COMMENT '点位名称',
    `latitude`          DECIMAL(10, 7)  NOT NULL                COMMENT '纬度（-90 ~ 90）',
    `longitude`         DECIMAL(10, 7)  NOT NULL                COMMENT '经度（-180 ~ 180）',
    `reason`            VARCHAR(500)    NOT NULL                COMMENT '投稿理由',
    `description`       TEXT                     DEFAULT NULL   COMMENT '详细描述',
    `status`            TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0 待审核 / 1 通过 / 2 拒绝 / 3 撤回',
    `review_comment`    VARCHAR(500)             DEFAULT NULL   COMMENT '审核意见',
    `reviewer_id`       BIGINT UNSIGNED          DEFAULT NULL   COMMENT '审核人（管理员）',
    `reviewed_at`       DATETIME                 DEFAULT NULL   COMMENT '审核时间',
    `idempotency_token` VARCHAR(64)     NOT NULL                COMMENT '幂等标识（客户端请求头 X-Idempotency-Key）',
    `created_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `updated_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '投稿表';

-- -------------------------------------------------------------
-- 4. submission_image 投稿佐证图表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `submission_image`;
CREATE TABLE `submission_image` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `submission_id` BIGINT UNSIGNED NOT NULL                COMMENT '所属投稿',
    `url`           VARCHAR(255)    NOT NULL                COMMENT '图片访问地址',
    `sort_order`    INT             NOT NULL DEFAULT 0      COMMENT '展示顺序，从 0 开始',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '投稿佐证图表';

-- -------------------------------------------------------------
-- 5. location 点位表（审核通过后的可见地点）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `location`;
CREATE TABLE `location` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`          VARCHAR(64)     NOT NULL                COMMENT '点位名称',
    `latitude`      DECIMAL(10, 7)  NOT NULL                COMMENT '纬度（-90 ~ 90）',
    `longitude`     DECIMAL(10, 7)  NOT NULL                COMMENT '经度（-180 ~ 180）',
    `reason`        VARCHAR(500)    NOT NULL                COMMENT '书中依据 / 投稿理由',
    `description`   TEXT                     DEFAULT NULL   COMMENT '点位描述',
    `cover_url`     VARCHAR(255)             DEFAULT NULL   COMMENT '展示图',
    `source_type`   TINYINT         NOT NULL DEFAULT 1      COMMENT '来源：1 用户投稿 / 2 官方创建',
    `submitter_id`  BIGINT UNSIGNED          DEFAULT NULL   COMMENT '投稿人',
    `submission_id` BIGINT UNSIGNED          DEFAULT NULL   COMMENT '来源投稿',
    `status`        TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 上线 / 0 下架',
    `checkin_count` INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '累计打卡次数（冗余）',
    `hotness`       INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '热度值（每次打卡 +3）',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点位表';

-- -------------------------------------------------------------
-- 6. location_work 点位-作品关联表（一个点位可关联多部作品）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `location_work`;
CREATE TABLE `location_work` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `location_id` BIGINT UNSIGNED NOT NULL                COMMENT '点位',
    `work_id`     BIGINT UNSIGNED NOT NULL                COMMENT '作品',
    `is_primary`  TINYINT         NOT NULL DEFAULT 1      COMMENT '1 主属作品 / 0 关联作品',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点位-作品关联表';

-- -------------------------------------------------------------
-- 7. checkin 打卡记录表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `checkin`;
CREATE TABLE `checkin` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT UNSIGNED NOT NULL                COMMENT '打卡用户',
    `location_id`  BIGINT UNSIGNED NOT NULL                COMMENT '打卡点位',
    `content`      VARCHAR(500)             DEFAULT NULL   COMMENT '文字感想',
    `status`       TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 正常 / 0 隐藏',
    `checkin_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打卡时间',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '打卡记录表';

-- -------------------------------------------------------------
-- 8. checkin_image 打卡现场图表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `checkin_image`;
CREATE TABLE `checkin_image` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `checkin_id` BIGINT UNSIGNED NOT NULL                COMMENT '所属打卡记录',
    `url`        VARCHAR(255)    NOT NULL                COMMENT '图片地址',
    `sort_order` INT             NOT NULL DEFAULT 0      COMMENT '展示顺序，从 0 开始',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '打卡现场图表';

-- -------------------------------------------------------------
-- 9. route 路线表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `route`;
CREATE TABLE `route` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`           VARCHAR(128)    NOT NULL                COMMENT '路线名称',
    `work_id`        BIGINT UNSIGNED NOT NULL                COMMENT '归属作品',
    `summary`        VARCHAR(500)             DEFAULT NULL   COMMENT '背景介绍',
    `cover_url`      VARCHAR(255)             DEFAULT NULL   COMMENT '路线封面图',
    `source_type`    TINYINT         NOT NULL DEFAULT 1      COMMENT '来源：1 官方路线 / 2 用户自建',
    `creator_id`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '自建创建人',
    `status`         TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0 草稿 / 1 待审核 / 2 已发布 / 3 拒绝 / 4 撤回 / 5 下架',
    `stop_count`     INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '成员数（冗余）',
    `review_comment` VARCHAR(500)             DEFAULT NULL   COMMENT '审核意见',
    `reviewer_id`    BIGINT UNSIGNED          DEFAULT NULL   COMMENT '审核人',
    `reviewed_at`    DATETIME                 DEFAULT NULL   COMMENT '审核时间',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线表';

-- -------------------------------------------------------------
-- 10. route_stop 路线成员表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `route_stop`;
CREATE TABLE `route_stop` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `route_id`    BIGINT UNSIGNED NOT NULL                COMMENT '所属路线',
    `location_id` BIGINT UNSIGNED NOT NULL                COMMENT '成员点位',
    `stop_order`  INT             NOT NULL                COMMENT '探访顺序，从 1 开始',
    `note`        VARCHAR(255)             DEFAULT NULL   COMMENT '该站备注',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线成员表';

-- -------------------------------------------------------------
-- 11. operation_log 操作日志表（当前代码仅建表，尚未写入）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '操作人',
    `action`      VARCHAR(32)     NOT NULL                COMMENT '动作：LOGIN / SUBMIT / REVIEW / CHECKIN / BAN / ROUTE',
    `target_type` VARCHAR(32)              DEFAULT NULL   COMMENT '目标类型',
    `target_id`   BIGINT UNSIGNED          DEFAULT NULL   COMMENT '目标 ID',
    `detail`      VARCHAR(500)             DEFAULT NULL   COMMENT '摘要',
    `ip`          VARCHAR(45)              DEFAULT NULL   COMMENT '客户端 IP',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '操作日志表';

-- -------------------------------------------------------------
-- 12. tag 标签表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `tag`;
CREATE TABLE `tag` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`       VARCHAR(32)     NOT NULL                COMMENT '标签名',
    `category`   VARCHAR(16)     NOT NULL DEFAULT 'theme' COMMENT '分类：theme 题材 / dynasty 朝代 / genre 类型',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '标签表';

-- -------------------------------------------------------------
-- 13. location_tag 点位-标签关联表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `location_tag`;
CREATE TABLE `location_tag` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `location_id` BIGINT UNSIGNED NOT NULL                COMMENT '点位',
    `tag_id`      BIGINT UNSIGNED NOT NULL                COMMENT '标签',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点位-标签关联表';

SET FOREIGN_KEY_CHECKS = 1;
