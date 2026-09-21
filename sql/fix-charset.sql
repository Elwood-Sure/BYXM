-- ============================================================
-- 中文乱码（mojibake）修复脚本
-- 问题：init.sql/seed.sql 经 docker-entrypoint 导入时缺少 SET NAMES utf8mb4，
--       中文字节被按 latin1(CP1252) 双重编码入库（列如 title='é¢†...'）。
-- 影响：中文 WHERE 条件（status/species/发布）无法匹配 → 列表筛选失效、资讯为0。
-- 已在上游修复：init.sql / seed.sql 已加 SET NAMES utf8mb4（下次重建卷自动正确）。
-- 本脚本用于修复【现有库】中已写入的乱码数据，幂等可重复执行。
-- 执行方式（docker）：
--   docker compose exec -T mysql mysql --default-character-set=utf8mb4 -uroot -p<DB_PASSWORD> stray_animal < fix-charset.sql
-- ============================================================

SET NAMES utf8mb4;

-- 1. 备份（可回滚）
CREATE TABLE IF NOT EXISTS news_bak AS SELECT * FROM news;
CREATE TABLE IF NOT EXISTS animal_bak AS SELECT * FROM animal;

-- 2. 还原公式：CONVERT(CAST(CONVERT(col USING latin1) AS BINARY) USING utf8mb4)
--    原理：乱码文本按 latin1 逐码点映射回 cp1252 单字节 → 得到原始 UTF-8 字节流 → 按 utf8mb4 解码。
UPDATE news SET
  title   = CONVERT(CAST(CONVERT(title   USING latin1) AS BINARY) USING utf8mb4),
  summary = CONVERT(CAST(CONVERT(summary USING latin1) AS BINARY) USING utf8mb4),
  content = CONVERT(CAST(CONVERT(content USING latin1) AS BINARY) USING utf8mb4),
  author  = CONVERT(CAST(CONVERT(author  USING latin1) AS BINARY) USING utf8mb4);

UPDATE animal SET
  name              = CONVERT(CAST(CONVERT(name              USING latin1) AS BINARY) USING utf8mb4),
  species           = CONVERT(CAST(CONVERT(species           USING latin1) AS BINARY) USING utf8mb4),
  breed             = CONVERT(CAST(CONVERT(breed             USING latin1) AS BINARY) USING utf8mb4),
  age               = CONVERT(CAST(CONVERT(age               USING latin1) AS BINARY) USING utf8mb4),
  gender            = CONVERT(CAST(CONVERT(gender            USING latin1) AS BINARY) USING utf8mb4),
  size              = CONVERT(CAST(CONVERT(size              USING latin1) AS BINARY) USING utf8mb4),
  health_status     = CONVERT(CAST(CONVERT(health_status     USING latin1) AS BINARY) USING utf8mb4),
  vaccinated        = CONVERT(CAST(CONVERT(vaccinated        USING latin1) AS BINARY) USING utf8mb4),
  sterilized        = CONVERT(CAST(CONVERT(sterilized        USING latin1) AS BINARY) USING utf8mb4),
  description       = CONVERT(CAST(CONVERT(description       USING latin1) AS BINARY) USING utf8mb4),
  status            = CONVERT(CAST(CONVERT(status            USING latin1) AS BINARY) USING utf8mb4),
  shelter_location  = CONVERT(CAST(CONVERT(shelter_location  USING latin1) AS BINARY) USING utf8mb4);

-- 3. 验证（HEX 应还原为规范 UTF-8：「领」=E9A286，「待领养」=E5BE85E9A286E585BB）
SELECT CONCAT('news:  ', HEX(title)) FROM news ORDER BY id LIMIT 1;
SELECT CONCAT('animal:', HEX(status), ' / ', HEX(name)) FROM animal ORDER BY id LIMIT 1;