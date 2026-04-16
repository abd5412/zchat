-- 用户令牌表 (Bearer Token 管理，用于多设备登录冲突检测)
CREATE TABLE IF NOT EXISTS im_user_token (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(255) NOT NULL UNIQUE,
    device_name VARCHAR(100) NOT NULL DEFAULT '',
    ip_address VARCHAR(50) NOT NULL DEFAULT '',
    user_agent VARCHAR(500) NOT NULL DEFAULT '',
    expires_at TIMESTAMPTZ NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_token_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_user_token_user ON im_user_token(user_id);
CREATE INDEX IF NOT EXISTS idx_user_token_token ON im_user_token(token);
CREATE INDEX IF NOT EXISTS idx_user_token_expires_at ON im_user_token(expires_at);
CREATE INDEX IF NOT EXISTS idx_user_token_is_active ON im_user_token(is_active);

COMMENT ON TABLE im_user_token IS '用户令牌表 - 管理 Bearer Token 和多设备冲突';
COMMENT ON COLUMN im_user_token.user_id IS '用户ID';
COMMENT ON COLUMN im_user_token.token IS 'Bearer Token';
COMMENT ON COLUMN im_user_token.device_name IS '设备名称';
COMMENT ON COLUMN im_user_token.ip_address IS 'IP地址';
COMMENT ON COLUMN im_user_token.user_agent IS 'User Agent';
COMMENT ON COLUMN im_user_token.expires_at IS '过期时间';
COMMENT ON COLUMN im_user_token.is_active IS '是否有效';
COMMENT ON COLUMN im_user_token.created_at IS '创建时间';
COMMENT ON COLUMN im_user_token.updated_at IS '更新时间';
