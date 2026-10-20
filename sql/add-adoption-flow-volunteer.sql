-- 领养全流程 + 健康/紧急 + 志愿者
ALTER TABLE adoption_apply
  ADD COLUMN income VARCHAR(50) NULL COMMENT '收入区间',
  ADD COLUMN visit_status VARCHAR(20) NULL COMMENT '家访状态',
  ADD COLUMN visit_time DATETIME NULL COMMENT '家访时间',
  ADD COLUMN visit_note VARCHAR(500) NULL COMMENT '家访备注',
  ADD COLUMN agreement_signed TINYINT NOT NULL DEFAULT 0 COMMENT '用户已签协议 0/1',
  ADD COLUMN sign_time DATETIME NULL COMMENT '签约时间',
  ADD COLUMN pick_time DATETIME NULL COMMENT '接宠时间',
  ADD COLUMN follow_up_note VARCHAR(500) NULL COMMENT '回访说明',
  ADD COLUMN follow_up_images VARCHAR(1000) NULL COMMENT '回访照片',
  ADD COLUMN follow_up_time DATETIME NULL COMMENT '回访时间';

ALTER TABLE animal
  ADD COLUMN deworming VARCHAR(50) NULL COMMENT '驱虫情况',
  ADD COLUMN treatment_record VARCHAR(500) NULL COMMENT '治疗记录',
  ADD COLUMN rescue_story VARCHAR(500) NULL COMMENT '救助故事',
  ADD COLUMN urgency VARCHAR(20) NULL COMMENT '紧急程度: 普通/紧急/特急';

ALTER TABLE rescue_report
  ADD COLUMN urgency VARCHAR(20) NULL COMMENT '紧急程度',
  ADD COLUMN rescue_type VARCHAR(20) NULL COMMENT '受伤/走失/遗弃/其他';

CREATE TABLE IF NOT EXISTS volunteer_apply (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(50) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  email VARCHAR(100) NULL,
  type VARCHAR(50) NOT NULL COMMENT '服务类型: 遛狗/送养/拍照/其他',
  available_time VARCHAR(100) NULL,
  message VARCHAR(500) NULL,
  status VARCHAR(20) NOT NULL DEFAULT '待审核',
  review_comment VARCHAR(255) NULL,
  reviewer_id BIGINT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  review_time DATETIME NULL,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted TINYINT DEFAULT 0
);
