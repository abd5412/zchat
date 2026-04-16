package com.abd.imserver.conversation.repository;

import com.abd.imserver.conversation.model.Conversation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class ConversationRepository {

    private final JdbcTemplate jdbcTemplate;

    public ConversationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Conversation> conversationRowMapper = new RowMapper<Conversation>() {
        @Override
        public Conversation mapRow(ResultSet rs, int rowNum) throws SQLException {
            Conversation conversation = new Conversation();
            conversation.setId(rs.getLong("id"));
            conversation.setUserId(rs.getLong("user_id"));
            conversation.setTargetId(rs.getLong("target_id"));
            conversation.setType(rs.getShort("type"));
            conversation.setLastMessage(rs.getString("last_message"));
            conversation.setLastMessageTime(rs.getTimestamp("last_message_time").toLocalDateTime());
            conversation.setUnreadCount(rs.getInt("unread_count"));
            conversation.setIsPinned(rs.getBoolean("is_pinned"));
            conversation.setIsMuted(rs.getBoolean("is_muted"));
            conversation.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
            conversation.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
            return conversation;
        }
    };

    // 获取用户的会话列表
    public List<Conversation> findByUserId(Long userId) {
        String sql = "SELECT * FROM im_conversation WHERE user_id = ? ORDER BY is_pinned DESC, updated_at DESC";
        return jdbcTemplate.query(sql, conversationRowMapper, userId);
    }

    // 根据用户ID和目标ID查找会话
    public Optional<Conversation> findByUserIdAndTargetId(Long userId, Long targetId, Short type) {
        String sql = "SELECT * FROM im_conversation WHERE user_id = ? AND target_id = ? AND type = ?";
        List<Conversation> conversations = jdbcTemplate.query(sql, conversationRowMapper, userId, targetId, type);
        return conversations.isEmpty() ? Optional.empty() : Optional.of(conversations.get(0));
    }

    // 创建或更新会话
    public void saveOrUpdate(Conversation conversation) {
        String sql = "INSERT INTO im_conversation (user_id, target_id, type, last_message, last_message_time, unread_count, is_pinned, is_muted, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (user_id, target_id, type) DO UPDATE SET " +
                "last_message = EXCLUDED.last_message, " +
                "last_message_time = EXCLUDED.last_message_time, " +
                "unread_count = EXCLUDED.unread_count, " +
                "updated_at = CURRENT_TIMESTAMP";
        jdbcTemplate.update(sql,
                conversation.getUserId(),
                conversation.getTargetId(),
                conversation.getType(),
                conversation.getLastMessage(),
                conversation.getLastMessageTime(),
                conversation.getUnreadCount(),
                conversation.getIsPinned(),
                conversation.getIsMuted());
    }

    // 创建会话（如果不存在）
    public void createIfNotExists(Conversation conversation) {
        String sql = "INSERT INTO im_conversation (user_id, target_id, type, last_message, last_message_time, unread_count, is_pinned, is_muted, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (user_id, target_id, type) DO NOTHING";
        jdbcTemplate.update(sql,
                conversation.getUserId(),
                conversation.getTargetId(),
                conversation.getType(),
                conversation.getLastMessage(),
                conversation.getLastMessageTime(),
                conversation.getUnreadCount(),
                conversation.getIsPinned(),
                conversation.getIsMuted());
    }

    // 更新最后一条消息
    public void updateLastMessage(Long userId, Long targetId, Short type, String lastMessage) {
        String sql = "UPDATE im_conversation SET last_message = ?, last_message_time = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP " +
                "WHERE user_id = ? AND target_id = ? AND type = ?";
        jdbcTemplate.update(sql, lastMessage, userId, targetId, type);
    }

    // 增加未读消息数
    public void incrementUnreadCount(Long userId, Long targetId, Short type) {
        String sql = "UPDATE im_conversation SET unread_count = unread_count + 1, updated_at = CURRENT_TIMESTAMP " +
                "WHERE user_id = ? AND target_id = ? AND type = ?";
        jdbcTemplate.update(sql, userId, targetId, type);
    }

    // 清空未读消息数
    public void clearUnreadCount(Long userId, Long targetId, Short type) {
        String sql = "UPDATE im_conversation SET unread_count = 0, updated_at = CURRENT_TIMESTAMP " +
                "WHERE user_id = ? AND target_id = ? AND type = ?";
        jdbcTemplate.update(sql, userId, targetId, type);
    }

    // 设置置顶
    public void setPinned(Long userId, Long targetId, Short type, Boolean isPinned) {
        String sql = "UPDATE im_conversation SET is_pinned = ?, updated_at = CURRENT_TIMESTAMP " +
                "WHERE user_id = ? AND target_id = ? AND type = ?";
        jdbcTemplate.update(sql, isPinned, userId, targetId, type);
    }

    // 设置免打扰
    public void setMuted(Long userId, Long targetId, Short type, Boolean isMuted) {
        String sql = "UPDATE im_conversation SET is_muted = ?, updated_at = CURRENT_TIMESTAMP " +
                "WHERE user_id = ? AND target_id = ? AND type = ?";
        jdbcTemplate.update(sql, isMuted, userId, targetId, type);
    }

    // 删除会话
    public void delete(Long userId, Long targetId, Short type) {
        String sql = "DELETE FROM im_conversation WHERE user_id = ? AND target_id = ? AND type = ?";
        jdbcTemplate.update(sql, userId, targetId, type);
    }
}
