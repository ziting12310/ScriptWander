-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：06_demo_three_roles.sql
-- 作用：三类演示账号的成套演示数据（书友 / 管理员 / 被封禁书友）
-- 语法：MySQL 8.0
-- 执行顺序：在 04_init_data.sql 之后执行；与 05_demo_data.sql 可共存
--           建议顺序：01 → 02 → 03 → 04 → 05 → 06
-- 用法：mysql -u root -p scriptwander < db/06_demo_three_roles.sql
-- 说明：
--   1. 三个账号密码统一为 123456，password 列写 BCrypt 哈希，不存明文
--   2. 脚本可重复执行：先按名称清理本脚本产生的数据，再重新写入
--   3. 不删除 05 生成的基础作品 / 点位，只清理本脚本自己的演示记录
--   4. 演示图片为示例路径，仓库中不含对应图片文件
-- =============================================================

USE `scriptwander`;
SET NAMES utf8mb4;

-- -------------------------------------------------------------
-- 1. 三个演示账号（BCrypt 哈希对应明文 123456）
--    demo_reader  READER  正常书友，数据最完整
--    demo_admin   ADMIN   管理员，用于审核与后台演示
--    demo_banned  READER  已封禁书友，用于验证封禁拦截
-- -------------------------------------------------------------
INSERT INTO `app_user` (`username`, `password`, `email`, `role`, `status`)
SELECT 'demo_reader', '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       'demo_reader@example.com', 'READER', 1
WHERE NOT EXISTS (SELECT 1 FROM `app_user` WHERE `username` = 'demo_reader');

INSERT INTO `app_user` (`username`, `password`, `email`, `role`, `status`)
SELECT 'demo_admin', '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       'demo_admin@example.com', 'ADMIN', 1
WHERE NOT EXISTS (SELECT 1 FROM `app_user` WHERE `username` = 'demo_admin');

INSERT INTO `app_user` (`username`, `password`, `email`, `role`, `status`)
SELECT 'demo_banned', '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       'demo_banned@example.com', 'READER', 0
WHERE NOT EXISTS (SELECT 1 FROM `app_user` WHERE `username` = 'demo_banned');

-- 保证角色 / 状态可直接演示（重复执行也不会漂移）
UPDATE `app_user` SET `password` = '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       `role` = 'READER', `status` = 1 WHERE `username` = 'demo_reader';
UPDATE `app_user` SET `password` = '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       `role` = 'ADMIN',  `status` = 1 WHERE `username` = 'demo_admin';
UPDATE `app_user` SET `password` = '$2a$10$6ycQsLX8VgMRoeC.h1iMyuVGz377m1B11UEjrey0Xr./rsfcC89pW',
       `role` = 'READER', `status` = 0 WHERE `username` = 'demo_banned';

SET @reader = (SELECT `id` FROM `app_user` WHERE `username` = 'demo_reader' LIMIT 1);
SET @admin  = (SELECT `id` FROM `app_user` WHERE `username` = 'demo_admin'  LIMIT 1);
SET @banned = (SELECT `id` FROM `app_user` WHERE `username` = 'demo_banned' LIMIT 1);

-- -------------------------------------------------------------
-- 2. 基础作品（05 已导入则复用，未导入则补建）
-- -------------------------------------------------------------
INSERT INTO `work` (`title`, `author`, `summary`, `status`, `created_by`)
SELECT '边城', '沈从文', '以湘西小城茶峒为背景，写翠翠与傩送之间朦胧而克制的感情。', 1, @admin
WHERE NOT EXISTS (SELECT 1 FROM `work` WHERE `title` = '边城');

INSERT INTO `work` (`title`, `author`, `summary`, `status`, `created_by`)
SELECT '从你的全世界路过', '张嘉佳', '短篇故事集，故事多发生在南京、重庆等城市街巷。', 1, @admin
WHERE NOT EXISTS (SELECT 1 FROM `work` WHERE `title` = '从你的全世界路过');

SET @work_biancheng = (SELECT `id` FROM `work` WHERE `title` = '边城' LIMIT 1);
SET @work_city      = (SELECT `id` FROM `work` WHERE `title` = '从你的全世界路过' LIMIT 1);

-- -------------------------------------------------------------
-- 3. 基础点位（打卡与路线要用；05 已导入则复用）
-- -------------------------------------------------------------
INSERT INTO `location`
(`name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `submitter_id`, `status`, `checkin_count`, `hotness`)
SELECT '茶峒渡口', 28.5673000, 109.4876000, '书中翠翠与祖父摆渡的渡口原型，位于湘西边城小镇。',
       '清水江边的老渡口，岸边有石阶与老树。', 2, NULL, 1, 12, 36
WHERE NOT EXISTS (SELECT 1 FROM `location` WHERE `name` = '茶峒渡口');

INSERT INTO `location`
(`name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `submitter_id`, `status`, `checkin_count`, `hotness`)
SELECT '茶峒河街', 28.5691000, 109.4899000, '书中翠翠买丝线的河街。', '沿江石板街，两侧是木屋。',
       2, NULL, 1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM `location` WHERE `name` = '茶峒河街');

