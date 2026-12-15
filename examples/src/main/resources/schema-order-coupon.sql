-- 现代 Java 开发手册（凌霄版）§7.3 订单用券样板数据库表结构 [SQL-01][SQL-02][TXN-04][TXN-05]
CREATE TABLE IF NOT EXISTS t_trade_order (
    id BIGINT NOT NULL COMMENT '订单主键（有符号 bigint 对齐 Java Long）',
    tenant_id BIGINT NOT NULL COMMENT '租户主键',
    buyer_id BIGINT NOT NULL COMMENT '买家主键',
    order_status VARCHAR(32) NOT NULL COMMENT '订单状态（UNPAID / PAID / CLOSED）',
    total_amount DECIMAL(18, 2) NOT NULL COMMENT '订单原始应付总额（元）',
    discount_amount DECIMAL(18, 2) NOT NULL COMMENT '已抵扣优惠金额（元）',
    payable_amount DECIMAL(18, 2) NOT NULL COMMENT '用券后实付净额（元）',
    coupon_template_id BIGINT NULL COMMENT '已绑定券模板主键（未用券为 NULL）',
    version BIGINT NOT NULL COMMENT '乐观锁版本号',
    delete_token BIGINT NOT NULL DEFAULT 0 COMMENT '软删除令牌（0 未删除，软删写 id）',
    gmt_create DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    gmt_modified DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最后修改时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易订单主表';

CREATE TABLE IF NOT EXISTS t_user_coupon (
    id BIGINT NOT NULL COMMENT '用户优惠券实例主键',
    tenant_id BIGINT NOT NULL COMMENT '租户主键',
    buyer_id BIGINT NOT NULL COMMENT '领券买家主键',
    coupon_code VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '优惠券唯一券码',
    template_id BIGINT NOT NULL COMMENT '券模板主键',
    discount_amount DECIMAL(18, 2) NOT NULL COMMENT '固定立减面额（元）',
    coupon_status VARCHAR(32) NOT NULL COMMENT '券状态（UNUSED / USED）',
    order_id BIGINT NULL COMMENT '核销绑定的订单主键',
    valid_until DATETIME(3) NOT NULL COMMENT '核销截止时间（到达即失效）',
    version BIGINT NOT NULL COMMENT '乐观锁版本号',
    delete_token BIGINT NOT NULL DEFAULT 0 COMMENT '软删除令牌（0 未删除，软删写 id）',
    gmt_create DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    gmt_modified DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_coupon_code (tenant_id, coupon_code, delete_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='买家领用优惠券表';

CREATE TABLE IF NOT EXISTS t_idempotency_record (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '幂等记录自增主键',
    tenant_id BIGINT NOT NULL COMMENT '租户主键',
    buyer_id BIGINT NOT NULL COMMENT '认证操作买家主键',
    biz_op VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '业务操作编码',
    idempotency_key VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '客户端请求幂等键',
    order_id BIGINT NOT NULL COMMENT '绑定订单主键（防同键异参篡改）',
    coupon_code VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '绑定优惠券码（防同键异参篡改）',
    record_status VARCHAR(32) NOT NULL COMMENT '幂等槽状态（PROCESSING / COMPLETED）',
    outcome_type VARCHAR(32) NULL COMMENT '裁决结果分类（APPLIED / REJECTED）',
    discount_amount DECIMAL(18, 2) NULL COMMENT '成功核销时的立减金额快照',
    payable_amount DECIMAL(18, 2) NULL COMMENT '成功核销时的实付净额快照',
    error_code VARCHAR(16) NULL COMMENT '业务拒绝时的 5 位错误码',
    gmt_create DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    gmt_modified DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_idem_scope_key (tenant_id, buyer_id, biz_op, idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='写操作持久化幂等回执表';
