package com.abd.imserver.im;

import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.group.repository.GroupRepository;
import com.abd.imserver.message.repository.MessageRepository;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.LengthFieldPrepender;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;

@Slf4j
@Component
public class NettyServer {

    @Value("${im.server.port:8088}")
    private int port;

    @Value("${im.websocket.port:8089}")
    private int websocketPort;

    @Autowired
    private OnlineUserManager onlineUserManager;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private AuthService authService;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private EventLoopGroup wsBossGroup;
    private EventLoopGroup wsWorkerGroup;
    private ChannelFuture channelFuture;
    private ChannelFuture wsChannelFuture;

    @PostConstruct
    public void start() throws Exception {
        // 启动TCP服务器
        startTcpServer();
        // 启动WebSocket服务器
        startWebSocketServer();
    }

    private void startTcpServer() throws Exception {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        try {
            ServerBootstrap b = new ServerBootstrap();
            b.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline()
                                    .addLast(new LengthFieldBasedFrameDecoder(1024 * 1024, 0, 4, 0, 4))
                                    .addLast(new LengthFieldPrepender(4))
                                    .addLast(new StringDecoder())
                                    .addLast(new StringEncoder())
                                    .addLast(new NettyServerHandler(onlineUserManager));
                        }
                    });

            channelFuture = b.bind(port).sync();
            log.info("Netty TCP server started on port {}", port);
        } catch (Exception e) {
            log.error("Failed to start Netty TCP server", e);
            throw e;
        }
    }

    private void startWebSocketServer() throws Exception {
        wsBossGroup = new NioEventLoopGroup(1);
        wsWorkerGroup = new NioEventLoopGroup();

        try {
            ServerBootstrap b = new ServerBootstrap();
            b.group(wsBossGroup, wsWorkerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .childHandler(new WebSocketInitializer(onlineUserManager, messageRepository, authService, groupRepository));

            wsChannelFuture = b.bind(websocketPort).sync();
            log.info("Netty WebSocket server started on port {}", websocketPort);
        } catch (Exception e) {
            log.error("Failed to start Netty WebSocket server", e);
            throw e;
        }
    }

    @PreDestroy
    public void stop() {
        try {
            // 关闭TCP服务器
            if (channelFuture != null) {
                channelFuture.channel().close().sync();
            }
            // 关闭WebSocket服务器
            if (wsChannelFuture != null) {
                wsChannelFuture.channel().close().sync();
            }
        } catch (Exception e) {
            log.error("Error closing Netty channels", e);
        } finally {
            // 关闭TCP服务器线程池
            if (workerGroup != null) {
                workerGroup.shutdownGracefully();
            }
            if (bossGroup != null) {
                bossGroup.shutdownGracefully();
            }
            // 关闭WebSocket服务器线程池
            if (wsWorkerGroup != null) {
                wsWorkerGroup.shutdownGracefully();
            }
            if (wsBossGroup != null) {
                wsBossGroup.shutdownGracefully();
            }
            log.info("Netty servers stopped");
        }
    }
}
