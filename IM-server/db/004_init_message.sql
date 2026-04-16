-- 消息表
CREATE TABLE IF NOT EXISTS im_message (
    id BIGSERIAL PRIMARY KEY,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    type SMALLINT NOT NULL DEFAULT 1, -- 1:好友 2:群组
    content TEXT NOT NULL,
    status SMALLINT NOT NULL DEFAULT 0, -- 0:未读 1:已读
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_message_sender FOREIGN KEY (sender_id) REFERENCES im_user(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_message_sender_receiver ON im_message(sender_id, receiver_id, type, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_message_receiver ON im_message(receiver_id, type, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_message_created_at ON im_message(created_at DESC);

COMMENT ON TABLE im_message IS '消息表';
COMMENT ON COLUMN im_message.sender_id IS '发送者ID';
COMMENT ON COLUMN im_message.receiver_id IS '目标ID(好友ID或群组ID)';
COMMENT ON COLUMN im_message.type IS '类型:1好友 2群组';
COMMENT ON COLUMN im_message.content IS '消息内容';
COMMENT ON COLUMN im_message.status IS '状态:0未读 1已读';
