package com.abd.imserver.message.service;

import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.conversation.service.ConversationService;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.im.OnlineUserManager;
import com.abd.imserver.im.model.Message;
import com.abd.imserver.im.model.MessageType;
import com.abd.imserver.message.repository.MessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationService conversationService;
    private final OnlineUserManager onlineUserManager;
    private final GroupRepository groupRepository;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    public MessageService(MessageRepository messageRepository, ConversationService conversationService, OnlineUserManager onlineUserManager, GroupRepository groupRepository, JdbcTemplate jdbcTemplate) {
        this.messageRepository = messageRepository;
        this.conversationService = conversationService;
        this.onlineUserManager = onlineUserManager;
        this.groupRepository = groupRepository;
        this.objectMapper = new ObjectMapper();
        this.jdbcTemplate = jdbcTemplate;
    }

    // 发送消息
    @Transactional
    public Map<String, Object> sendMessage(Long receiverId, Short type, String content) {
        Long senderId = UserContext.get().getId();

        // 保存消息到数据库并获取ID
        Long messageId = saveMessage(senderId, receiverId, type, content);

        // 确保发送者的会话已存在并更新最后一条消息
        conversationService.createConversationIfAbsent(senderId, receiverId, type);
        conversationService.updateLastMessageForUser(senderId, receiverId, type, content);

        if (type == 1) {
            // 私聊：接收者会话要与发送者对调
            conversationService.createConversationIfAbsent(receiverId, senderId, type);
            conversationService.updateLastMessageForUser(receiverId, senderId, type, content);
            conversationService.incrementUnreadCountForUser(receiverId, senderId, type);
        } else {
            // 群聊：更新每个群成员的群会话并增加未读
            for (Long memberId : groupRepository.findMemberIdsByGroupId(receiverId)) {
                conversationService.createConversationIfAbsent(memberId, receiverId, type);
                conversationService.updateLastMessageForUser(memberId, receiverId, type, content);
                if (!memberId.equals(senderId)) {
                    conversationService.incrementUnreadCountForUser(memberId, receiverId, type);
                }
            }
        }

        // 发送实时消息给接收者或群内在线成员
        sendRealTimeMessage(senderId, receiverId, type, content, messageId);

        Map<String, Object> result = new HashMap<>();
        result.put("messageId", messageId);
        return result;
    }

    // 保存消息并返回ID
    private Long saveMessage(Long senderId, Long receiverId, Short type, String content) {
        String sql = "INSERT INTO im_message (sender_id, receiver_id, type, content, status, created_at) " +
                "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP) RETURNING id";
        return jdbcTemplate.queryForObject(sql, Long.class, senderId, receiverId, type, content, (short) 0);
    }

    // 发送实时消息
    private void sendRealTimeMessage(Long senderId, Long receiverId, Short type, String content, Long messageId) {
        Message imMessage = new Message(MessageType.CHAT.getValue(), senderId, receiverId, content, messageId);
        imMessage.setTargetType(type);

        if (type == 1) {
            ChannelHandlerContext receiverCtx = onlineUserManager.getChannelContext(receiverId);
            if (receiverCtx != null) {
                sendChannelMessage(receiverCtx, imMessage);
            }
            return;
        }

        for (Long memberId : groupRepository.findMemberIdsByGroupId(receiverId)) {
            if (memberId.equals(senderId)) {
                continue;
            }
            ChannelHandlerContext memberCtx = onlineUserManager.getChannelContext(memberId);
            if (memberCtx != null) {
                sendChannelMessage(memberCtx, imMessage);
            }
        }
    }

    private void sendChannelMessage(ChannelHandlerContext ctx, Message message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            if (ctx.pipeline().get(WebSocketServerProtocolHandler.class) != null) {
                ctx.writeAndFlush(new TextWebSocketFrame(json));
            } else {
                ctx.writeAndFlush(json);
            }
        } catch (Exception e) {
            log.error("Failed to send real-time message", e);
        }
    }

    // 发送已读回执
    public void sendReadReceipt(Long messageId, Long senderId, Long receiverId) {
        Long currentUserId = UserContext.get().getId();
        messageRepository.markAsReadById(messageId, currentUserId);
        ChannelHandlerContext senderCtx = onlineUserManager.getChannelContext(senderId);
        if (senderCtx != null) {
            Message readReceipt = new Message(MessageType.READ_RECEIPT.getValue(), receiverId, senderId, "", messageId);
            sendChannelMessage(senderCtx, readReceipt);
        }
    }

    // 获取消息列表
    public List<Map<String, Object>> getMessageList(Long targetId, Short type, int limit, int offset) {
        Long userId = UserContext.get().getId();
        List<com.abd.imserver.message.model.Message> messages = messageRepository.findByUserIdAndTargetId(userId, targetId, type, limit, offset);

        if (type == 1) {
            // 私聊消息可以使用单一接收者状态记录
            messageRepository.markAsRead(userId, targetId, type);
        }
        conversationService.clearUnreadCount(targetId, type);
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (com.abd.imserver.message.model.Message msg : messages) {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("id", msg.getId());
            msgMap.put("senderId", msg.getSenderId());
            msgMap.put("receiverId", msg.getReceiverId());
            msgMap.put("content", msg.getContent());
            msgMap.put("createdAt", msg.getCreatedAt());
            msgMap.put("me", msg.getSenderId().equals(userId));
            msgMap.put("status", msg.getStatus());
            result.add(msgMap);
        }
        
        return result;
    }

    // 获取消息历史
    public List<Map<String, Object>> getMessageHistory(Long targetId, Short type, int limit, int offset) {
        Long userId = UserContext.get().getId();
        List<com.abd.imserver.message.model.Message> messages = messageRepository.findByUserIdAndTargetId(userId, targetId, type, limit, offset);
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (com.abd.imserver.message.model.Message msg : messages) {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("id", msg.getId());
            msgMap.put("senderId", msg.getSenderId());
            msgMap.put("receiverId", msg.getReceiverId());
            msgMap.put("content", msg.getContent());
            msgMap.put("createdAt", msg.getCreatedAt());
            msgMap.put("me", msg.getSenderId().equals(userId));
            msgMap.put("status", msg.getStatus());
            result.add(msgMap);
        }
        
        return result;
    }

    // 增加未读消息数（用于消息推送）
    public void incrementUnreadCount(Long targetId, Short type) {
        conversationService.incrementUnreadCount(targetId, type);
    }

    // 清空未读消息数
    public void clearUnreadCount(Long targetId, Short type) {
        Long userId = UserContext.get().getId();
        messageRepository.markAsRead(userId, targetId, type);
        conversationService.clearUnreadCount(targetId, type);
    }
}
