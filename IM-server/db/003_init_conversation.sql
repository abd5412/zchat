-- 会话列表表
CREATE TABLE IF NOT EXISTS im_conversation (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    target_id BIGINT NOT NULL,
    type SMALLINT NOT NULL DEFAULT 1, -- 1:好友 2:群组
    last_message VARCHAR(500) NOT NULL DEFAULT '',
    last_message_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unread_count INT NOT NULL DEFAULT 0,
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    is_muted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conversation_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_conversation_user_target UNIQUE (user_id, target_id, type)
);

CREATE INDEX IF NOT EXISTS idx_conversation_user ON im_conversation(user_id);
CREATE INDEX IF NOT EXISTS idx_conversation_target ON im_conversation(target_id);
CREATE INDEX IF NOT EXISTS idx_conversation_type ON im_conversation(type);
CREATE INDEX IF NOT EXISTS idx_conversation_updated_at ON im_conversation(updated_at DESC);

COMMENT ON TABLE im_conversation IS '会话列表表';
COMMENT ON COLUMN im_conversation.user_id IS '用户ID';
COMMENT ON COLUMN im_conversation.target_id IS '目标ID(好友ID或群组ID)';
COMMENT ON COLUMN im_conversation.type IS '类型:1好友 2群组';
COMMENT ON COLUMN im_conversation.last_message IS '最后一条消息';
COMMENT ON COLUMN im_conversation.last_message_time IS '最后消息时间';
COMMENT ON COLUMN im_conversation.unread_count IS '未读消息数';
COMMENT ON COLUMN im_conversation.is_pinned IS '是否置顶';
COMMENT ON COLUMN im_conversation.is_muted IS '是否免打扰';
