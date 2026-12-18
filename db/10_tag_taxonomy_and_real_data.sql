-- =============================================================
-- ScriptWander · 标签体系扩充 + 真实作品 / 真实点位数据
-- 执行顺序：在 09_user_message.sql 之后执行
-- 说明：
--   1) 标签改为四维分类：theme 题材 / scene 场景 / genre 体裁 / dynasty 朝代
--   2) 修正两条历史脏数据（location#5、work#3 的中文在早期导入时丢失，只剩 "?"）
--   3) 新增 4 部真实作品、5 个真实点位（经纬度取景点实际位置），并补齐全部点位的标签
-- =============================================================
USE scriptwander;
SET NAMES utf8mb4;

-- ---------- 1. 标签分类口径统一 ----------
-- 书店 原本被误标为 genre（体裁），它是地点类型，改为 scene
UPDATE tag SET category = 'scene' WHERE name = '书店';

INSERT INTO tag (name, category) VALUES
  -- 题材：作品气质 / 地理性格
  ('市井', 'theme'),
  ('边地', 'theme'),
  ('旧城', 'theme'),
  ('夜游', 'theme'),
  ('田园', 'theme'),
  -- 场景：地点本身是什么
  ('渡口', 'scene'),
  ('河街', 'scene'),
  ('码头', 'scene'),
  ('旧居', 'scene'),
  ('塔', 'scene'),
  ('弄堂', 'scene'),
  ('老街', 'scene'),
  -- 体裁
  ('小说', 'genre'),
  ('散文', 'genre'),
  -- 朝代 / 年代
  ('民国', 'dynasty'),
  ('当代', 'dynasty')
ON DUPLICATE KEY UPDATE category = VALUES(category);

-- ---------- 2. 修正历史脏数据 ----------
-- location#5：原 name / reason 全为 "?"，且与「白塔」坐标完全重合（被 3 条路线当作站点引用，不能直接删）
UPDATE location
SET name        = '洪安古镇老街',
    latitude    = 28.5652000,
    longitude   = 109.4917000,
    reason      = '《边城》写茶峒人过河赶场的日常，清水江对岸就是重庆秀山的洪安古镇，老码头与吊脚楼至今仍在。',
    description = '洪安古镇与茶峒一江之隔，由一座石桥相连，是书里“过河”最贴近的现实场景。'
WHERE id = 5;

-- work#3：原 title / author / summary 全为 "?"（且处于下架状态，无任何点位 / 路线引用），重写为《湘行散记》
UPDATE work
SET title   = '湘行散记',
    author  = '沈从文',
    summary = '沈从文 1934 年返乡途中写给妻子的书信结集，沿沅水一路记下码头、水手、纤夫与吊脚楼人家。',
    status  = 1
WHERE id = 3;

-- ---------- 3. 真实作品 ----------
INSERT INTO work (title, author, summary, status, created_by)
SELECT '呼兰河传', '萧红', '以呼兰小城为背景的回忆体小说，写祖父的后花园、小团圆媳妇与有二伯，冷峻又温柔。', 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM work WHERE title = '呼兰河传');

INSERT INTO work (title, author, summary, status, created_by)
SELECT '长恨歌', '王安忆', '王琦瑶从 1940 年代“上海小姐”到 1980 年代的一生，弄堂、舞厅与流言构成一座城的侧影。', 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM work WHERE title = '长恨歌');

INSERT INTO work (title, author, summary, status, created_by)
SELECT '城南旧事', '林海音', '英子在北京城南胡同里的童年：惠安馆、骆驼队、旧书摊，成长与告别同时发生。', 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM work WHERE title = '城南旧事');

-- ---------- 4. 真实点位（经纬度为地标实际位置） ----------
INSERT INTO location (name, latitude, longitude, reason, description, source_type, status)
SELECT '沅陵·中南门码头', 28.4567000, 110.3958000,
       '《湘行散记·沅陵的人》写辰河岸边的码头、纤夫与吊脚楼，中南门一带正是当年的水码头。',
       '沅水与酉水在此汇合，老码头石阶仍在，可对照书中“河水涨落”的描写。', 2, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM location WHERE name = '沅陵·中南门码头');

INSERT INTO location (name, latitude, longitude, reason, description, source_type, status)
SELECT '南京·颐和路公馆区', 32.0632000, 118.7660000,
       '《从你的全世界路过》多篇故事发生在南京街巷，颐和路的梧桐与民国公馆是最典型的城市底片。',
       '整片街区保留两百余座民国公馆，适合黄昏散步。', 2, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM location WHERE name = '南京·颐和路公馆区');

INSERT INTO location (name, latitude, longitude, reason, description, source_type, status)
SELECT '萧红故居', 45.9836000, 126.5980000,
       '《呼兰河传》写的呼兰小城就是萧红的故乡，故居与后花园是书中“祖父的花园”原型。',
       '哈尔滨市呼兰区，五间正房与后花园对外开放。', 2, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM location WHERE name = '萧红故居');

INSERT INTO location (name, latitude, longitude, reason, description, source_type, status)
SELECT '上海·步高里', 31.2099000, 121.4567000,
       '《长恨歌》里王琦瑶住的弄堂、进进出出的后门与灶披间，步高里这样的石库门里弄是最贴近的样子。',
       '陕西南路 287 弄，1930 年建成的石库门里弄，弄口牌坊为标志。', 2, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM location WHERE name = '上海·步高里');

