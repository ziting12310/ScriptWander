-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：03_indexes.sql
-- 作用：为全部业务表创建唯一索引、普通索引、外键与 CHECK 约束
-- 语法：MySQL 8.0（CHECK 约束需 8.0.16 及以上）
-- 执行顺序：第 3 个（共 5 个），依赖 02_create_tables.sql
-- 注意：
--   1. 本文件只应执行一次；重复执行会报 Duplicate key name / Duplicate foreign key
--   2. 如需重建，请重新执行 02 后再执行本文件
--   3. 外键按“先父表后子表”顺序添加
-- =============================================================

USE `scriptwander`;

-- -------------------------------------------------------------
-- 1. app_user 用户表
-- -------------------------------------------------------------
ALTER TABLE `app_user`
    ADD UNIQUE KEY `uk_user_username` (`username`),
    ADD UNIQUE KEY `uk_user_email` (`email`),
    ADD KEY `idx_user_role` (`role`),
    ADD KEY `idx_user_status` (`status`);

-- -------------------------------------------------------------
-- 2. work 作品表
-- -------------------------------------------------------------
ALTER TABLE `work`
    ADD KEY `idx_work_title` (`title`),
    ADD KEY `idx_work_author` (`author`),
    ADD KEY `idx_work_status` (`status`),
    ADD KEY `fk_work_created_by` (`created_by`),
    ADD CONSTRAINT `fk_work_created_by` FOREIGN KEY (`created_by`) REFERENCES `app_user` (`id`);

-- -------------------------------------------------------------
-- 3. submission 投稿表
-- -------------------------------------------------------------
ALTER TABLE `submission`
    ADD UNIQUE KEY `uk_submission_token` (`idempotency_token`),
    ADD KEY `idx_submission_user_status` (`user_id`, `status`),
    ADD KEY `idx_submission_status_created` (`status`, `created_at`),
    ADD KEY `idx_submission_geo` (`latitude`, `longitude`),
    ADD KEY `fk_submission_work` (`work_id`),
    ADD KEY `fk_submission_reviewer` (`reviewer_id`),
    ADD CONSTRAINT `fk_submission_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
    ADD CONSTRAINT `fk_submission_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`),
    ADD CONSTRAINT `fk_submission_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `app_user` (`id`),
    ADD CONSTRAINT `ck_submission_lat` CHECK (`latitude` BETWEEN -90 AND 90),
    ADD CONSTRAINT `ck_submission_lng` CHECK (`longitude` BETWEEN -180 AND 180),
    ADD CONSTRAINT `ck_submission_status` CHECK (`status` IN (0, 1, 2, 3));

-- -------------------------------------------------------------
-- 4. submission_image 投稿佐证图表
-- -------------------------------------------------------------
ALTER TABLE `submission_image`
    ADD KEY `idx_subimg_submission` (`submission_id`),
    ADD CONSTRAINT `fk_subimg_submission` FOREIGN KEY (`submission_id`) REFERENCES `submission` (`id`) ON DELETE CASCADE;

-- -------------------------------------------------------------
-- 5. location 点位表
-- -------------------------------------------------------------
ALTER TABLE `location`
    ADD UNIQUE KEY `uk_location_submission` (`submission_id`),
    ADD KEY `idx_location_status` (`status`),
    ADD KEY `idx_location_geo` (`latitude`, `longitude`),
    ADD KEY `idx_location_name` (`name`),
    ADD KEY `idx_location_hotness` (`hotness`),
    ADD KEY `fk_location_submitter` (`submitter_id`),
    ADD CONSTRAINT `fk_location_submitter` FOREIGN KEY (`submitter_id`) REFERENCES `app_user` (`id`),
    ADD CONSTRAINT `fk_location_submission` FOREIGN KEY (`submission_id`) REFERENCES `submission` (`id`),
    ADD CONSTRAINT `ck_location_lat` CHECK (`latitude` BETWEEN -90 AND 90),
    ADD CONSTRAINT `ck_location_lng` CHECK (`longitude` BETWEEN -180 AND 180),
    ADD CONSTRAINT `ck_location_status` CHECK (`status` IN (0, 1));

