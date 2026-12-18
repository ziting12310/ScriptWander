-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：09_user_message.sql
-- 作用：C 档社交增量——书友主页留言板
-- 语法：MySQL 8.0
-- 执行顺序：在 08_social_tables.sql 之后执行一次
-- 说明：
--   1. 本脚本只执行一次：CREATE TABLE 重复执行会报错
--   2. 留言只看得到、改不了：不支持编辑，只支持删除（作者本人或留言板主人）
--   3. status=0 用于管理员/后端隐藏违规留言，用户端列表只查 status=1
-- =============================================================

USE `scriptwander`;

CREATE TABLE `user_message` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `target_user_id` BIGINT UNSIGNED NOT NULL                COMMENT '被留言的书友（留言板主人）',
    `author_id`      BIGINT UNSIGNED NOT NULL                COMMENT '留言人',
    `content`        VARCHAR(300)    NOT NULL                COMMENT '留言内容',
    `status`         TINYINT         NOT NULL DEFAULT 1      COMMENT '1 正常 / 0 隐藏',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '留言时间',
    PRIMARY KEY (`id`),
    KEY `idx_msg_target_time` (`target_user_id`, `created_at`),
    KEY `idx_msg_author` (`author_id`),
    CONSTRAINT `fk_msg_target` FOREIGN KEY (`target_user_id`) REFERENCES `app_user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_msg_author` FOREIGN KEY (`author_id`) REFERENCES `app_user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '书友主页留言表';

-- 自检
-- SHOW TABLES LIKE 'user_message';
-- SHOW COLUMNS FROM `user_message`;
