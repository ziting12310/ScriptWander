-- =============================================================
-- ScriptWander｜纸间行迹 数据库结构脚本
-- 依据：docs/02-design/database-design.md v1.2
-- 数据库：MySQL 8.0（InnoDB / utf8mb4）
-- 说明：仅建库建表；初始业务数据在对应功能块完成后补充
-- =============================================================

CREATE DATABASE IF NOT EXISTS `scriptwander`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

-- 库已存在时 CREATE 不会改动排序规则，这里显式对齐
ALTER DATABASE `scriptwander` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `scriptwander`;

-- 允许脚本重复执行：临时关闭外键检查，避免 DROP 顺序受约束阻塞
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. app_user 用户表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `app_user`;
CREATE TABLE `app_user` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`      VARCHAR(32)     NOT NULL COMMENT '登录名',
    `password`      VARCHAR(100)    NOT NULL COMMENT 'BCrypt 哈希',
    `email`         VARCHAR(128)    NOT NULL COMMENT '邮箱',
    `avatar_url`    VARCHAR(255)             DEFAULT NULL COMMENT '头像地址',
    `role`          VARCHAR(16)     NOT NULL DEFAULT 'READER' COMMENT 'READER / ADMIN',
    `status`        TINYINT         NOT NULL DEFAULT 1 COMMENT '1 正常 / 0 封禁',
    `last_login_at` DATETIME                 DEFAULT NULL COMMENT '最近登录时间',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    UNIQUE KEY `uk_user_email` (`email`),
    KEY `idx_user_role` (`role`),
    KEY `idx_user_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户表';

-- -------------------------------------------------------------
-- 2. work 作品表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `work`;
CREATE TABLE `work` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`      VARCHAR(128)    NOT NULL COMMENT '书名',
    `author`     VARCHAR(64)     NOT NULL COMMENT '原作者',
    `cover_url`  VARCHAR(255)             DEFAULT NULL COMMENT '封面图地址',
    `summary`    TEXT                     DEFAULT NULL COMMENT '作品简介',
    `status`     TINYINT         NOT NULL DEFAULT 1 COMMENT '1 上线 / 0 下架',
    `created_by` BIGINT UNSIGNED NOT NULL COMMENT '创建管理员',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_work_title` (`title`),
    KEY `idx_work_author` (`author`),
    KEY `idx_work_status` (`status`),
    KEY `fk_work_created_by` (`created_by`),
    CONSTRAINT `fk_work_created_by` FOREIGN KEY (`created_by`) REFERENCES `app_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '作品表';

-- -------------------------------------------------------------
-- 3. submission 投稿表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `submission`;
CREATE TABLE `submission` (
    `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`           BIGINT UNSIGNED NOT NULL COMMENT '投稿人',
    `work_id`           BIGINT UNSIGNED NOT NULL COMMENT '所属作品',
    `name`              VARCHAR(64)     NOT NULL COMMENT '点位名称',
    `latitude`          DECIMAL(10, 7)  NOT NULL COMMENT '纬度',
    `longitude`         DECIMAL(10, 7)  NOT NULL COMMENT '经度',
    `reason`            VARCHAR(500)    NOT NULL COMMENT '投稿理由',
    `description`       TEXT                     DEFAULT NULL COMMENT '详细描述',
    `status`            TINYINT         NOT NULL DEFAULT 0 COMMENT '0 待审核 / 1 通过 / 2 拒绝 / 3 撤回',
    `review_comment`    VARCHAR(500)             DEFAULT NULL COMMENT '审核意见',
    `reviewer_id`       BIGINT UNSIGNED          DEFAULT NULL COMMENT '审核人',
    `reviewed_at`       DATETIME                 DEFAULT NULL COMMENT '审核时间',
    `idempotency_token` VARCHAR(64)     NOT NULL COMMENT '幂等标识',
    `created_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `updated_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_submission_token` (`idempotency_token`),
    KEY `idx_submission_user_status` (`user_id`, `status`),
    KEY `idx_submission_status_created` (`status`, `created_at`),
    KEY `idx_submission_geo` (`latitude`, `longitude`),
    KEY `fk_submission_work` (`work_id`),
    KEY `fk_submission_reviewer` (`reviewer_id`),
    CONSTRAINT `fk_submission_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `fk_submission_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`),
    CONSTRAINT `fk_submission_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `ck_submission_lat` CHECK (`latitude` BETWEEN -90 AND 90),
    CONSTRAINT `ck_submission_lng` CHECK (`longitude` BETWEEN -180 AND 180),
    CONSTRAINT `ck_submission_status` CHECK (`status` IN (0, 1, 2, 3))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '投稿表';

