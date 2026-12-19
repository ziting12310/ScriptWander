-- =============================================================
-- ScriptWander · 标签维度细化（主题 / 体裁补充）
-- 执行顺序：在 12_bulk_catalog.sql 之后执行
-- 内容：
--   1) theme 补 3 条：乡土 / 人文 / 都市（科幻留空，待有对应作品再挂）
--   2) genre 补 1 条：随笔；并把 3 部随笔性作品的体裁由「散文」改为「随笔」
--   3) 按既有主题派生：田园 → 乡土、旧居/书店 → 人文、市井/夜游 → 都市
-- 全部幂等，可重复执行。
-- =============================================================
USE scriptwander;
SET NAMES utf8mb4;

INSERT INTO tag (name, category) VALUES
('乡土', 'theme'),
('人文', 'theme'),
('都市', 'theme'),
('科幻', 'theme'),
('随笔', 'genre')
ON DUPLICATE KEY UPDATE category = VALUES(category);

-- 随笔作品：体裁调整（散文 → 随笔），并同步其点位上的体裁标签
UPDATE work SET genre = '随笔'
WHERE title IN ('扬州的夏日', '云南看云', '浮生六记');

CREATE TEMPORARY TABLE essay_loc (loc VARCHAR(64) NOT NULL PRIMARY KEY) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;
INSERT INTO essay_loc (loc) VALUES
('瘦西湖'), ('东关街'), ('沧浪亭'), ('翠湖'), ('西南联大旧址');

DELETE lt FROM location_tag lt
JOIN location l ON l.id = lt.location_id
JOIN tag t ON t.id = lt.tag_id
WHERE t.name = '散文'
  AND l.name IN (SELECT loc FROM essay_loc);

INSERT IGNORE INTO location_tag (location_id, tag_id)
SELECT l.id, t.id FROM essay_loc e JOIN location l ON l.name = e.loc JOIN tag t ON t.name = '随笔';

-- 主题派生：田园 → 乡土
INSERT IGNORE INTO location_tag (location_id, tag_id)
SELECT DISTINCT lt.location_id, nt.id
FROM location_tag lt
JOIN tag ot ON ot.id = lt.tag_id AND ot.name = '田园'
JOIN tag nt ON nt.name = '乡土';

-- 主题派生：旧居 / 书店 → 人文
INSERT IGNORE INTO location_tag (location_id, tag_id)
SELECT DISTINCT lt.location_id, nt.id
FROM location_tag lt
JOIN tag ot ON ot.id = lt.tag_id AND ot.name IN ('旧居', '书店')
JOIN tag nt ON nt.name = '人文';

-- 主题派生：市井 / 夜游 → 都市
INSERT IGNORE INTO location_tag (location_id, tag_id)
SELECT DISTINCT lt.location_id, nt.id
FROM location_tag lt
JOIN tag ot ON ot.id = lt.tag_id AND ot.name IN ('市井', '夜游')
JOIN tag nt ON nt.name = '都市';

DROP TEMPORARY TABLE essay_loc;

-- 校验：各维度标签及其点位数
SELECT t.category, t.name, COUNT(lt.location_id) AS points
FROM tag t LEFT JOIN location_tag lt ON lt.tag_id = t.id
GROUP BY t.id, t.category, t.name
ORDER BY FIELD(t.category, 'theme', 'genre', 'scene', 'dynasty'), points DESC;
