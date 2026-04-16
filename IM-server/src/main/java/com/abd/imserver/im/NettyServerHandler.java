package com.abd.imserver.im;

import com.abd.imserver.im.model.Message;
import com.abd.imserver.im.model.MessageType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

@Slf4j
public class NettyServerHandler extends SimpleChannelInboundHandler<String> {

    private final OnlineUserManager onlineUserManager;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NettyServerHandler(OnlineUserManager onlineUserManager) {
        this.onlineUserManager = onlineUserManager;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) {
        log.info("Received message: {}", msg);
        try {
            Message message = objectMapper.readValue(msg, Message.class);
            handleMessage(ctx, message);
        } catch (Exception e) {
            log.error("Failed to parse message", e);
            sendErrorMessage(ctx, "消息格式不正确");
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
                // TCP 服务器暂时不处理已读回执
                break;
            default:
                log.warn("Unknown message type: {}", message.getType());
                break;
        }
    }

    private void handleLogin(ChannelHandlerContext ctx, Message message) {
        Long userId = message.getSenderId();
        if (userId != null) {
            onlineUserManager.addOnlineUser(userId, ctx, "Desktop");
            // 发送登录成功消息
            Message response = new Message(MessageType.LOGIN.getValue(), userId, null, "登录成功");
            sendMessage(ctx, response);
            // 广播用户上线状态
            broadcastStatusChange(userId, 1);
        }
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
        if (receiverId != null) {
            ChannelHandlerContext receiverCtx = onlineUserManager.getChannelContext(receiverId);
            if (receiverCtx != null) {
                sendMessage(receiverCtx, message);
            } else {
                // 接收者不在线，可考虑存储消息
                log.warn("Receiver {} is offline", receiverId);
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

    private void sendMessage(ChannelHandlerContext ctx, Message message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            ctx.writeAndFlush(json);
        } catch (Exception e) {
            log.error("Failed to send message", e);
        }
    }

    private void sendErrorMessage(ChannelHandlerContext ctx, String errorMessage) {
        Message error = new Message(MessageType.ERROR.getValue(), null, null, errorMessage);
        sendMessage(ctx, error);
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("Client connected: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        log.info("Client disconnected: {}", ctx.channel().remoteAddress());
        onlineUserManager.removeOnlineUser(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Exception caught", cause);
        onlineUserManager.removeOnlineUser(ctx);
        ctx.close();
    }
}
