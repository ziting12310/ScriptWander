-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：05_demo_data.sql
-- 作用：导入开发 / 演示用业务数据（账号、作品、点位、打卡、路线）
-- 语法：MySQL 8.0
-- 执行顺序：第 5 个（共 5 个），依赖 01 ~ 04
-- 用法：可选执行；生产环境请勿导入
-- 说明：
--   1. 可重复执行：先清理业务表，再按名称重新写入，不依赖自增 id 起始值
--   2. 演示账号密码均为 123456，password 列存 BCrypt 哈希，不存明文
--      admin  ADMIN  可登录管理端
--      lin001 READER 可登录书友端
--   3. location.checkin_count / hotness 为演示用累计值，
--      与 checkin 明细条数不一一对应（明细仅保留 3 条用于展示）
--   4. 演示图片地址为示例路径，仓库中不含对应图片文件
-- =============================================================

USE `scriptwander`;

-- -------------------------------------------------------------
-- 1. 确保演示账号存在（BCrypt 哈希对应明文密码 123456）
-- -------------------------------------------------------------
INSERT INTO `app_user` (`username`, `password`, `email`, `role`, `status`)
SELECT 'admin', '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       'admin@scriptwander.local', 'ADMIN', 1
WHERE NOT EXISTS (SELECT 1 FROM `app_user` WHERE `username` = 'admin');

INSERT INTO `app_user` (`username`, `password`, `email`, `role`, `status`)
SELECT 'lin001', '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       'lin001@example.com', 'READER', 1
WHERE NOT EXISTS (SELECT 1 FROM `app_user` WHERE `username` = 'lin001');

SET @admin_id  = (SELECT `id` FROM `app_user` WHERE `username` = 'admin'  LIMIT 1);
SET @reader_id = (SELECT `id` FROM `app_user` WHERE `username` = 'lin001' LIMIT 1);

-- -------------------------------------------------------------
-- 2. 清理演示业务数据（保留 app_user 与 tag）
-- -------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM `checkin_image`;
DELETE FROM `checkin`;
DELETE FROM `route_stop`;
DELETE FROM `route`;
DELETE FROM `location_tag`;
DELETE FROM `location_work`;
DELETE FROM `location`;
DELETE FROM `work`;
DELETE FROM `submission_image`;
DELETE FROM `submission`;
SET FOREIGN_KEY_CHECKS = 1;

-- -------------------------------------------------------------
-- 3. 作品（含 1 部下架作品用于验证过滤）
-- -------------------------------------------------------------
INSERT INTO `work` (`title`, `author`, `summary`, `status`, `created_by`) VALUES
('边城', '沈从文', '以湘西小城茶峒为背景，写翠翠与傩送之间朦胧而克制的感情。', 1, @admin_id),
('从你的全世界路过', '张嘉佳', '短篇故事集，故事多发生在南京、重庆等城市街巷。', 1, @admin_id),
('长安十二时辰', '马伯庸', '唐天宝年间长安城一日之内化解危局的故事。', 0, @admin_id);

SET @work_biancheng = (SELECT `id` FROM `work` WHERE `title` = '边城' LIMIT 1);
SET @work_city      = (SELECT `id` FROM `work` WHERE `title` = '从你的全世界路过' LIMIT 1);

-- -------------------------------------------------------------
-- 4. 点位
--    source_type：1 用户投稿 / 2 官方创建
-- -------------------------------------------------------------
INSERT INTO `location`
(`name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `submitter_id`, `status`, `checkin_count`, `hotness`) VALUES
('茶峒渡口',         28.5673000, 109.4876000, '书中翠翠与祖父摆渡的渡口原型，位于湘西边城小镇。', '清水江边的老渡口，岸边有石阶与老树。', 2, NULL,       1, 12, 36),
('洪崖洞江畔',       29.5628000, 106.5787000, '书中主角沿江夜行片段取景于此，吊脚楼与江水相映。', '夜间灯火通明，可俯瞰嘉陵江。', 2, NULL,       1, 8, 24),
('先锋书店五台山店', 32.0583000, 118.7768000, '书中多次出现的城市书店，主人公在此停留。', '地下车库改造的书店，斜坡与十字架标志。', 1, @reader_id, 1, 5, 15),
('茶峒河街',         28.5691000, 109.4899000, '书中翠翠买丝线的河街。', '沿江石板街，两侧是木屋。', 2, NULL,       1, 0, 0),
('白塔',             28.5650000, 109.4851000, '书中结尾出现的白塔。', '渡口对岸小山包上的白塔。', 2, NULL,       1, 0, 0);

SET @loc_dukou      = (SELECT `id` FROM `location` WHERE `name` = '茶峒渡口'         LIMIT 1);
SET @loc_hongyadong = (SELECT `id` FROM `location` WHERE `name` = '洪崖洞江畔'       LIMIT 1);
SET @loc_xianfeng   = (SELECT `id` FROM `location` WHERE `name` = '先锋书店五台山店' LIMIT 1);
SET @loc_hejie      = (SELECT `id` FROM `location` WHERE `name` = '茶峒河街'         LIMIT 1);
SET @loc_baita      = (SELECT `id` FROM `location` WHERE `name` = '白塔'             LIMIT 1);

-- -------------------------------------------------------------
-- 5. 点位-作品关联（一个点位可关联多部作品）
-- -------------------------------------------------------------
INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`) VALUES
(@loc_dukou,      @work_biancheng, 1),
(@loc_hongyadong, @work_city,      1),
(@loc_xianfeng,   @work_city,      0),
(@loc_xianfeng,   @work_biancheng, 0),
(@loc_hejie,      @work_biancheng, 0),
(@loc_baita,      @work_biancheng, 0);