INSERT INTO `location`
(`name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `submitter_id`, `status`, `checkin_count`, `hotness`)
SELECT '白塔', 28.5650000, 109.4851000, '书中结尾出现的白塔。', '渡口对岸小山包上的白塔。',
       2, NULL, 1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM `location` WHERE `name` = '白塔');

INSERT INTO `location`
(`name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `submitter_id`, `status`, `checkin_count`, `hotness`)
SELECT '洪崖洞江畔', 29.5628000, 106.5787000, '书中主角沿江夜行片段取景于此，吊脚楼与江水相映。',
       '夜间灯火通明，可俯瞰嘉陵江。', 2, NULL, 1, 8, 24
WHERE NOT EXISTS (SELECT 1 FROM `location` WHERE `name` = '洪崖洞江畔');

SET @loc_dukou      = (SELECT `id` FROM `location` WHERE `name` = '茶峒渡口'   LIMIT 1);
SET @loc_hejie      = (SELECT `id` FROM `location` WHERE `name` = '茶峒河街'   LIMIT 1);
SET @loc_baita      = (SELECT `id` FROM `location` WHERE `name` = '白塔'       LIMIT 1);
SET @loc_hongyadong = (SELECT `id` FROM `location` WHERE `name` = '洪崖洞江畔' LIMIT 1);

-- 基础点位与作品的关联（缺失才补）
INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`)
SELECT @loc_dukou, @work_biancheng, 1
WHERE NOT EXISTS (SELECT 1 FROM `location_work` WHERE `location_id` = @loc_dukou AND `work_id` = @work_biancheng);
INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`)
SELECT @loc_hejie, @work_biancheng, 0
WHERE NOT EXISTS (SELECT 1 FROM `location_work` WHERE `location_id` = @loc_hejie AND `work_id` = @work_biancheng);
INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`)
SELECT @loc_baita, @work_biancheng, 0
WHERE NOT EXISTS (SELECT 1 FROM `location_work` WHERE `location_id` = @loc_baita AND `work_id` = @work_biancheng);
INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`)
SELECT @loc_hongyadong, @work_city, 1
WHERE NOT EXISTS (SELECT 1 FROM `location_work` WHERE `location_id` = @loc_hongyadong AND `work_id` = @work_city);

-- -------------------------------------------------------------
-- 4. 清理本脚本自己的演示数据（保留 05 的基础数据）
-- -------------------------------------------------------------
DELETE FROM `checkin_image`
WHERE `checkin_id` IN (SELECT `id` FROM `checkin` WHERE `user_id` IN (@reader, @banned));

DELETE FROM `checkin` WHERE `user_id` IN (@reader, @banned);

DELETE FROM `route_stop`
WHERE `route_id` IN (
    SELECT `id` FROM `route`
    WHERE `creator_id` IN (@reader, @admin)
      AND `name` IN ('我的江边散步', '河街到白塔', '翠翠岛半日线')
);

DELETE FROM `route`
WHERE `creator_id` IN (@reader, @admin)
  AND `name` IN ('我的江边散步', '河街到白塔', '翠翠岛半日线');

DELETE FROM `location_tag`
WHERE `location_id` IN (
    SELECT `id` FROM `location` WHERE `name` IN ('翠翠岛', '酉水老码头', '书中虚构的桥', '江边旧书摊')
);

DELETE FROM `location_work`
WHERE `location_id` IN (
    SELECT `id` FROM `location` WHERE `name` IN ('翠翠岛', '酉水老码头', '书中虚构的桥', '江边旧书摊')
);

DELETE FROM `location`
WHERE `name` IN ('翠翠岛', '酉水老码头', '书中虚构的桥', '江边旧书摊');

DELETE FROM `submission_image`
WHERE `submission_id` IN (SELECT `id` FROM `submission` WHERE `user_id` IN (@reader, @banned));

DELETE FROM `submission` WHERE `user_id` IN (@reader, @banned);

-- -------------------------------------------------------------
-- 5. 投稿（三份数据各自覆盖 待审核 / 已通过 / 已拒绝）
-- -------------------------------------------------------------
INSERT INTO `submission`
(`user_id`, `work_id`, `name`, `latitude`, `longitude`, `reason`, `description`,
 `status`, `review_comment`, `reviewer_id`, `reviewed_at`, `idempotency_token`, `created_at`)
