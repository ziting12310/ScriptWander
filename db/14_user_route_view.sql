-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：14_user_route_view.sql
-- 作用：路线浏览记录（个人主页「探访进度」只展示本人浏览过的路线）
-- 语法：MySQL 8.0
-- 执行顺序：在 08_social_tables.sql 之后执行一次
-- 说明：
--   1. 只建表，不改动既有表结构；使用 IF NOT EXISTS，重复执行不会报 1050
--   2. 同一书友重复浏览同一路线只保留一行，viewed_at 记录最近一次浏览时间
-- =============================================================

USE `scriptwander`;

-- -------------------------------------------------------------
-- 1. user_route_view 路线浏览表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user_route_view` (
    `id`        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`   BIGINT UNSIGNED NOT NULL                COMMENT '浏览用户',
    `route_id`  BIGINT UNSIGNED NOT NULL                COMMENT '浏览路线',
    `viewed_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近浏览时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_view_user_route` (`user_id`, `route_id`),
    KEY `idx_view_route` (`route_id`),
    KEY `idx_view_user_time` (`user_id`, `viewed_at`),
    CONSTRAINT `fk_view_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_view_route` FOREIGN KEY (`route_id`) REFERENCES `route` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线浏览表';

-- -------------------------------------------------------------
-- 2. 自检
-- -------------------------------------------------------------
-- SHOW TABLES LIKE 'user_route_view';
