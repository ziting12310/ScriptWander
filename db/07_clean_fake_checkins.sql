-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：07_clean_fake_checkins.sql
-- 作用：清理演示脚本写入的编造打卡记录，并把点位的打卡次数 / 热度按真实明细重算
-- 语法：MySQL 8.0
-- 执行顺序：在 05 / 06 之后执行；可重复执行
-- 说明：
--   1. 只删除演示账号（lin001 / demo_reader / demo_banned）名下的打卡，
--      真实用户自己打的卡不受影响
--   2. checkin_count / hotness 不再手工维护，统一按 checkin 明细重算，
--      与后端打卡规则一致：checkin_count = 明细条数，hotness = 明细条数 × 3
--   3. 打卡图片随打卡明细一并删除，不会留下孤立文件记录
-- =============================================================

USE `scriptwander`;

-- -------------------------------------------------------------
-- 0. 执行前预览：当前可疑数据量
-- -------------------------------------------------------------
SELECT COUNT(*) AS `演示账号打卡条数`
FROM `checkin`
WHERE `user_id` IN (SELECT `id` FROM `app_user`
                     WHERE `username` IN ('lin001', 'demo_reader', 'demo_banned'));

SELECT `name`, `checkin_count`, `hotness`
FROM `location`
WHERE `checkin_count` <> 0 OR `hotness` <> 0;

-- -------------------------------------------------------------
-- 1. 删除演示账号的打卡图片
-- -------------------------------------------------------------
DELETE FROM `checkin_image`
WHERE `checkin_id` IN (
    SELECT `id` FROM `checkin`
    WHERE `user_id` IN (SELECT `id` FROM `app_user`
                         WHERE `username` IN ('lin001', 'demo_reader', 'demo_banned'))
);

-- -------------------------------------------------------------
-- 2. 删除演示账号的打卡记录
-- -------------------------------------------------------------
DELETE FROM `checkin`
WHERE `user_id` IN (SELECT `id` FROM `app_user`
                     WHERE `username` IN ('lin001', 'demo_reader', 'demo_banned'));

-- -------------------------------------------------------------
-- 3. 按真实明细重算全部点位计数（无打卡即为 0）
-- -------------------------------------------------------------
UPDATE `location` `l`
SET `l`.`checkin_count` = (
        SELECT COUNT(*) FROM `checkin` `c`
        WHERE `c`.`location_id` = `l`.`id` AND `c`.`status` = 1
    ),
    `l`.`hotness` = (
        SELECT COUNT(*) FROM `checkin` `c`
        WHERE `c`.`location_id` = `l`.`id` AND `c`.`status` = 1
    ) * 3;

-- -------------------------------------------------------------
-- 4. 结果校验（预期：残留 0 条；所有点位计数与明细一致）
-- -------------------------------------------------------------
SELECT COUNT(*) AS `剩余演示打卡条数`
FROM `checkin`
WHERE `user_id` IN (SELECT `id` FROM `app_user`
                     WHERE `username` IN ('lin001', 'demo_reader', 'demo_banned'));

SELECT `l`.`name`, `l`.`checkin_count`, `l`.`hotness`,
       (SELECT COUNT(*) FROM `checkin` `c`
         WHERE `c`.`location_id` = `l`.`id` AND `c`.`status` = 1) AS `明细条数`
FROM `location` `l`
ORDER BY `l`.`checkin_count` DESC;
