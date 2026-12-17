-- =============================================================
-- ScriptWander 演示种子数据（作品 / 点位 / 标签 / 打卡）
-- 可重复执行：先清空业务表再按固定 id 写入
-- 依赖：01-schema.sql 已执行；app_user 中已有 admin(id=1) 与 lin001(id=2)
-- =============================================================

USE `scriptwander`;

SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM `checkin_image`;
DELETE FROM `checkin`;
DELETE FROM `location_tag`;
DELETE FROM `location_work`;
DELETE FROM `location`;
DELETE FROM `tag`;
DELETE FROM `work`;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO `work` (`id`, `title`, `author`, `summary`, `status`, `created_by`) VALUES
(1, '边城', '沈从文', '以湘西小城茶峒为背景，写翠翠与傩送之间朦胧而克制的感情。', 1, 1),
(2, '从你的全世界路过', '张嘉佳', '短篇故事集，故事多发生在南京、重庆等城市街巷。', 1, 1),
(3, '长安十二时辰', '马伯庸', '唐天宝年间长安城一日之内化解危局的故事。', 0, 1);

INSERT INTO `location` (`id`, `name`, `latitude`, `longitude`, `reason`, `description`, `source_type`, `status`, `checkin_count`, `hotness`) VALUES
(1, '茶峒渡口', 28.5673000, 109.4876000, '书中翠翠与祖父摆渡的渡口原型，位于湘西边城小镇。', '清水江边的老渡口，岸边有石阶与老树。', 2, 1, 12, 36),
(2, '洪崖洞江畔', 29.5628000, 106.5787000, '书中主角沿江夜行片段取景于此，吊脚楼与江水相映。', '夜间灯火通明，可俯瞰嘉陵江。', 2, 1, 8, 24),
(3, '先锋书店五台山店', 32.0583000, 118.7768000, '书中多次出现的城市书店，主人公在此停留。', '地下车库改造的书店，斜坡与十字架标志。', 1, 1, 5, 15);

INSERT INTO `location_work` (`location_id`, `work_id`, `is_primary`) VALUES
(1, 1, 1),
(2, 2, 1),
(3, 2, 0),
(3, 1, 0);

INSERT INTO `tag` (`id`, `name`, `category`) VALUES
(1, '古镇', 'theme'),
(2, '江景', 'theme'),
(3, '书店', 'genre');

INSERT INTO `location_tag` (`location_id`, `tag_id`) VALUES
(1, 1),
(1, 2),
(2, 2),
(3, 3);

INSERT INTO `checkin` (`id`, `user_id`, `location_id`, `content`, `status`, `checkin_time`) VALUES
(1, 2, 1, '江水声很安静，像书里写的那样。', 1, NOW() - INTERVAL 2 DAY),
(2, 2, 2, '夜里看吊脚楼，灯光倒映在江面。', 1, NOW() - INTERVAL 1 DAY),
(3, 1, 1, '渡口的老树还在，适合安静坐一会儿。', 1, NOW() - INTERVAL 3 HOUR);

INSERT INTO `checkin_image` (`checkin_id`, `url`, `sort_order`) VALUES
(1, '/api/uploads/checkin/demo/tea.jpg', 0),
(2, '/api/uploads/checkin/demo/river.jpg', 0),
(3, '/api/uploads/checkin/demo/tree.jpg', 0);
