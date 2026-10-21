-- ============================================================
-- 流浪动物救助领养平台 - 数据库初始化脚本
-- MySQL 8.0, InnoDB 引擎
-- ============================================================

-- 关键：声明客户端连接字符集为 utf8mb4。
-- docker-entrypoint 导入脚本时默认按 latin1 解析，中文字节会被双重编码成乱码（mojibake），
-- 导致中文无法被 WHERE 条件匹配、列表筛选失效。必须加此行。
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS stray_animal
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE stray_animal;

-- ============================================================
-- 用户表
-- ============================================================
CREATE TABLE IF NOT EXISTS `user` (
  `id`            BIGINT AUTO_INCREMENT PRIMARY KEY,
  `username`      VARCHAR(50)   NOT NULL COMMENT '用户名,唯一',
  `password`      VARCHAR(255)  NOT NULL COMMENT 'BCrypt加密密码',
  `phone`         VARCHAR(20)   DEFAULT NULL COMMENT '手机号',
  `email`         VARCHAR(100)  DEFAULT NULL COMMENT '邮箱',
  `avatar_url`    VARCHAR(500)  DEFAULT NULL COMMENT '头像URL',
  `role`          VARCHAR(20)   NOT NULL DEFAULT 'USER' COMMENT '角色:USER/ADMIN/SUPER_ADMIN',
  `status`        VARCHAR(10)   NOT NULL DEFAULT '正常' COMMENT '状态:正常/禁用',
  `last_login_time` DATETIME    DEFAULT NULL COMMENT '最后登录时间',
  `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`    TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除:0=正常,1=已删除',
  UNIQUE INDEX `uk_username` (`username`),
  INDEX           `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ============================================================
-- 动物信息表
-- ============================================================
CREATE TABLE IF NOT EXISTS `animal` (
  `id`              BIGINT AUTO_INCREMENT PRIMARY KEY,
  `name`            VARCHAR(50)   NOT NULL COMMENT '动物名称',
  `species`         VARCHAR(10)   NOT NULL COMMENT '物种:猫/狗/其他',
  `breed`           VARCHAR(50)   DEFAULT NULL COMMENT '品种',
  `age`             VARCHAR(20)   DEFAULT NULL COMMENT '年龄描述',
  `gender`          VARCHAR(10)   DEFAULT NULL COMMENT '性别:公/母/未知',
  `size`            VARCHAR(10)   DEFAULT NULL COMMENT '体型:小型/中型/大型',
  `health_status`   VARCHAR(200)  DEFAULT NULL COMMENT '健康状况描述',
  `vaccinated`      VARCHAR(5)    DEFAULT '否' COMMENT '是否接种疫苗:是/否',
  `sterilized`      VARCHAR(5)    DEFAULT '否' COMMENT '是否绝育:是/否',
  `description`     TEXT          DEFAULT NULL COMMENT '描述信息',
  `image_urls`      TEXT          DEFAULT NULL COMMENT '图片URL,逗号分隔',
  `status`          VARCHAR(10)   NOT NULL DEFAULT '待领养' COMMENT '状态:待领养/已领养',
  `shelter_location` VARCHAR(200) DEFAULT NULL COMMENT '救助站位置',
  `lng`             DECIMAL(10,6) DEFAULT NULL COMMENT '救助站经度',
  `lat`             DECIMAL(10,6) DEFAULT NULL COMMENT '救助站纬度',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX             `idx_status` (`status`),
  INDEX             `idx_species` (`species`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动物信息表';

-- ============================================================
-- 领养申请表
-- ============================================================
CREATE TABLE IF NOT EXISTS `adoption_apply` (
  `id`              BIGINT AUTO_INCREMENT PRIMARY KEY,
  `animal_id`       BIGINT        NOT NULL COMMENT '动物ID',
  `user_id`         BIGINT        NOT NULL COMMENT '申请人ID',
  `applicant_name`  VARCHAR(50)   NOT NULL COMMENT '申请人姓名',
  `phone`           VARCHAR(20)   NOT NULL COMMENT '联系电话',
  `email`           VARCHAR(100)  DEFAULT NULL COMMENT '邮箱',
  `address`         VARCHAR(200)  DEFAULT NULL COMMENT '地址',
  `housing_type`    VARCHAR(20)   DEFAULT NULL COMMENT '住房类型:自有/租赁/宿舍',
  `has_experience`  VARCHAR(5)    DEFAULT '否' COMMENT '是否有养宠经验:是/否',
  `reason`          TEXT          NOT NULL COMMENT '领养理由',
  `status`          VARCHAR(20)   NOT NULL DEFAULT '待审核' COMMENT '状态:待审核/审核通过/已拒绝/已签署协议',
  `review_comment`  TEXT          DEFAULT NULL COMMENT '审核意见',
  `reviewer_id`     BIGINT        DEFAULT NULL COMMENT '审核人ID',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `review_time`     DATETIME      DEFAULT NULL COMMENT '审核时间',
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
  INDEX             `idx_animal_id` (`animal_id`),
  INDEX             `idx_user_id`   (`user_id`),
  INDEX             `idx_status`    (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领养申请表';

-- ============================================================
-- 救助上报表
-- ============================================================
CREATE TABLE IF NOT EXISTS `rescue_report` (
  `id`              BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`         BIGINT        NOT NULL COMMENT '上报人ID',
  `location`        VARCHAR(200)  NOT NULL COMMENT '位置描述',
  `lng`             DECIMAL(10,6) DEFAULT NULL COMMENT '救助点经度',
  `lat`             DECIMAL(10,6) DEFAULT NULL COMMENT '救助点纬度',
  `description`     TEXT          NOT NULL COMMENT '情况描述',
  `images`          TEXT          DEFAULT NULL COMMENT '图片URL,逗号分隔',
  `animal_count`    INT           DEFAULT 1 COMMENT '动物数量',
  `status`          VARCHAR(20)   NOT NULL DEFAULT '待处理' COMMENT '状态:待处理/处理中/已救助/已结案/无法处理',
  `handler_id`      BIGINT        DEFAULT NULL COMMENT '处理人ID',
  `follow_notes`    TEXT          DEFAULT NULL COMMENT '处理跟进记录',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上报时间',
  `resolve_time`    DATETIME      DEFAULT NULL COMMENT '解决时间',
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX             `idx_user_id` (`user_id`),
  INDEX             `idx_status`  (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='救助上报表';

-- ============================================================
-- 操作日志表
-- ============================================================
CREATE TABLE IF NOT EXISTS `log` (
  `id`              BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`         BIGINT        DEFAULT NULL COMMENT '操作人ID',
  `username`        VARCHAR(50)   DEFAULT NULL COMMENT '操作人用户名',
  `action`          VARCHAR(50)   NOT NULL COMMENT '操作类型:审核领养/删除动物/禁启用用户/处理救助/发布资讯',
  `target_type`     VARCHAR(50)   DEFAULT NULL COMMENT '目标类型',
  `target_id`       BIGINT        DEFAULT NULL COMMENT '目标ID',
  `detail`          TEXT          DEFAULT NULL COMMENT '操作详情',
  `ip_address`      VARCHAR(50)   DEFAULT NULL COMMENT '操作IP',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  INDEX             `idx_user_id` (`user_id`),
  INDEX             `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ============================================================
-- 资讯表
-- ============================================================
CREATE TABLE IF NOT EXISTS `news` (
  `id`              BIGINT AUTO_INCREMENT PRIMARY KEY,
  `title`           VARCHAR(100)  NOT NULL COMMENT '资讯标题',
  `cover_url`       VARCHAR(500)  DEFAULT NULL COMMENT '封面图片URL',
  `summary`         VARCHAR(255)  DEFAULT NULL COMMENT '摘要',
  `content`         TEXT          NOT NULL COMMENT '正文内容',
  `author`          VARCHAR(50)   DEFAULT NULL COMMENT '作者',
  `status`          VARCHAR(10)   NOT NULL DEFAULT '发布' COMMENT '状态:发布/下架',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX             `idx_status`  (`status`),
  INDEX             `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资讯表';

-- ============================================================
-- 收藏表
-- ============================================================
CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id`     BIGINT      NOT NULL COMMENT '用户ID',
  `animal_id`   BIGINT      NOT NULL COMMENT '动物ID',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  UNIQUE INDEX  `uk_user_animal` (`user_id`, `animal_id`),
  INDEX         `idx_animal_id` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- ============================================================
-- 登录日志表
-- ============================================================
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

-- ============================================================
-- 轮播图表
-- ============================================================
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
  `is_deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
  INDEX         `idx_status` (`status`),
  INDEX         `idx_position` (`position`),
  INDEX         `idx_sort_order` (`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图表';

-- ============================================================
-- 系统配置表
-- ============================================================
CREATE TABLE IF NOT EXISTS `system_config` (
  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
  `config_key`  VARCHAR(100) NOT NULL UNIQUE COMMENT '配置键',
  `config_value` TEXT        DEFAULT NULL COMMENT '配置值（JSON格式）',
  `config_name` VARCHAR(100) NOT NULL COMMENT '配置名称',
  `config_type` VARCHAR(32)  NOT NULL DEFAULT 'text' COMMENT '配置类型：text/textarea/number/boolean/json',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '配置说明',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- ============================================================
-- 消息通知表
-- ============================================================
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
  `is_deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
  INDEX         `idx_user_id` (`user_id`),
  INDEX         `idx_is_read` (`is_read`),
  INDEX         `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表';

-- ============================================================
-- 初始数据
-- ============================================================

-- ============================================================
-- 初始账号（本地开发 / Docker 演示环境一致）
-- ------------------------------------------------------------
-- admin/admin123（SUPER_ADMIN）、testuser/test123（USER）
-- 密文取自开发库真实 BCrypt 哈希，保证本地开发与 Docker 部署登录凭据一致。
-- seed.sql 的示例数据依赖 user 表 id：admin=1、testuser=2，两账号缺一不可。
-- 【公网部署必读】上线前务必改用强密码并删除 testuser：
--   UPDATE `user` SET `password` = '<强密码的 BCrypt 密文>' WHERE `username` = 'admin';
INSERT INTO `user` (`username`, `password`, `phone`, `role`, `status`) VALUES
('admin', '$2a$10$APzFgTjmnOd3LHyDae8Aquh9kHLdz9Eg1in61eQovg0C/37lIj.1u', '13800000000', 'SUPER_ADMIN', '正常'),
('testuser', '$2a$10$dLClUZAf4IzQsPUQ6K8Iue7OBJQu0PLNb/XVVMVFGF0R5tVCBxC8a', '13900000000', 'USER', '正常');

-- 示例资讯数据
INSERT INTO `news` (`title`, `cover_url`, `summary`, `content`, `author`, `status`) VALUES
('领养须知与流程指南', NULL, '如何顺利通过领养审核？完整流程说明。', '领养一只流浪动物是一生的承诺。\n\n第一步：浏览动物列表，找到与您有缘的毛孩子。\n第二步：在线提交领养申请，如实填写家庭情况与养宠经验。\n第三步：工作人员将在3个工作日内完成审核，必要时进行家访。\n第四步：审核通过后签署领养协议，办理交接手续。\n\n请确保您有稳定的居住环境、充足的时间与经济能力，并对动物的一生负责。', '平台运营组', '发布'),
('流浪动物救助指南', NULL, '发现流浪动物后应该怎么做？救助步骤参考。', '如果您在路上发现需要帮助的流浪动物：\n\n1. 保持安全距离，观察动物状态，避免被咬伤抓伤。\n2. 记录位置与动物特征，拍照留存。\n3. 通过本平台「救助上报」功能提交信息，工作人员会尽快跟进。\n4. 若动物受伤严重，请优先联系就近宠物医院或当地动物保护组织。\n\n每一次转发与上报，都是生命的希望。', '平台运营组', '发布');

-- 默认轮播图
INSERT INTO `banner` (`title`, `image_url`, `link_url`, `sort_order`, `status`, `position`, `description`) VALUES
('首页轮播1', 'https://images.unsplash.com/photo-1574158622682-e40e69881006?w=1200', '/animals', 1, '启用', 'home', '欢迎来到流浪动物救助领养平台'),
('首页轮播2', 'https://images.unsplash.com/photo-1543852786-1cf6624b9987?w=1200', '/news', 2, '启用', 'home', '救助知识，从我做起'),
('首页轮播3', 'https://images.unsplash.com/photo-1561037404-61cd46aa615b?w=1200', '/rescue/report', 3, '启用', 'home', '发现流浪动物，立即上报');

-- 系统默认配置
INSERT INTO `system_config` (`config_key`, `config_value`, `config_name`, `config_type`, `description`) VALUES
('site_name', '流浪动物救助领养平台', '网站名称', 'text', '显示在浏览器标签和页面标题中'),
('site_description', '让每一个生命都能被温柔以待', '网站描述', 'text', '网站的简短描述，用于SEO和首页展示'),
('contact_phone', '400-888-8888', '联系电话', 'text', '平台联系电话，展示在页脚和联系我们页面'),
('contact_email', 'contact@stray-animal.org', '联系邮箱', 'text', '平台联系邮箱'),
('address', '西南财经大学天府学院绵阳校区', '平台地址', 'text', '平台办公地址'),
('icp', '京ICP备12345678号', 'ICP备案号', 'text', '网站ICP备案信息'),
('adoption_notice', '请如实填写申请信息，工作人员将在3个工作日内完成审核。', '领养须知', 'textarea', '显示在领养申请页面的提示信息'),
('rescue_notice', '请准确填写救助地点和动物情况，我们将尽快安排人员跟进。', '救助须知', 'textarea', '显示在救助上报页面的提示信息'),
('enable_register', 'true', '开放注册', 'boolean', '是否允许新用户注册'),
('default_avatar', '', '默认头像', 'text', '新用户默认头像URL');
