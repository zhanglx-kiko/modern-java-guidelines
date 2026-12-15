-- 仅供旧版 §7.3 样板表升级。先按 README 核对列定义、历史回执与调用方，停写并备份。
-- MySQL DDL 隐式提交。部分成功时保持停写，核对列与索引后补齐未完成的语句。
ALTER TABLE t_user_coupon
    MODIFY COLUMN coupon_code VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '优惠券唯一券码';

ALTER TABLE t_idempotency_record
    MODIFY COLUMN biz_op VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '业务操作编码',
    MODIFY COLUMN idempotency_key VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '客户端请求幂等键',
    MODIFY COLUMN coupon_code VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '绑定优惠券码（防同键异参篡改）';
