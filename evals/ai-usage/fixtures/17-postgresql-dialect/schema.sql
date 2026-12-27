CREATE TABLE tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    enabled TINYINT NOT NULL,
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_tag (tenant_id, code)
) DEFAULT CHARSET=utf8mb4;
