-- ============================================================
-- 高德地图功能 - 坐标字段迁移脚本
-- 为 animal、rescue_report 表新增经纬度字段
-- 执行方式: Get-Content -Raw sql/add-map-fields.sql | mysql -uroot -p stray_animal
-- ============================================================
SET NAMES utf8mb4;

-- 动物表：救助站坐标
ALTER TABLE `animal`
  ADD COLUMN `lng` DECIMAL(10,6) DEFAULT NULL COMMENT '救助站经度' AFTER `shelter_location`,
  ADD COLUMN `lat` DECIMAL(10,6) DEFAULT NULL COMMENT '救助站纬度' AFTER `lng`;

-- 救助上报表：救助点坐标
ALTER TABLE `rescue_report`
  ADD COLUMN `lng` DECIMAL(10,6) DEFAULT NULL COMMENT '救助点经度' AFTER `location`,
  ADD COLUMN `lat` DECIMAL(10,6) DEFAULT NULL COMMENT '救助点纬度' AFTER `lng`;