-- -------------------------------------------------------------
-- 6. location_work 点位-作品关联表
-- -------------------------------------------------------------
ALTER TABLE `location_work`
    ADD UNIQUE KEY `uk_lw_location_work` (`location_id`, `work_id`),
    ADD KEY `idx_lw_work` (`work_id`),
    ADD CONSTRAINT `fk_lw_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`) ON DELETE CASCADE,
    ADD CONSTRAINT `fk_lw_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`);

-- -------------------------------------------------------------
-- 7. checkin 打卡记录表
-- -------------------------------------------------------------
ALTER TABLE `checkin`
    ADD KEY `idx_checkin_location_time` (`location_id`, `checkin_time`),
    ADD KEY `idx_checkin_user_time` (`user_id`, `checkin_time`),
    ADD KEY `fk_checkin_location` (`location_id`),
    ADD CONSTRAINT `fk_checkin_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
    ADD CONSTRAINT `fk_checkin_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`),
    ADD CONSTRAINT `ck_checkin_status` CHECK (`status` IN (0, 1));

-- -------------------------------------------------------------
-- 8. checkin_image 打卡现场图表
-- -------------------------------------------------------------
ALTER TABLE `checkin_image`
    ADD KEY `idx_cimg_checkin` (`checkin_id`),
    ADD CONSTRAINT `fk_cimg_checkin` FOREIGN KEY (`checkin_id`) REFERENCES `checkin` (`id`) ON DELETE CASCADE;

-- -------------------------------------------------------------
-- 9. route 路线表
-- -------------------------------------------------------------
ALTER TABLE `route`
    ADD KEY `idx_route_status` (`status`),
    ADD KEY `idx_route_work_status` (`work_id`, `status`),
    ADD KEY `idx_route_creator_status` (`creator_id`, `status`),
    ADD KEY `idx_route_name` (`name`),
    ADD KEY `fk_route_creator` (`creator_id`),
    ADD KEY `fk_route_reviewer` (`reviewer_id`),
    ADD CONSTRAINT `fk_route_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`),
    ADD CONSTRAINT `fk_route_creator` FOREIGN KEY (`creator_id`) REFERENCES `app_user` (`id`),
    ADD CONSTRAINT `fk_route_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `app_user` (`id`),
    ADD CONSTRAINT `ck_route_status` CHECK (`status` IN (0, 1, 2, 3, 4, 5)),
    ADD CONSTRAINT `ck_route_source` CHECK (`source_type` IN (1, 2));

-- -------------------------------------------------------------
-- 10. route_stop 路线成员表
-- -------------------------------------------------------------
ALTER TABLE `route_stop`
    ADD UNIQUE KEY `uk_stop_route_order` (`route_id`, `stop_order`),
    ADD UNIQUE KEY `uk_stop_route_location` (`route_id`, `location_id`),
    ADD KEY `idx_stop_location` (`location_id`),
    ADD CONSTRAINT `fk_stop_route` FOREIGN KEY (`route_id`) REFERENCES `route` (`id`) ON DELETE CASCADE,
    ADD CONSTRAINT `fk_stop_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`);

-- -------------------------------------------------------------
-- 11. operation_log 操作日志表
-- -------------------------------------------------------------
ALTER TABLE `operation_log`
    ADD KEY `idx_oplog_user` (`user_id`),
    ADD KEY `idx_oplog_action` (`action`),
    ADD KEY `idx_oplog_created` (`created_at`),
    ADD CONSTRAINT `fk_oplog_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`);

-- -------------------------------------------------------------
-- 12. tag 标签表
-- -------------------------------------------------------------
ALTER TABLE `tag`
    ADD UNIQUE KEY `uk_tag_name` (`name`),
    ADD KEY `idx_tag_category` (`category`);

-- -------------------------------------------------------------
-- 13. location_tag 点位-标签关联表
-- -------------------------------------------------------------
ALTER TABLE `location_tag`
    ADD UNIQUE KEY `uk_location_tag` (`location_id`, `tag_id`),
    ADD KEY `fk_lt_tag` (`tag_id`),
    ADD CONSTRAINT `fk_lt_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`) ON DELETE CASCADE,
    ADD CONSTRAINT `fk_lt_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE;
