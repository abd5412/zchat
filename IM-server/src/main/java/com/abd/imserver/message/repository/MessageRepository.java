package com.abd.imserver.message.repository;

import com.abd.imserver.message.model.Message;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class MessageRepository {

    private final JdbcTemplate jdbcTemplate;

    public MessageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Message> messageRowMapper = new RowMapper<Message>() {
        @Override
        public Message mapRow(ResultSet rs, int rowNum) throws SQLException {
            Message message = new Message();
            message.setId(rs.getLong("id"));
            message.setSenderId(rs.getLong("sender_id"));
            message.setReceiverId(rs.getLong("receiver_id"));
            message.setType(rs.getShort("type"));
            message.setContent(rs.getString("content"));
            message.setStatus(rs.getShort("status"));
            message.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
            return message;
        }
    };

    // 保存消息
    public void save(Message message) {
        String sql = "INSERT INTO im_message (sender_id, receiver_id, type, content, status, created_at) " +
                "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        jdbcTemplate.update(sql,
                message.getSenderId(),
                message.getReceiverId(),
                message.getType(),
                message.getContent(),
                message.getStatus());
    }

    // 获取消息列表
    public List<Message> findByUserIdAndTargetId(Long userId, Long targetId, Short type, int limit, int offset) {
        if (type == 1) {
            String sql = "SELECT * FROM im_message " +
                    "WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                    "AND type = ? " +
                    "ORDER BY created_at DESC " +
                    "LIMIT ? OFFSET ?";
            return jdbcTemplate.query(sql, messageRowMapper, userId, targetId, targetId, userId, type, limit, offset);
        }

        String sql = "SELECT * FROM im_message " +
                "WHERE receiver_id = ? AND type = ? " +
                "ORDER BY created_at DESC " +
                "LIMIT ? OFFSET ?";
        return jdbcTemplate.query(sql, messageRowMapper, targetId, type, limit, offset);
    }

    // 标记消息为已读
    public void markAsRead(Long userId, Long targetId, Short type) {
        if (type != 1) {
            return;
        }
        String sql = "UPDATE im_message SET status = 1 " +
                "WHERE receiver_id = ? AND sender_id = ? AND type = ? AND status = 0";
        jdbcTemplate.update(sql, userId, targetId, type);
    }

    // 标记指定消息为已读
    public void markAsReadById(Long messageId, Long receiverId) {
        String sql = "UPDATE im_message SET status = 1 WHERE id = ?";
        jdbcTemplate.update(sql, messageId);
    }

    // 获取未读消息数
    public int getUnreadCount(Long userId, Long targetId, Short type) {
        String sql = "SELECT COUNT(*) FROM im_message " +
                "WHERE receiver_id = ? AND sender_id = ? AND type = ? AND status = 0";
        return jdbcTemplate.queryForObject(sql, Integer.class, userId, targetId, type);
    }

    // 获取最后一条消息
    public Message findLastMessage(Long userId, Long targetId, Short type) {
        if (type == 1) {
            String sql = "SELECT * FROM im_message " +
                    "WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                    "AND type = ? " +
                    "ORDER BY created_at DESC " +
                    "LIMIT 1";
            List<Message> messages = jdbcTemplate.query(sql, messageRowMapper, userId, targetId, targetId, userId, type);
            return messages.isEmpty() ? null : messages.get(0);
        }

        String sql = "SELECT * FROM im_message " +
                "WHERE receiver_id = ? AND type = ? " +
                "ORDER BY created_at DESC " +
                "LIMIT 1";
        List<Message> messages = jdbcTemplate.query(sql, messageRowMapper, targetId, type);
        return messages.isEmpty() ? null : messages.get(0);
    }
}