VALUES
(@reader, @work_biancheng, '酉水老码头', 28.5702000, 109.4910000,
 '书中爷爷撑船靠岸的旧码头，现实中的石阶位置可对应。',
 '码头石阶保存完整，旁边有一棵老柳树。',
 0, NULL, NULL, NULL, 'demo-reader-pending-001', NOW() - INTERVAL 1 DAY),

(@reader, @work_biancheng, '翠翠岛', 28.5660000, 109.4860000,
 '书中翠翠常去的江心小岛，渡口对岸即是。',
 '岛上竹林成片，石阶通向小山顶，可俯瞰渡口。',
 1, '原文对应清晰，佐证图充分，已上线。', @admin, NOW() - INTERVAL 2 DAY,
 'demo-reader-approved-001', NOW() - INTERVAL 3 DAY),

(@reader, @work_city, '书中虚构的桥', 29.5600000, 106.5750000,
 '感觉故事里主角经过的桥就在这一带。',
 '沿江步行桥，夜里灯光偏黄。',
 2, '原文未提及此处，缺少可核对的篇章依据，建议补充章节原文后再投。', @admin,
 NOW() - INTERVAL 4 DAY, 'demo-reader-rejected-001', NOW() - INTERVAL 5 DAY),

(@banned, @work_city, '江边旧书摊', 29.5580000, 106.5800000,
 '书中写到主角在江边旧书摊翻到一本旧书，位置与这里吻合。',
 '摊主傍晚出摊，主要卖旧文学书。',
 1, '位置与书中描写一致，已上线。', @admin, NOW() - INTERVAL 6 DAY,
 'demo-banned-approved-001', NOW() - INTERVAL 7 DAY);

