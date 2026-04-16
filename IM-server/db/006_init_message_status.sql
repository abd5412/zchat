-- 消息已读状态表 (用于群聊消息的多接收者已读追踪)
CREATE TABLE IF NOT EXISTS im_message_status (
    id BIGSERIAL PRIMARY KEY,
    message_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_message_status_message FOREIGN KEY (message_id) REFERENCES im_message(id) ON DELETE CASCADE,
    CONSTRAINT fk_message_status_user FOREIGN KEY (user_id) REFERENCES im_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_message_status UNIQUE (message_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_message_status_message ON im_message_status(message_id);
CREATE INDEX IF NOT EXISTS idx_message_status_user ON im_message_status(user_id);
CREATE INDEX IF NOT EXISTS idx_message_status_read_at ON im_message_status(read_at);

COMMENT ON TABLE im_message_status IS '消息已读状态表 - 追踪群聊中各成员的已读状态';
COMMENT ON COLUMN im_message_status.message_id IS '消息ID';
COMMENT ON COLUMN im_message_status.user_id IS '用户ID(接收者)';
COMMENT ON COLUMN im_message_status.read_at IS '已读时间';
COMMENT ON COLUMN im_message_status.created_at IS '创建时间';
COMMENT ON COLUMN im_message_status.updated_at IS '更新时间';
