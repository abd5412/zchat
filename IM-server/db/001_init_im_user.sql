CREATE TABLE IF NOT EXISTS im_user (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    display_name VARCHAR(60) NOT NULL DEFAULT '',
    phone VARCHAR(20) NOT NULL DEFAULT '',
    avatar_url VARCHAR(255) NOT NULL DEFAULT '',
    status SMALLINT NOT NULL DEFAULT 1,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_im_user_status ON im_user(status);
CREATE INDEX IF NOT EXISTS idx_im_user_created_at ON im_user(created_at);

COMMENT ON TABLE im_user IS '人员信息表';
COMMENT ON COLUMN im_user.id IS '主键ID';
COMMENT ON COLUMN im_user.email IS '邮箱(登录账号)';
COMMENT ON COLUMN im_user.password_hash IS '密码哈希(SHA-256)';
COMMENT ON COLUMN im_user.display_name IS '显示名称';
COMMENT ON COLUMN im_user.phone IS '手机号';
COMMENT ON COLUMN im_user.avatar_url IS '头像URL';
COMMENT ON COLUMN im_user.status IS '状态:1启用 0禁用';
COMMENT ON COLUMN im_user.last_login_at IS '最近登录时间';
COMMENT ON COLUMN im_user.created_at IS '创建时间';
COMMENT ON COLUMN im_user.updated_at IS '更新时间';
