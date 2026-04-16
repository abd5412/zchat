package com.abd.imserver.im;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.util.AttributeKey;

public class WebSocketHandshakeHandler extends ChannelInboundHandlerAdapter {

    public static final AttributeKey<String> USER_AGENT_ATTR = AttributeKey.valueOf("ws_user_agent");

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof FullHttpRequest) {
            FullHttpRequest request = (FullHttpRequest) msg;
            String userAgent = request.headers().get("User-Agent", "");
            ctx.channel().attr(USER_AGENT_ATTR).set(userAgent);
        }
        super.channelRead(ctx, msg);
    }
}
