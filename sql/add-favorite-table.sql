-- ============================================================
-- 增量脚本：新增收藏表 favorite（供已初始化的数据库执行）
-- 新部署可忽略本脚本（init.sql 已包含）。重复执行安全（IF NOT EXISTS）。
-- ============================================================
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`     BIGINT      NOT NULL COMMENT '用户ID',
  `animal_id`   BIGINT      NOT NULL COMMENT '动物ID',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  UNIQUE INDEX  `uk_user_animal` (`user_id`, `animal_id`),
  INDEX         `idx_animal_id` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';
