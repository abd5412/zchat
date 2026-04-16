-- 验证码表
CREATE TABLE IF NOT EXISTS im_verification_code (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(120) NOT NULL,
    code VARCHAR(6) NOT NULL,
    type VARCHAR(50) NOT NULL DEFAULT 'forgot_password', -- 验证码类型: forgot_password, email_verification 等
    is_used BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_verification_code_email UNIQUE (email, type, is_used)
);

CREATE INDEX IF NOT EXISTS idx_verification_code_email ON im_verification_code(email);
CREATE INDEX IF NOT EXISTS idx_verification_code_type ON im_verification_code(type);
CREATE INDEX IF NOT EXISTS idx_verification_code_expires_at ON im_verification_code(expires_at);

COMMENT ON TABLE im_verification_code IS '验证码表';
COMMENT ON COLUMN im_verification_code.email IS '邮箱';
COMMENT ON COLUMN im_verification_code.code IS '验证码(6位数字)';
COMMENT ON COLUMN im_verification_code.type IS '验证码类型';
COMMENT ON COLUMN im_verification_code.is_used IS '是否已使用';
COMMENT ON COLUMN im_verification_code.expires_at IS '过期时间';
COMMENT ON COLUMN im_verification_code.created_at IS '创建时间';
