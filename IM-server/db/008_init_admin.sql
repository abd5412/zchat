-- 后台管理员表
CREATE TABLE IF NOT EXISTS im_admin (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    role SMALLINT NOT NULL DEFAULT 1, -- 1:管理员 2:超级管理员
    status SMALLINT NOT NULL DEFAULT 1, -- 1:启用 0:禁用
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_im_admin_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_im_admin_status ON im_admin(status);
CREATE INDEX IF NOT EXISTS idx_im_admin_role ON im_admin(role);

COMMENT ON TABLE im_admin IS '后台管理员表';
COMMENT ON COLUMN im_admin.user_id IS '关联 im_user.id';
COMMENT ON COLUMN im_admin.role IS '管理员角色:1管理员 2超级管理员';
COMMENT ON COLUMN im_admin.status IS '状态:1启用 0禁用';
COMMENT ON COLUMN im_admin.last_login_at IS '后台最近登录时间';

-- 可选: 初始化一个超级管理员（请把 user_id 替换成实际用户ID后再执行）
-- INSERT INTO im_admin(user_id, role, status) VALUES (1, 2, 1)
-- ON CONFLICT (user_id) DO UPDATE SET role = EXCLUDED.role, status = EXCLUDED.status, updated_at = CURRENT_TIMESTAMP;
