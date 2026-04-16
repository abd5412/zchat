package com.abd.imserver.conversation.service;

import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.conversation.model.Conversation;
import com.abd.imserver.conversation.repository.ConversationRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final JdbcTemplate jdbcTemplate;

    public ConversationService(ConversationRepository conversationRepository, JdbcTemplate jdbcTemplate) {
        this.conversationRepository = conversationRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    // 获取用户的会话列表
    public List<Map<String, Object>> getConversationList() {
        Long userId = UserContext.get().getId();
        List<Conversation> conversations = conversationRepository.findByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Conversation conversation : conversations) {
            Map<String, Object> convMap = new HashMap<>();
            convMap.put("id", conversation.getId());
            convMap.put("targetId", conversation.getTargetId());
            convMap.put("type", conversation.getType());
            convMap.put("lastMessage", conversation.getLastMessage());
            convMap.put("lastMessageTime", conversation.getLastMessageTime());
            convMap.put("unreadCount", conversation.getUnreadCount());
            convMap.put("isPinned", conversation.getIsPinned());
            convMap.put("isMuted", conversation.getIsMuted());

            // 获取目标信息
            if (conversation.getType() == 1) {
                // 好友
                Map<String, Object> friendInfo = getFriendInfo(conversation.getTargetId());
                convMap.put("targetName", friendInfo.get("displayName"));
                convMap.put("targetAvatar", friendInfo.get("avatarUrl"));
                convMap.put("targetStatus", friendInfo.get("status"));
            } else {
                // 群组
                Map<String, Object> groupInfo = getGroupInfo(conversation.getTargetId());
                convMap.put("targetName", groupInfo.get("name"));
                convMap.put("targetAvatar", groupInfo.get("avatarUrl"));
                convMap.put("targetStatus", null);
            }

            result.add(convMap);
        }

        return result;
    }

    // 获取好友信息
    private Map<String, Object> getFriendInfo(Long friendId) {
        String sql = "SELECT display_name, avatar_url, status FROM im_user WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            Map<String, Object> info = new HashMap<>();
            info.put("displayName", rs.getString("display_name"));
            info.put("avatarUrl", rs.getString("avatar_url"));
            info.put("status", rs.getShort("status"));
            return info;
        }, friendId);
    }

    // 获取群组信息
    private Map<String, Object> getGroupInfo(Long groupId) {
        String sql = "SELECT name, avatar_url FROM im_group WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            Map<String, Object> info = new HashMap<>();
            info.put("name", rs.getString("name"));
            info.put("avatarUrl", rs.getString("avatar_url"));
            return info;
        }, groupId);
    }

    // 创建或获取会话
    @Transactional
    public Map<String, Object> createOrGetConversation(Long targetId, Short type) {
        Long userId = UserContext.get().getId();
        // 检查是否已存在会话
        Conversation existing = conversationRepository.findByUserIdAndTargetId(userId, targetId, type).orElse(null);

        if (existing != null) {
            // 返回现有会话
            Map<String, Object> convMap = new HashMap<>();
            convMap.put("id", existing.getId());
            convMap.put("targetId", existing.getTargetId());
            convMap.put("type", existing.getType());
            convMap.put("lastMessage", existing.getLastMessage());
            convMap.put("lastMessageTime", existing.getLastMessageTime());
            convMap.put("unreadCount", existing.getUnreadCount());
            convMap.put("isPinned", existing.getIsPinned());
            convMap.put("isMuted", existing.getIsMuted());

            // 获取目标信息
            if (type == 1) {
                Map<String, Object> friendInfo = getFriendInfo(targetId);
                convMap.put("targetName", friendInfo.get("displayName"));
                convMap.put("targetAvatar", friendInfo.get("avatarUrl"));
                convMap.put("targetStatus", friendInfo.get("status"));
            } else {
                Map<String, Object> groupInfo = getGroupInfo(targetId);
                convMap.put("targetName", groupInfo.get("name"));
                convMap.put("targetAvatar", groupInfo.get("avatarUrl"));
                convMap.put("targetStatus", null);
            }

            return convMap;
        }

        // 创建新会话
        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setTargetId(targetId);
        conversation.setType(type);
        conversation.setLastMessage("");
        conversation.setLastMessageTime(LocalDateTime.now());
        conversation.setUnreadCount(0);
        conversation.setIsPinned(false);
        conversation.setIsMuted(false);

        conversationRepository.saveOrUpdate(conversation);

        // 返回新创建的会话
        return createOrGetConversation(targetId, type);
    }

    // 创建会话（如果不存在）
    public void createConversationIfAbsent(Long userId, Long targetId, Short type) {
        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setTargetId(targetId);
        conversation.setType(type);
        conversation.setLastMessage("");
        conversation.setLastMessageTime(LocalDateTime.now());
        conversation.setUnreadCount(0);
        conversation.setIsPinned(false);
        conversation.setIsMuted(false);
        conversationRepository.createIfNotExists(conversation);
    }

    // 更新指定用户的最后一条消息
    public void updateLastMessageForUser(Long userId, Long targetId, Short type, String lastMessage) {
        conversationRepository.updateLastMessage(userId, targetId, type, lastMessage);
    }

    // 增加指定用户的未读消息数
    public void incrementUnreadCountForUser(Long userId, Long targetId, Short type) {
        conversationRepository.incrementUnreadCount(userId, targetId, type);
    }

    // 更新最后一条消息
    public void updateLastMessage(Long targetId, Short type, String lastMessage) {
        Long userId = UserContext.get().getId();
        conversationRepository.updateLastMessage(userId, targetId, type, lastMessage);
    }

    // 增加未读消息数
    public void incrementUnreadCount(Long targetId, Short type) {
        Long userId = UserContext.get().getId();
        conversationRepository.incrementUnreadCount(userId, targetId, type);
    }

    // 清空未读消息
    public void clearUnreadCount(Long targetId, Short type) {
        Long userId = UserContext.get().getId();
        conversationRepository.clearUnreadCount(userId, targetId, type);
    }

    // 设置置顶
    public void setPinned(Long targetId, Short type, Boolean isPinned) {
        Long userId = UserContext.get().getId();
        conversationRepository.setPinned(userId, targetId, type, isPinned);
    }

    // 设置免打扰
    public void setMuted(Long targetId, Short type, Boolean isMuted) {
        Long userId = UserContext.get().getId();
        conversationRepository.setMuted(userId, targetId, type, isMuted);
    }

    // 删除会话
    public void deleteConversation(Long targetId, Short type) {
        Long userId = UserContext.get().getId();
        conversationRepository.delete(userId, targetId, type);
    }
}