INSERT INTO location (name, latitude, longitude, reason, description, source_type, status)
SELECT '北京·琉璃厂西街', 39.8944000, 116.3906000,
       '《城南旧事》里英子在城南胡同长大，琉璃厂的旧书铺、字画摊正是老北京城南的市井底色。',
       '北京西城区，清代以来书肆聚集之地，至今仍有中国书店与老字号铺面。', 2, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM location WHERE name = '北京·琉璃厂西街');

-- ---------- 5. 点位 ↔ 作品 关联 ----------
INSERT INTO location_work (location_id, work_id, is_primary)
SELECT l.id, w.id, 1 FROM location l JOIN work w ON w.title = '湘行散记'
WHERE l.name = '沅陵·中南门码头'
  AND NOT EXISTS (SELECT 1 FROM location_work lw WHERE lw.location_id = l.id AND lw.work_id = w.id);

INSERT INTO location_work (location_id, work_id, is_primary)
SELECT l.id, w.id, 1 FROM location l JOIN work w ON w.title = '从你的全世界路过'
WHERE l.name = '南京·颐和路公馆区'
  AND NOT EXISTS (SELECT 1 FROM location_work lw WHERE lw.location_id = l.id AND lw.work_id = w.id);

INSERT INTO location_work (location_id, work_id, is_primary)
SELECT l.id, w.id, 1 FROM location l JOIN work w ON w.title = '呼兰河传'
WHERE l.name = '萧红故居'
  AND NOT EXISTS (SELECT 1 FROM location_work lw WHERE lw.location_id = l.id AND lw.work_id = w.id);

INSERT INTO location_work (location_id, work_id, is_primary)
SELECT l.id, w.id, 1 FROM location l JOIN work w ON w.title = '长恨歌'
WHERE l.name = '上海·步高里'
  AND NOT EXISTS (SELECT 1 FROM location_work lw WHERE lw.location_id = l.id AND lw.work_id = w.id);

INSERT INTO location_work (location_id, work_id, is_primary)
SELECT l.id, w.id, 1 FROM location l JOIN work w ON w.title = '城南旧事'
WHERE l.name = '北京·琉璃厂西街'
  AND NOT EXISTS (SELECT 1 FROM location_work lw WHERE lw.location_id = l.id AND lw.work_id = w.id);

-- ---------- 6. 补齐全部点位的标签 ----------
DELETE FROM location_tag
WHERE location_id IN (SELECT id FROM location WHERE name IN (
  '茶峒渡口','洪崖洞江畔','先锋书店五台山店','茶峒河街','洪安古镇老街','白塔','翠翠岛','江边旧书摊',
  '沅陵·中南门码头','南京·颐和路公馆区','萧红故居','上海·步高里','北京·琉璃厂西街'));

INSERT INTO location_tag (location_id, tag_id)
SELECT l.id, t.id FROM location l JOIN tag t
WHERE (l.name = '茶峒渡口'           AND t.name IN ('古镇','江景','渡口','边地','小说','民国'))
   OR (l.name = '洪崖洞江畔'         AND t.name IN ('江景','市井','夜游','老街','小说','当代'))
   OR (l.name = '先锋书店五台山店'   AND t.name IN ('书店','旧城','小说','当代'))
   OR (l.name = '茶峒河街'           AND t.name IN ('古镇','河街','老街','边地','小说'))
   OR (l.name = '洪安古镇老街'       AND t.name IN ('古镇','老街','码头','边地','小说'))
   OR (l.name = '白塔'               AND t.name IN ('塔','田园','边地','小说','民国'))
   OR (l.name = '翠翠岛'             AND t.name IN ('江景','田园','边地','小说'))
   OR (l.name = '江边旧书摊'         AND t.name IN ('书店','江景','市井','当代'))
   OR (l.name = '沅陵·中南门码头'    AND t.name IN ('码头','河街','边地','散文','民国'))
   OR (l.name = '南京·颐和路公馆区'  AND t.name IN ('旧城','老街','民国','小说'))
   OR (l.name = '萧红故居'           AND t.name IN ('旧居','旧城','田园','小说','民国'))
   OR (l.name = '上海·步高里'        AND t.name IN ('弄堂','旧城','小说','当代'))
   OR (l.name = '北京·琉璃厂西街'    AND t.name IN ('老街','旧城','书店','市井','小说','民国'));

-- ---------- 7. 作品体裁字段 ----------
SET @has_genre := (SELECT COUNT(*) FROM information_schema.columns
                   WHERE table_schema = 'scriptwander' AND table_name = 'work' AND column_name = 'genre');
SET @ddl := IF(@has_genre = 0,
  'ALTER TABLE work ADD COLUMN genre VARCHAR(16) NOT NULL DEFAULT ''小说'' COMMENT ''体裁：小说 / 散文 / 诗歌''',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE work SET genre = '小说' WHERE title IN ('边城','从你的全世界路过','呼兰河传','长恨歌','城南旧事');
UPDATE work SET genre = '散文' WHERE title = '湘行散记';

-- ---------- 8. 校验输出 ----------
SELECT category, COUNT(*) AS tags FROM tag GROUP BY category;
SELECT l.name, GROUP_CONCAT(t.name ORDER BY t.id) AS tags
FROM location l LEFT JOIN location_tag lt ON lt.location_id = l.id LEFT JOIN tag t ON t.id = lt.tag_id
GROUP BY l.id, l.name ORDER BY l.id;
SELECT w.id, w.title, w.author, w.genre, w.status, COUNT(lw.location_id) AS locations
FROM work w LEFT JOIN location_work lw ON lw.work_id = w.id
GROUP BY w.id, w.title, w.author, w.genre, w.status ORDER BY w.id;
