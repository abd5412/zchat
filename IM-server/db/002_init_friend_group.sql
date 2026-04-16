-- 好友申请表
CREATE TABLE IF NOT EXISTS im_friend_request (
    id BIGSERIAL PRIMARY KEY,
    from_user_id BIGINT NOT NULL,
    to_user_id BIGINT NOT NULL,
    message VARCHAR(200) NOT NULL DEFAULT '',
    status SMALLINT NOT NULL DEFAULT 0, -- 0:待处理 1:已同意 2:已拒绝
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_friend_request_from_user FOREIGN KEY (from_user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_friend_request_to_user FOREIGN KEY (to_user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_friend_request UNIQUE (from_user_id, to_user_id)
);

CREATE INDEX IF NOT EXISTS idx_friend_request_from_user ON im_friend_request(from_user_id);
CREATE INDEX IF NOT EXISTS idx_friend_request_to_user ON im_friend_request(to_user_id);
CREATE INDEX IF NOT EXISTS idx_friend_request_status ON im_friend_request(status);

COMMENT ON TABLE im_friend_request IS '好友申请表';
COMMENT ON COLUMN im_friend_request.from_user_id IS '申请人ID';
COMMENT ON COLUMN im_friend_request.to_user_id IS '被申请人ID';
COMMENT ON COLUMN im_friend_request.message IS '申请消息';
COMMENT ON COLUMN im_friend_request.status IS '状态:0待处理 1已同意 2已拒绝';

-- 好友关系表
CREATE TABLE IF NOT EXISTS im_friend (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    friend_id BIGINT NOT NULL,
    remark VARCHAR(60) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_friend_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_friend_friend FOREIGN KEY (friend_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_friend UNIQUE (user_id, friend_id)
);

CREATE INDEX IF NOT EXISTS idx_friend_user_id ON im_friend(user_id);
CREATE INDEX IF NOT EXISTS idx_friend_friend_id ON im_friend(friend_id);

COMMENT ON TABLE im_friend IS '好友关系表';
COMMENT ON COLUMN im_friend.user_id IS '用户ID';
COMMENT ON COLUMN im_friend.friend_id IS '好友ID';
COMMENT ON COLUMN im_friend.remark IS '备注名';

-- 群组表
CREATE TABLE IF NOT EXISTS im_group (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(255) NOT NULL DEFAULT '',
    description VARCHAR(500) NOT NULL DEFAULT '',
    owner_id BIGINT NOT NULL,
    max_members INT NOT NULL DEFAULT 500,
    status SMALLINT NOT NULL DEFAULT 1, -- 0:禁用 1:正常
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_group_owner FOREIGN KEY (owner_id) REFERENCES im_user(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_group_owner ON im_group(owner_id);
CREATE INDEX IF NOT EXISTS idx_group_status ON im_group(status);

COMMENT ON TABLE im_group IS '群组表';
COMMENT ON COLUMN im_group.name IS '群组名称';
COMMENT ON COLUMN im_group.avatar_url IS '群组头像';
COMMENT ON COLUMN im_group.description IS '群组描述';
COMMENT ON COLUMN im_group.owner_id IS '群主ID';
COMMENT ON COLUMN im_group.max_members IS '最大成员数';
COMMENT ON COLUMN im_group.status IS '状态:0禁用 1正常';

-- 群成员表
CREATE TABLE IF NOT EXISTS im_group_member (
    id BIGSERIAL PRIMARY KEY,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role SMALLINT NOT NULL DEFAULT 0, -- 0:成员 1:管理员 2:群主
    group_nickname VARCHAR(60) NOT NULL DEFAULT '',
    join_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_group_member_group FOREIGN KEY (group_id) REFERENCES im_group(id) ON DELETE CASCADE,
    CONSTRAINT fk_group_member_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_group_member UNIQUE (group_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_group_member_group ON im_group_member(group_id);
CREATE INDEX IF NOT EXISTS idx_group_member_user ON im_group_member(user_id);
CREATE INDEX IF NOT EXISTS idx_group_member_role ON im_group_member(role);

COMMENT ON TABLE im_group_member IS '群成员表';
COMMENT ON COLUMN im_group_member.group_id IS '群组ID';
COMMENT ON COLUMN im_group_member.user_id IS '用户ID';
COMMENT ON COLUMN im_group_member.role IS '角色:0成员 1管理员 2群主';
COMMENT ON COLUMN im_group_member.group_nickname IS '群内昵称';
COMMENT ON COLUMN im_group_member.join_time IS '入群时间';

-- 群申请表
CREATE TABLE IF NOT EXISTS im_group_request (
    id BIGSERIAL PRIMARY KEY,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    message VARCHAR(200) NOT NULL DEFAULT '',
    status SMALLINT NOT NULL DEFAULT 0, -- 0:待处理 1:已同意 2:已拒绝
    handled_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_group_request_group FOREIGN KEY (group_id) REFERENCES im_group(id) ON DELETE CASCADE,
    CONSTRAINT fk_group_request_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_group_request_handler FOREIGN KEY (handled_by) REFERENCES im_user(id) ON DELETE SET NULL,
    CONSTRAINT uq_group_request UNIQUE (group_id, user_id, status)
);

CREATE INDEX IF NOT EXISTS idx_group_request_group ON im_group_request(group_id);
CREATE INDEX IF NOT EXISTS idx_group_request_user ON im_group_request(user_id);
CREATE INDEX IF NOT EXISTS idx_group_request_status ON im_group_request(status);

COMMENT ON TABLE im_group_request IS '群申请表';
COMMENT ON COLUMN im_group_request.group_id IS '群组ID';
COMMENT ON COLUMN im_group_request.user_id IS '申请人ID';
COMMENT ON COLUMN im_group_request.message IS '申请消息';
COMMENT ON COLUMN im_group_request.status IS '状态:0待处理 1已同意 2已拒绝';
COMMENT ON COLUMN im_group_request.handled_by IS '处理人ID';
