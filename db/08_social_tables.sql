-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：08_social_tables.sql
-- 作用：社交层增量（打卡点赞、路线收藏）——建表 + 冗余计数字段
-- 语法：MySQL 8.0
-- 执行顺序：在 04_init_data.sql 之后执行一次；
--           全新部署：01 → 02 → 03 → 04 → 08（05 / 06 演示数据可随后）
-- 说明：
--   1. 本脚本只执行一次：ADD COLUMN / CREATE TABLE 重复执行会报错
--   2. 02 / 03 保持基础建表基线不变，社交层统一由本脚本增量添加，
--      避免同一对象在两处定义造成冲突
--   3. 点赞对象固定为打卡（target_type = 'checkin'），收藏对象固定为路线
-- =============================================================

USE `scriptwander`;

-- -------------------------------------------------------------
-- 1. 冗余计数：checkin.like_count / route.favorite_count
-- -------------------------------------------------------------
ALTER TABLE `checkin`
    ADD COLUMN `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '点赞数（冗余）' AFTER `status`;

ALTER TABLE `route`
    ADD COLUMN `favorite_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '收藏数（冗余）' AFTER `stop_count`;

-- -------------------------------------------------------------
-- 2. user_like 点赞表
--    唯一索引保证同一用户对同一目标只能点一次
-- -------------------------------------------------------------
CREATE TABLE `user_like` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '点赞用户',
    `target_type` VARCHAR(16)     NOT NULL DEFAULT 'checkin' COMMENT '目标类型：checkin',
    `target_id`   BIGINT UNSIGNED NOT NULL                COMMENT '目标 ID',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_like_user_target` (`user_id`, `target_type`, `target_id`),
    KEY `idx_like_target` (`target_type`, `target_id`),
    CONSTRAINT `fk_like_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点赞表';

-- -------------------------------------------------------------
-- 3. user_favorite 路线收藏表
-- -------------------------------------------------------------
CREATE TABLE `user_favorite` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`    BIGINT UNSIGNED NOT NULL                COMMENT '收藏用户',
    `route_id`   BIGINT UNSIGNED NOT NULL                COMMENT '收藏路线',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fav_user_route` (`user_id`, `route_id`),
    KEY `idx_fav_route` (`route_id`),
    KEY `idx_fav_user_time` (`user_id`, `created_at`),
    CONSTRAINT `fk_fav_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_fav_route` FOREIGN KEY (`route_id`) REFERENCES `route` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线收藏表';

-- -------------------------------------------------------------
-- 4. 自检
-- -------------------------------------------------------------
-- SHOW COLUMNS FROM `checkin` LIKE 'like_count';
-- SHOW COLUMNS FROM `route` LIKE 'favorite_count';
-- SHOW TABLES LIKE 'user_like';
-- SHOW TABLES LIKE 'user_favorite';