-- 佐证图片
INSERT INTO `submission_image` (`submission_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/submission/demo/cuicui-1.jpg', 0 FROM `submission`
WHERE `idempotency_token` = 'demo-reader-approved-001';
INSERT INTO `submission_image` (`submission_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/submission/demo/cuicui-2.jpg', 1 FROM `submission`
WHERE `idempotency_token` = 'demo-reader-approved-001';
INSERT INTO `submission_image` (`submission_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/submission/demo/matou-1.jpg', 0 FROM `submission`
WHERE `idempotency_token` = 'demo-reader-pending-001';
INSERT INTO `submission_image` (`submission_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/submission/demo/qiao-1.jpg', 0 FROM `submission`
WHERE `idempotency_token` = 'demo-reader-rejected-001';
INSERT INTO `submission_image` (`submission_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/submission/demo/shutan-1.jpg', 0 FROM `submission`
WHERE `idempotency_token` = 'demo-banned-approved-001';

-- -------------------------------------------------------------
-- 6. 审核通过生成的上线点位（用户投稿来源，source_type = 1）
-- -------------------------------------------------------------
INSERT INTO `location`
(`name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `submitter_id`,
 `submission_id`, `status`, `checkin_count`, `hotness`)
VALUES
('翠翠岛', 28.5660000, 109.4860000,
 '书中翠翠常去的江心小岛，渡口对岸即是。', '岛上竹林成片，石阶通向小山顶。',
 1, @reader, (SELECT `id` FROM `submission` WHERE `idempotency_token` = 'demo-reader-approved-001'), 1, 1, 3),

('江边旧书摊', 29.5580000, 106.5800000,
 '书中写到主角在江边旧书摊翻到一本旧书，位置与这里吻合。', '摊主傍晚出摊，主要卖旧文学书。',
 1, @banned, (SELECT `id` FROM `submission` WHERE `idempotency_token` = 'demo-banned-approved-001'), 1, 1, 3);

SET @loc_cuicui = (SELECT `id` FROM `location` WHERE `name` = '翠翠岛'       LIMIT 1);
SET @loc_books  = (SELECT `id` FROM `location` WHERE `name` = '江边旧书摊' LIMIT 1);

INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`) VALUES
(@loc_cuicui, @work_biancheng, 1),
(@loc_books,  @work_city,      1);

INSERT INTO `location_tag` (`location_id`, `tag_id`)
SELECT @loc_cuicui, `id` FROM `tag` WHERE `name` = '江景';
INSERT INTO `location_tag` (`location_id`, `tag_id`)
SELECT @loc_books, `id` FROM `tag` WHERE `name` = '书店';

-- -------------------------------------------------------------
-- 7. 打卡（管理员按角色矩阵不产生打卡）
--    demo_reader：翠翠岛 / 茶峒渡口 / 洪崖洞江畔
--        → 官方路线「边城水岸三站」进度 1/3；「城市夜行两站」进度 1/2
--    demo_banned：江边旧书摊（封禁后记录仍保留展示）
-- -------------------------------------------------------------
INSERT INTO `checkin` (`user_id`, `location_id`, `content`, `status`, `checkin_time`) VALUES
(@reader, @loc_cuicui,      '岛上很静，风吹竹林的声音和书里写的一样。', 1, NOW() - INTERVAL 5 HOUR),
(@reader, @loc_dukou,       '渡口的老树还在，适合安静坐一会儿。',       1, NOW() - INTERVAL 1 DAY),
(@reader, @loc_hongyadong,  '夜里看吊脚楼，灯光倒映在江面。',           1, NOW() - INTERVAL 2 DAY),
(@banned, @loc_books,       '在地下书店的斜坡上站了很久。',             1, NOW() - INTERVAL 3 DAY);

INSERT INTO `checkin_image` (`checkin_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/checkin/demo/cuicui.jpg', 0 FROM `checkin`
WHERE `user_id` = @reader AND `location_id` = @loc_cuicui;

INSERT INTO `checkin_image` (`checkin_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/checkin/demo/dukou.jpg', 0 FROM `checkin`
WHERE `user_id` = @reader AND `location_id` = @loc_dukou;

INSERT INTO `checkin_image` (`checkin_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/checkin/demo/river.jpg', 0 FROM `checkin`
WHERE `user_id` = @reader AND `location_id` = @loc_hongyadong;

INSERT INTO `checkin_image` (`checkin_id`, `url`, `sort_order`)
SELECT `id`, '/api/uploads/checkin/demo/books.jpg', 0 FROM `checkin`
WHERE `user_id` = @banned AND `location_id` = @loc_books;

-- -------------------------------------------------------------
-- 8. 路线
--    demo_reader：1 条草稿（可编辑 / 删除）+ 1 条待审核（可撤回，进入管理员审核队列）
--    demo_admin ：1 条已发布官方路线（含书友投稿上线的点位）
-- -------------------------------------------------------------
INSERT INTO `route`
(`name`, `work_id`, `summary`, `source_type`, `creator_id`, `status`, `stop_count`)
VALUES
('我的江边散步', @work_biancheng, '渡口与翠翠岛，适合傍晚慢走。', 2, @reader, 0, 2),
('河街到白塔',   @work_biancheng, '沿河街走到白塔，复刻书中结尾那一段。', 2, @reader, 1, 2),
('翠翠岛半日线', @work_biancheng, '官方推荐：从渡口摆渡上岛，半日可完成。', 1, @admin, 2, 2);

SET @route_draft    = (SELECT `id` FROM `route` WHERE `name` = '我的江边散步' LIMIT 1);
SET @route_pending  = (SELECT `id` FROM `route` WHERE `name` = '河街到白塔'   LIMIT 1);
SET @route_official = (SELECT `id` FROM `route` WHERE `name` = '翠翠岛半日线' LIMIT 1);

INSERT INTO `route_stop` (`route_id`, `location_id`, `stop_order`, `note`) VALUES
(@route_draft,    @loc_dukou,  1, '先到渡口'),
(@route_draft,    @loc_cuicui, 2, '再摆渡上岛'),
(@route_pending,  @loc_hejie,  1, '从河街起步'),
(@route_pending,  @loc_baita,  2, '终点：白塔'),
(@route_official, @loc_dukou,  1, '起点：渡口'),
(@route_official, @loc_cuicui, 2, '终点：翠翠岛');

-- =============================================================
-- 9. 自检（需要时手动执行，默认注释）
-- =============================================================
-- 账号与状态
-- SELECT `id`, `username`, `role`, `status` FROM `app_user`
--  WHERE `username` IN ('demo_reader', 'demo_admin', 'demo_banned');
-- 投稿状态分布（预期：待审核 1 / 已通过 2 / 已拒绝 1）
-- SELECT `u`.`username`, `s`.`name`, `s`.`status`, `s`.`review_comment`
--   FROM `submission` `s` JOIN `app_user` `u` ON `u`.`id` = `s`.`user_id`
--  WHERE `u`.`username` IN ('demo_reader', 'demo_banned') ORDER BY `s`.`id`;
-- 路线与成员（预期：草稿 1 / 待审核 1 / 已发布 1）
-- SELECT `r`.`name`, `r`.`status`, `r`.`source_type`, COUNT(`rs`.`id`) AS `stops`
--   FROM `route` `r` LEFT JOIN `route_stop` `rs` ON `rs`.`route_id` = `r`.`id`
--  WHERE `r`.`name` IN ('我的江边散步', '河街到白塔', '翠翠岛半日线')
--  GROUP BY `r`.`id`;
-- 打卡数（预期 demo_reader 3 条 / demo_banned 1 条 / demo_admin 0 条）
-- SELECT `u`.`username`, COUNT(`c`.`id`) AS `checkins`
--   FROM `app_user` `u` LEFT JOIN `checkin` `c` ON `c`.`user_id` = `u`.`id`
--  WHERE `u`.`username` IN ('demo_reader', 'demo_admin', 'demo_banned')
--  GROUP BY `u`.`id`;
