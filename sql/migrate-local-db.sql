-- ============================================================
-- 本地库补齐迁移脚本：补缺失的表和列（不影响已有数据）
-- ============================================================
USE stray_animal;

-- 收藏表（缺失）
CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`     BIGINT      NOT NULL COMMENT '用户ID',
  `animal_id`   BIGINT      NOT NULL COMMENT '动物ID',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  UNIQUE INDEX  `uk_user_animal` (`user_id`, `animal_id`),
  INDEX         `idx_animal_id` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- 登录日志表（缺失）
CREATE TABLE IF NOT EXISTS `login_log` (
  `id`            BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`       BIGINT       DEFAULT NULL COMMENT '用户ID（登录失败时可能为空）',
  `username`      VARCHAR(64)  DEFAULT NULL COMMENT '用户名',
  `role`          VARCHAR(32)  DEFAULT NULL COMMENT '角色',
  `login_type`    VARCHAR(16)  NOT NULL DEFAULT '登录' COMMENT '登录类型：登录/登出',
  `ip_address`    VARCHAR(64)  DEFAULT NULL COMMENT 'IP地址',
  `user_agent`    VARCHAR(500) DEFAULT NULL COMMENT '浏览器UA',
  `status`        VARCHAR(16)  NOT NULL DEFAULT '成功' COMMENT '状态：成功/失败',
  `failure_reason` VARCHAR(255) DEFAULT NULL COMMENT '失败原因',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX           `idx_user_id` (`user_id`),
  INDEX           `idx_username` (`username`),
  INDEX           `idx_status` (`status`),
  INDEX           `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志表';

-- 轮播图表（缺失）
CREATE TABLE IF NOT EXISTS `banner` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `title`       VARCHAR(200) NOT NULL COMMENT '轮播图标题',
  `image_url`   VARCHAR(500) NOT NULL COMMENT '图片地址',
  `link_url`    VARCHAR(500) DEFAULT NULL COMMENT '跳转链接',
  `sort_order`  INT          NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
  `status`      VARCHAR(16)  NOT NULL DEFAULT '启用' COMMENT '状态：启用/禁用',
  `position`    VARCHAR(32)  NOT NULL DEFAULT 'home' COMMENT '位置：home(首页)/h5(移动端)',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '描述/备注',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
  INDEX         `idx_status` (`status`),
  INDEX         `idx_position` (`position`),
  INDEX         `idx_sort_order` (`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图表';

-- 系统配置表（缺失）
CREATE TABLE IF NOT EXISTS `system_config` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `config_key`  VARCHAR(100) NOT NULL UNIQUE COMMENT '配置键',
  `config_value` TEXT        DEFAULT NULL COMMENT '配置值（JSON格式）',
  `config_name` VARCHAR(100) NOT NULL COMMENT '配置名称',
  `config_type` VARCHAR(32)  NOT NULL DEFAULT 'text' COMMENT '配置类型：text/textarea/number/boolean/json',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '配置说明',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 消息通知表（缺失）
CREATE TABLE IF NOT EXISTS `message` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`     BIGINT       NOT NULL COMMENT '接收用户ID',
  `title`       VARCHAR(200) NOT NULL COMMENT '消息标题',
  `content`     TEXT         DEFAULT NULL COMMENT '消息内容',
  `type`        VARCHAR(32)  NOT NULL DEFAULT 'system' COMMENT '消息类型：system(系统通知)/adoption(领养通知)/rescue(救助通知)',
  `related_id`  BIGINT       DEFAULT NULL COMMENT '关联业务ID',
  `related_type` VARCHAR(32) DEFAULT NULL COMMENT '关联业务类型',
  `is_read`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否已读：0-未读 1-已读',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
  INDEX         `idx_user_id` (`user_id`),
  INDEX         `idx_is_read` (`is_read`),
  INDEX         `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表';

-- adoption_apply 缺 is_deleted 列
ALTER TABLE `adoption_apply`
  ADD COLUMN `is_deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除';

-- 轮播图种子数据
INSERT INTO `banner` (`title`, `image_url`, `link_url`, `sort_order`, `status`, `position`, `description`) VALUES
('首页轮播1', 'https://images.unsplash.com/photo-1574158622682-e40e69881006?w=1200', '/animals', 1, '启用', 'home', '欢迎来到流浪动物救助领养平台'),
('首页轮播2', 'https://images.unsplash.com/photo-1543852786-1cf6624b9987?w=1200', '/news', 2, '启用', 'home', '救助知识，从我做起'),
('首页轮播3', 'https://images.unsplash.com/photo-1561037404-61cd46aa615b?w=1200', '/rescue/report', 3, '启用', 'home', '发现流浪动物，立即上报');

-- 系统配置种子数据
INSERT INTO `system_config` (`config_key`, `config_value`, `config_name`, `config_type`, `description`) VALUES
('site_name', '流浪动物救助领养平台', '网站名称', 'text', '显示在浏览器标签和页面标题中'),
('site_description', '让每一个生命都能被温柔以待', '网站描述', 'text', '网站的简短描述，用于SEO和首页展示'),
('contact_phone', '400-888-8888', '联系电话', 'text', '平台联系电话，展示在页脚和联系我们页面'),
('contact_email', 'contact@stray-animal.org', '联系邮箱', 'text', '平台联系邮箱'),
('address', '北京市朝阳区', '平台地址', 'text', '平台办公地址'),
('icp', '京ICP备12345678号', 'ICP备案号', 'text', '网站ICP备案信息'),
('adoption_notice', '请如实填写申请信息，工作人员将在3个工作日内完成审核。', '领养须知', 'textarea', '显示在领养申请页面的提示信息'),
('rescue_notice', '请准确填写救助地点和动物情况，我们将尽快安排人员跟进。', '救助须知', 'textarea', '显示在救助上报页面的提示信息'),
('enable_register', 'true', '开放注册', 'boolean', '是否允许新用户注册'),
('default_avatar', '', '默认头像', 'text', '新用户默认头像URL');