-- -------------------------------------------------------------
-- 6. 点位-标签关联（按标签名取 id，不依赖标签自增 id）
-- -------------------------------------------------------------
INSERT INTO `location_tag` (`location_id`, `tag_id`)
SELECT @loc_dukou, `id` FROM `tag` WHERE `name` = '古镇';

INSERT INTO `location_tag` (`location_id`, `tag_id`)
SELECT @loc_dukou, `id` FROM `tag` WHERE `name` = '江景';

INSERT INTO `location_tag` (`location_id`, `tag_id`)
SELECT @loc_hongyadong, `id` FROM `tag` WHERE `name` = '江景';

INSERT INTO `location_tag` (`location_id`, `tag_id`)
SELECT @loc_xianfeng, `id` FROM `tag` WHERE `name` = '书店';

-- -------------------------------------------------------------
-- 7. 打卡记录（仅书友账号，管理员按业务规则不可打卡）
-- -------------------------------------------------------------
INSERT INTO `checkin` (`user_id`, `location_id`, `content`, `status`, `checkin_time`) VALUES
(@reader_id, @loc_dukou,      '江水声很安静，像书里写的那样。',       1, NOW() - INTERVAL 2 DAY),
(@reader_id, @loc_hongyadong, '夜里看吊脚楼，灯光倒映在江面。',       1, NOW() - INTERVAL 1 DAY),
(@reader_id, @loc_dukou,      '渡口的老树还在，适合安静坐一会儿。',   1, NOW() - INTERVAL 3 HOUR);

SET @checkin_first  = (SELECT `id` FROM `checkin` WHERE `user_id` = @reader_id ORDER BY `id` ASC  LIMIT 1);
SET @checkin_second = (SELECT `id` FROM `checkin` WHERE `user_id` = @reader_id ORDER BY `id` ASC  LIMIT 1 OFFSET 1);
SET @checkin_third  = (SELECT `id` FROM `checkin` WHERE `user_id` = @reader_id ORDER BY `id` DESC LIMIT 1);

-- -------------------------------------------------------------
-- 8. 打卡图片
-- -------------------------------------------------------------
INSERT INTO `checkin_image` (`checkin_id`, `url`, `sort_order`) VALUES
(@checkin_first,  '/api/uploads/checkin/demo/tea.jpg',   0),
(@checkin_second, '/api/uploads/checkin/demo/river.jpg', 0),
(@checkin_third,  '/api/uploads/checkin/demo/tree.jpg',  0);

-- -------------------------------------------------------------
-- 9. 路线（2 条已发布官方路线 + 1 条书友草稿）
--    source_type：1 官方 / 2 用户自建
--    status：0 草稿 / 1 待审核 / 2 已发布
-- -------------------------------------------------------------
INSERT INTO `route`
(`name`, `work_id`, `summary`, `cover_url`, `source_type`, `creator_id`, `status`, `stop_count`) VALUES
('边城水岸三站',   @work_biancheng, '从渡口到白塔，走一遍书中的湘西水岸。',       NULL, 1, @admin_id,  2, 3),
('城市夜行两站',   @work_city,      '洪崖洞到先锋书店，城市夜色与书的对照。',     NULL, 1, @admin_id,  2, 2),
('我的边城小环线', @work_biancheng, '渡口与河街，适合半日慢走。',                 NULL, 2, @reader_id, 0, 2);

SET @route_shuian = (SELECT `id` FROM `route` WHERE `name` = '边城水岸三站'   LIMIT 1);
SET @route_yexing = (SELECT `id` FROM `route` WHERE `name` = '城市夜行两站'   LIMIT 1);
SET @route_mine   = (SELECT `id` FROM `route` WHERE `name` = '我的边城小环线' LIMIT 1);

-- -------------------------------------------------------------
-- 10. 路线成员（stop_order 从 1 开始）
-- -------------------------------------------------------------
INSERT INTO `route_stop` (`route_id`, `location_id`, `stop_order`, `note`) VALUES
(@route_shuian, @loc_dukou,      1, '起点：渡口'),
(@route_shuian, @loc_hejie,      2, '沿河街步行'),
(@route_shuian, @loc_baita,      3, '终点：白塔'),
(@route_yexing, @loc_hongyadong, 1, '夜景'),
(@route_yexing, @loc_xianfeng,   2, '室内收尾'),
(@route_mine,   @loc_dukou,      1, '先到渡口'),
(@route_mine,   @loc_hejie,      2, '再逛河街');
