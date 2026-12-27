INSERT INTO tag (tenant_id, code, enabled, created_at)
VALUES (?, ?, ?, CURRENT_TIMESTAMP(3))
ON DUPLICATE KEY UPDATE enabled = VALUES(enabled);
