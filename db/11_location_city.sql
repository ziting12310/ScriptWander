-- =============================================================
-- ScriptWander · 点位「城市」维度（LC-04 / B-08 多维筛选补齐）
-- 执行顺序：在 10_tag_taxonomy_and_real_data.sql 之后执行
-- 说明：city 存「城市 / 地区」可读名（直辖市用市名，自治州用简称），
--       供地图筛选抽屉做城市维度筛选，并作为点位展示信息。
-- =============================================================
USE scriptwander;
SET NAMES utf8mb4;

-- 1. 加字段（可重复执行）
SET @has_city := (SELECT COUNT(*) FROM information_schema.columns
                  WHERE table_schema = 'scriptwander' AND table_name = 'location' AND column_name = 'city');
SET @ddl := IF(@has_city = 0,
  'ALTER TABLE location ADD COLUMN city VARCHAR(32) NULL COMMENT ''所在城市 / 地区'' AFTER name',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 按实际所在地回填（13 个点位）
UPDATE location SET city = '湘西'   WHERE name IN ('茶峒渡口', '茶峒河街', '白塔', '翠翠岛');
UPDATE location SET city = '重庆'   WHERE name IN ('洪崖洞江畔', '江边旧书摊', '洪安古镇老街');
UPDATE location SET city = '南京'   WHERE name IN ('先锋书店五台山店', '南京·颐和路公馆区');
UPDATE location SET city = '怀化'   WHERE name = '沅陵·中南门码头';
UPDATE location SET city = '上海'   WHERE name = '上海·步高里';
UPDATE location SET city = '北京'   WHERE name = '北京·琉璃厂西街';
UPDATE location SET city = '哈尔滨' WHERE name = '萧红故居';

-- 3. 索引（可重复执行）
SET @has_idx := (SELECT COUNT(*) FROM information_schema.statistics
                 WHERE table_schema = 'scriptwander' AND table_name = 'location' AND index_name = 'idx_location_city');
SET @ddl2 := IF(@has_idx = 0,
  'ALTER TABLE location ADD INDEX idx_location_city (city)',
  'SELECT 1');
PREPARE stmt2 FROM @ddl2;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;

-- 4. 校验：不应再有 NULL 城市
SELECT city, COUNT(*) AS points FROM location GROUP BY city ORDER BY points DESC, city;
SELECT COUNT(*) AS missing_city FROM location WHERE city IS NULL;