-- -------------------------------------------------------------
-- 4. submission_image 投稿佐证图表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `submission_image`;
CREATE TABLE `submission_image` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `submission_id` BIGINT UNSIGNED NOT NULL COMMENT '所属投稿',
    `url`           VARCHAR(255)    NOT NULL COMMENT '图片访问地址',
    `sort_order`    INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_subimg_submission` (`submission_id`),
    CONSTRAINT `fk_subimg_submission` FOREIGN KEY (`submission_id`) REFERENCES `submission` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '投稿佐证图表';

-- -------------------------------------------------------------
-- 5. location 点位表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `location`;
CREATE TABLE `location` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`          VARCHAR(64)     NOT NULL COMMENT '点位名称',
    `latitude`      DECIMAL(10, 7)  NOT NULL COMMENT '纬度',
    `longitude`     DECIMAL(10, 7)  NOT NULL COMMENT '经度',
    `reason`        VARCHAR(500)    NOT NULL COMMENT '投稿理由',
    `description`   TEXT                     DEFAULT NULL COMMENT '点位描述',
    `cover_url`     VARCHAR(255)             DEFAULT NULL COMMENT '展示图',
    `source_type`   TINYINT         NOT NULL DEFAULT 1 COMMENT '1 用户投稿 / 2 官方创建',
    `submitter_id`  BIGINT UNSIGNED          DEFAULT NULL COMMENT '投稿人',
    `submission_id` BIGINT UNSIGNED          DEFAULT NULL COMMENT '来源投稿',
    `status`        TINYINT         NOT NULL DEFAULT 1 COMMENT '1 上线 / 0 下架',
    `checkin_count` INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '累计打卡次数',
    `hotness`       INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '热度值',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_location_submission` (`submission_id`),
    KEY `idx_location_status` (`status`),
    KEY `idx_location_geo` (`latitude`, `longitude`),
    KEY `idx_location_name` (`name`),
    KEY `idx_location_hotness` (`hotness`),
    KEY `fk_location_submitter` (`submitter_id`),
    CONSTRAINT `fk_location_submitter` FOREIGN KEY (`submitter_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `fk_location_submission` FOREIGN KEY (`submission_id`) REFERENCES `submission` (`id`),
    CONSTRAINT `ck_location_lat` CHECK (`latitude` BETWEEN -90 AND 90),
    CONSTRAINT `ck_location_lng` CHECK (`longitude` BETWEEN -180 AND 180),
    CONSTRAINT `ck_location_status` CHECK (`status` IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点位表';

-- -------------------------------------------------------------
-- 6. location_work 点位-作品关联表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `location_work`;
CREATE TABLE `location_work` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `location_id` BIGINT UNSIGNED NOT NULL COMMENT '点位',
    `work_id`     BIGINT UNSIGNED NOT NULL COMMENT '作品',
    `is_primary`  TINYINT         NOT NULL DEFAULT 1 COMMENT '1 主属作品 / 0 关联作品',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_lw_location_work` (`location_id`, `work_id`),
    KEY `idx_lw_work` (`work_id`),
    CONSTRAINT `fk_lw_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_lw_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点位-作品关联表';

-- -------------------------------------------------------------
-- 7. checkin 打卡记录表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `checkin`;
CREATE TABLE `checkin` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT UNSIGNED NOT NULL COMMENT '打卡用户',
    `location_id`  BIGINT UNSIGNED NOT NULL COMMENT '打卡点位',
    `content`      VARCHAR(500)             DEFAULT NULL COMMENT '文字感想',
    `status`       TINYINT         NOT NULL DEFAULT 1 COMMENT '1 正常 / 0 隐藏',
    `checkin_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打卡时间',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_checkin_location_time` (`location_id`, `checkin_time`),
    KEY `idx_checkin_user_time` (`user_id`, `checkin_time`),
    KEY `fk_checkin_location` (`location_id`),
    CONSTRAINT `fk_checkin_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `fk_checkin_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`),
    CONSTRAINT `ck_checkin_status` CHECK (`status` IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '打卡记录表';

-- -------------------------------------------------------------
-- 8. checkin_image 打卡现场图表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `checkin_image`;
CREATE TABLE `checkin_image` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `checkin_id` BIGINT UNSIGNED NOT NULL COMMENT '所属打卡记录',
    `url`        VARCHAR(255)    NOT NULL COMMENT '图片地址',
    `sort_order` INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_cimg_checkin` (`checkin_id`),
    CONSTRAINT `fk_cimg_checkin` FOREIGN KEY (`checkin_id`) REFERENCES `checkin` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '打卡现场图表';

-- -------------------------------------------------------------
-- 9. route 路线表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `route`;
CREATE TABLE `route` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`           VARCHAR(128)    NOT NULL COMMENT '路线名称',
    `work_id`        BIGINT UNSIGNED NOT NULL COMMENT '归属作品',
    `summary`        VARCHAR(500)             DEFAULT NULL COMMENT '背景介绍',
    `cover_url`      VARCHAR(255)             DEFAULT NULL COMMENT '路线封面图',
    `source_type`    TINYINT         NOT NULL DEFAULT 1 COMMENT '1 官方路线 / 2 用户自建',
    `creator_id`     BIGINT UNSIGNED          DEFAULT NULL COMMENT '自建创建人',
    `status`         TINYINT         NOT NULL DEFAULT 0 COMMENT '0 草稿 / 1 待审核 / 2 已发布 / 3 拒绝 / 4 撤回 / 5 下架',
    `stop_count`     INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '成员数冗余',
    `review_comment` VARCHAR(500)             DEFAULT NULL COMMENT '审核意见',
    `reviewer_id`    BIGINT UNSIGNED          DEFAULT NULL COMMENT '审核人',
    `reviewed_at`    DATETIME                 DEFAULT NULL COMMENT '审核时间',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_route_status` (`status`),
    KEY `idx_route_work_status` (`work_id`, `status`),
    KEY `idx_route_creator_status` (`creator_id`, `status`),
    KEY `idx_route_name` (`name`),
    KEY `fk_route_creator` (`creator_id`),
    KEY `fk_route_reviewer` (`reviewer_id`),
    CONSTRAINT `fk_route_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`),
    CONSTRAINT `fk_route_creator` FOREIGN KEY (`creator_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `fk_route_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `ck_route_status` CHECK (`status` IN (0, 1, 2, 3, 4, 5)),
    CONSTRAINT `ck_route_source` CHECK (`source_type` IN (1, 2))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线表';

-- -------------------------------------------------------------
-- 10. route_stop 路线成员表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `route_stop`;
CREATE TABLE `route_stop` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `route_id`    BIGINT UNSIGNED NOT NULL COMMENT '所属路线',
    `location_id` BIGINT UNSIGNED NOT NULL COMMENT '成员点位',
    `stop_order`  INT             NOT NULL COMMENT '探访顺序，从 1 开始',
    `note`        VARCHAR(255)             DEFAULT NULL COMMENT '该站备注',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stop_route_order` (`route_id`, `stop_order`),
    UNIQUE KEY `uk_stop_route_location` (`route_id`, `location_id`),
    KEY `idx_stop_location` (`location_id`),
    CONSTRAINT `fk_stop_route` FOREIGN KEY (`route_id`) REFERENCES `route` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_stop_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线成员表';

-- -------------------------------------------------------------
-- 11. operation_log 操作日志表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED          DEFAULT NULL COMMENT '操作人',
    `action`      VARCHAR(32)     NOT NULL COMMENT 'LOGIN / SUBMIT / REVIEW / CHECKIN / BAN / ROUTE',
    `target_type` VARCHAR(32)              DEFAULT NULL COMMENT '目标类型',
    `target_id`   BIGINT UNSIGNED          DEFAULT NULL COMMENT '目标 ID',
    `detail`      VARCHAR(500)             DEFAULT NULL COMMENT '摘要',
    `ip`          VARCHAR(45)              DEFAULT NULL COMMENT '客户端 IP',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (`id`),
    KEY `idx_oplog_user` (`user_id`),
    KEY `idx_oplog_action` (`action`),
    KEY `idx_oplog_created` (`created_at`),
    CONSTRAINT `fk_oplog_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '操作日志表';

-- -------------------------------------------------------------
-- 12. tag 标签表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `tag`;
CREATE TABLE `tag` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`       VARCHAR(32)     NOT NULL COMMENT '标签名',
    `category`   VARCHAR(16)     NOT NULL DEFAULT 'theme' COMMENT 'theme / dynasty / genre',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tag_name` (`name`),
    KEY `idx_tag_category` (`category`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '标签表';

-- -------------------------------------------------------------
-- 13. location_tag 点位-标签关联表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `location_tag`;
CREATE TABLE `location_tag` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `location_id` BIGINT UNSIGNED NOT NULL COMMENT '点位',
    `tag_id`      BIGINT UNSIGNED NOT NULL COMMENT '标签',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_location_tag` (`location_id`, `tag_id`),
    KEY `fk_lt_tag` (`tag_id`),
    CONSTRAINT `fk_lt_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_lt_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点位-标签关联表';

SET FOREIGN_KEY_CHECKS = 1;
