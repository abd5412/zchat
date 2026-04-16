package com.abd.imserver.im;

import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.message.repository.MessageRepository;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;

public class WebSocketInitializer extends ChannelInitializer<SocketChannel> {

    private final OnlineUserManager onlineUserManager;
    private final MessageRepository messageRepository;
    private final AuthService authService;
    private final GroupRepository groupRepository;

    public WebSocketInitializer(OnlineUserManager onlineUserManager, MessageRepository messageRepository, AuthService authService, GroupRepository groupRepository) {
        this.onlineUserManager = onlineUserManager;
        this.messageRepository = messageRepository;
        this.authService = authService;
        this.groupRepository = groupRepository;
    }

    @Override
    protected void initChannel(SocketChannel ch) {
        ChannelPipeline pipeline = ch.pipeline();

        // HTTP 编解码器
        pipeline.addLast(new HttpServerCodec());
        // HTTP 消息聚合器
        pipeline.addLast(new HttpObjectAggregator(65536));
        // 握手信息提取
        pipeline.addLast(new WebSocketHandshakeHandler());
        // WebSocket 协议处理器
        pipeline.addLast(new WebSocketServerProtocolHandler("/ws"));
        // WebSocket 消息处理器
        pipeline.addLast(new WebSocketServerHandler(onlineUserManager, messageRepository, authService, groupRepository));
    }
}
