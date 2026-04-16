package com.abd.imserver.im;

import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.im.model.Message;
import com.abd.imserver.im.model.MessageType;
import com.abd.imserver.message.repository.MessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import lombok.extern.slf4j.Slf4j;

import java.util.Locale;
import java.util.Objects;

@Slf4j
public class WebSocketServerHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

    private final OnlineUserManager onlineUserManager;
    private final MessageRepository messageRepository;
    private final AuthService authService;
    private final GroupRepository groupRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WebSocketServerHandler(OnlineUserManager onlineUserManager, MessageRepository messageRepository, AuthService authService, GroupRepository groupRepository) {
        this.onlineUserManager = onlineUserManager;
        this.messageRepository = messageRepository;
        this.authService = authService;
        this.groupRepository = groupRepository;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) {
        if (frame instanceof TextWebSocketFrame) {
            TextWebSocketFrame textFrame = (TextWebSocketFrame) frame;
            String msg = textFrame.text();
            log.info("Received WebSocket message: {}", msg);
            try {
                Message message = objectMapper.readValue(msg, Message.class);
                handleMessage(ctx, message);
            } catch (Exception e) {
                log.error("Failed to parse WebSocket message", e);
                sendErrorMessage(ctx, "消息格式不正确");
            }
        }
    }

    private void handleMessage(ChannelHandlerContext ctx, Message message) {
        MessageType type = MessageType.fromValue(message.getType());
        switch (type) {
            case LOGIN:
                handleLogin(ctx, message);
                break;
            case LOGOUT:
                handleLogout(ctx, message);
                break;
            case CHAT:
                handleChat(message);
                break;
            case HEARTBEAT:
                handleHeartbeat(ctx);
                break;
            case READ_RECEIPT:
                handleReadReceipt(message);
                break;
            default:
                log.warn("Unknown message type: {}", message.getType());
                break;
        }
    }

    private void handleLogin(ChannelHandlerContext ctx, Message message) {
        String authToken = message.getAuthToken();
        if (authToken == null) {
            sendErrorMessage(ctx, "登录失败：缺少认证令牌");
            return;
        }

        Long userId = authService.resolveUserIdFromToken(authToken).orElse(null);
        if (userId == null) {
            sendErrorMessage(ctx, "登录失败：认证令牌无效");
            return;
        }

        if (message.getSenderId() != null && !message.getSenderId().equals(userId)) {
            log.warn("WebSocket login senderId does not match token userId: {} != {}", message.getSenderId(), userId);
        }

        String source = detectSource(ctx);
        onlineUserManager.addOnlineUser(userId, ctx, source);
        Message response = new Message(MessageType.LOGIN.getValue(), userId, null, "登录成功");
        sendMessage(ctx, response);
        broadcastStatusChange(userId, 1);
    }

    private void handleLogout(ChannelHandlerContext ctx, Message message) {
        Long userId = message.getSenderId();
        if (userId != null) {
            onlineUserManager.removeOnlineUser(userId);
            // 发送登出成功消息
            Message response = new Message(MessageType.LOGOUT.getValue(), userId, null, "退出登录成功");
            sendMessage(ctx, response);
            // 广播用户下线状态
            broadcastStatusChange(userId, 0);
        }
    }

    private void handleChat(Message message) {
        Long receiverId = message.getReceiverId();
        Short targetType = message.getTargetType();
        if (receiverId == null) {
            return;
        }

        if (targetType != null && targetType == 2) {
            for (Long memberId : groupRepository.findMemberIdsByGroupId(receiverId)) {
                if (Objects.equals(memberId, message.getSenderId())) {
                    continue;
                }
                ChannelHandlerContext memberCtx = onlineUserManager.getChannelContext(memberId);
                if (memberCtx != null) {
                    sendMessage(memberCtx, message);
                }
            }
            return;
        }

        ChannelHandlerContext receiverCtx = onlineUserManager.getChannelContext(receiverId);
        if (receiverCtx != null) {
            sendMessage(receiverCtx, message);
        } else {
            // 接收者不在线，可考虑存储消息
            log.warn("Receiver {} is offline", receiverId);
        }
    }

    private void handleReadReceipt(Message message) {
        Long messageId = message.getMessageId();
        Long senderId = message.getSenderId();
        Long receiverId = message.getReceiverId();

        if (messageId != null && senderId != null && receiverId != null) {
            try {
                messageRepository.markAsReadById(messageId, senderId);
                ChannelHandlerContext senderCtx = onlineUserManager.getChannelContext(receiverId);
                if (senderCtx != null) {
                    sendMessage(senderCtx, message);
                }
                log.info("Received read receipt for message {} from user {} to user {}", messageId, senderId, receiverId);
            } catch (Exception e) {
                log.error("Failed to handle read receipt", e);
            }
        }
    }

    private void handleHeartbeat(ChannelHandlerContext ctx) {
        // 简单回应心跳
        Message heartbeatResponse = new Message(MessageType.HEARTBEAT.getValue(), null, null, "心跳正常");
        sendMessage(ctx, heartbeatResponse);
    }

    private void broadcastStatusChange(Long userId, int status) {
        Message statusMessage = new Message(MessageType.STATUS_CHANGE.getValue(), userId, null, String.valueOf(status));
        for (Long onlineUserId : onlineUserManager.getOnlineUserIds()) {
            if (!Objects.equals(onlineUserId, userId)) {
                ChannelHandlerContext ctx = onlineUserManager.getChannelContext(onlineUserId);
                if (ctx != null) {
                    sendMessage(ctx, statusMessage);
                }
            }
        }
    }

    private String detectSource(ChannelHandlerContext ctx) {
        String userAgent = ctx.channel().attr(WebSocketHandshakeHandler.USER_AGENT_ATTR).get();
        if (userAgent == null) {
            return "Web";
        }

        String ua = userAgent.toLowerCase(Locale.ROOT);
        if (ua.contains("android")) {
            return "Android";
        }
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ios")) {
            return "iOS";
        }
        return "Web";
    }

    private void sendMessage(ChannelHandlerContext ctx, Message message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            ctx.writeAndFlush(new TextWebSocketFrame(json));
        } catch (Exception e) {
            log.error("Failed to send WebSocket message", e);
        }
    }

    private void sendErrorMessage(ChannelHandlerContext ctx, String errorMessage) {
        Message error = new Message(MessageType.ERROR.getValue(), null, null, errorMessage);
        sendMessage(ctx, error);
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("WebSocket client connected: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        log.info("WebSocket client disconnected: {}", ctx.channel().remoteAddress());
        onlineUserManager.removeOnlineUser(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("WebSocket exception caught", cause);
        onlineUserManager.removeOnlineUser(ctx);
        ctx.close();
    }
}
