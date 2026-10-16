-- 手机号唯一索引（先清理历史重复数据再执行）
-- 保留每个 phone 最小 id，其余手机号改为 dup_ 前缀避免冲突
UPDATE user u
JOIN (
  SELECT phone, MIN(id) AS keep_id
  FROM user
  WHERE phone IS NOT NULL AND phone <> ''
  GROUP BY phone
  HAVING COUNT(*) > 1
) d ON u.phone = d.phone AND u.id <> d.keep_id
SET u.phone = CONCAT('dup_', u.id);

ALTER TABLE user ADD UNIQUE KEY uk_user_phone (phone);
