package gg.playit;

import gg.playit.proto.control.AgentSessionId;
import gg.playit.proto.control.c2s.AgentKeepAliveControlRequest;
import gg.playit.proto.control.c2s.ControlRpcRequest;
import gg.playit.proto.control.c2s.PingControlRequest;
import gg.playit.proto.control.c2s.SetupUdpChannelControlRequest;
import gg.playit.proto.control.s2c.*;
import gg.playit.proto.rest.*;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.*;



import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.DatagramChannel;
import io.netty.channel.socket.DatagramPacket;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.HashedWheelTimer;
import io.netty.util.Timeout;
import io.netty.util.Timer;
import org.slf4j.Logger;

import java.io.Closeable;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.InvalidParameterException;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class PlayitAgent implements Closeable {
    // MCVR uses a linked agent for exactly one published Minecraft Java server.
    public final Platform platform;
    public final ApiClient apiClient = new ApiClient();
    public final EventLoopGroup group = new NioEventLoopGroup(2);
    public final Logger logger;
    private Channel controlChannel;
    private final Timer timer = new HashedWheelTimer();
    private volatile AgentRundataResponse cachedRundata;
    private volatile boolean registered;

    public PlayitAgent(Platform platform, String key) {
        this.platform = platform;
        logger = platform.getLogger();
        apiClient.setAgentKey(key);
    }

    private void announce() {
        if (!registered) return;
        for (var tunnel : cachedRundata.tunnels) {
            if ("minecraft-java".equals(tunnel.tunnel_type) && tunnel.disabled == null) {
                String domain = tunnel.custom_domain;
                if (domain == null || domain.isBlank()) domain = tunnel.assigned_domain;
                if (domain != null && !domain.isBlank()) platform.tunnelAddressInformation(domain);
                return;
            }
        }
    }

    private void setupTunnels() throws IOException, InterruptedException {
        var rundataResp = apiClient.agentsRundata();
        if (!(rundataResp instanceof AgentRundataResponse))
            throw new IOException("rundata error: " + rundataResp.toString());
        var id = ((AgentRundataResponse) rundataResp).agent_id;
        var tunnels = ((AgentRundataResponse) rundataResp).tunnels;
        if (tunnels.stream().noneMatch(e -> "minecraft-java".equals(e.tunnel_type))) {
            var tunnelResp = apiClient.tunnelsCreate(new TunnelsCreateRequest(
                    "Minecraft Java",
                    "minecraft-java",
                    "tcp",
                    1,
                    new TunnelOriginCreate("managed", new TunnelOriginCreateManaged(id)),
                    true,
                    new TunnelCreateUseAllocation("region", new TunnelCreateUseAllocationRegion("global"))
            ));
            if (!(tunnelResp instanceof TunnelsCreateResponse))
                throw new IOException("tunnel creation error: " + tunnelResp.toString());
        }
    }

    public void run() throws IOException, InterruptedException {
        var rundataResp = apiClient.agentsRundata();
        if (!(rundataResp instanceof AgentRundataResponse)) {
            throw new IOException("Error getting agent data: " + rundataResp.toString());
        }
        cachedRundata = (AgentRundataResponse) rundataResp;
        if (!"self-managed".equals(cachedRundata.agent_type) || !"ready".equals(cachedRundata.account_status))
            throw new IOException("Agent is not ready");
        var resp = apiClient.agentsRoutingGet();
        if (!(resp instanceof AgentRoutingGetResponse))
            throw new IOException("agent routing error: " + resp.toString());
        List<InetSocketAddress> addrsToTry = new ArrayList<>();
        for (String addr : ((AgentRoutingGetResponse) resp).targets4) {
            addrsToTry.add(new InetSocketAddress(Inet4Address.getByName(addr), 5525));
        }
        if (addrsToTry.isEmpty()) throw new IOException("No IPv4 routes");
        Bootstrap b = new Bootstrap();
        b.group(group);
        b.channel(NioDatagramChannel.class);
        b.handler(new ControlChannelHandler(addrsToTry));
        controlChannel = b.bind(0).channel();
    }

    @Override public void close() {
        timer.stop();
        if (controlChannel != null) controlChannel.close();
        group.shutdownGracefully(0, 2, TimeUnit.SECONDS).awaitUninterruptibly();
        apiClient.close();
    }

    private class ControlChannelHandler extends SimpleChannelInboundHandler<DatagramPacket> {
        private final Set<Long> pendingRequests = new HashSet<>();
        private byte[] authKey;

        private final List<InetSocketAddress> addresses;
        private int currentTargetAddress = 0;
        private int currentTargetAddressTries = 0;

        private int rtt = -1;

        private long expiry = 0;
        private AgentSessionId id;

        private Timeout establishReattemptTimeout;
        private Timeout keepaliveTimeout;
        private Timeout pingTimeout;



        public ControlChannelHandler(List<InetSocketAddress> addresses) {
            this.addresses = addresses;
        }

        @Override
        protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket msg) throws Exception {
            if (!msg.sender().equals(addresses.get(currentTargetAddress))) {
                logger.warn("Bad sender tunnel_addr, discarding unread");
                return;
            }
            var buffer = msg.content();
            var parsed = WireReadable.from(buffer);
            if (parsed instanceof ControlRpcResponse rpcResponse) {
                if (!pendingRequests.remove(rpcResponse.request_id())) {
                    logger.error("Got a response to a nonexistent request?");
                    return;
                }
                if (rpcResponse.content() instanceof PongControlResponse pong) {
                    if (pong.session_expire_at().isPresent()) {
                        expiry = (pong.session_expire_at().getAsLong() - pong.server_now()) + pong.request_now(); // wrong to about RTT, which is Close Enough
                    }
                    if (expiry < System.currentTimeMillis()) {
                        rtt = (int) (System.currentTimeMillis() - pong.request_now());
                        establishReattemptTimeout.cancel();
                        var registerResp = apiClient.protoRegister(new ProtoRegisterRequest(
                                new PlayitAgentVersion(
                                        "fe4b4acd-19a7-45a8-9f31-c88cb9969855",
                                        0,
                                        1,
                                        0
                                ),
                                2,
                                "minecraft-plugin",
                                pong.client_addr().toString(),
                                pong.tunnel_addr().toString()
                        ));
                        if (!(registerResp instanceof ProtoRegisterResponse)) {
                            platform.notifyError();
                            return;
                        }
                        authKey = HexFormat.of().parseHex(((ProtoRegisterResponse) registerResp).key);
                        var ch = ctx.channel();
                        var keyBuffer = ch.alloc().buffer(8 + authKey.length);
                        var lastRequestId = System.currentTimeMillis();
                        keyBuffer.writeLong(lastRequestId);
                        pendingRequests.add(lastRequestId);
                        keyBuffer.writeBytes(authKey);
                        ch.writeAndFlush(new DatagramPacket(keyBuffer, addresses.get(currentTargetAddress)));
                        setupTunnels();
                    }
                } else if (rpcResponse.content() instanceof RequestQueuedControlResponse) {
                    timer.newTimeout(timeout -> {
                        var ch = ctx.channel();
                        var keyBuffer = ch.alloc().buffer(8 + authKey.length);
                        var lastRequestId = System.currentTimeMillis();
                        keyBuffer.writeLong(lastRequestId);
                        pendingRequests.add(lastRequestId);
                        keyBuffer.writeBytes(authKey);
                        ch.writeAndFlush(new DatagramPacket(keyBuffer, addresses.get(currentTargetAddress)));
                    }, 200, TimeUnit.MILLISECONDS);
                } else if (rpcResponse.content() instanceof AgentRegisteredControlResponse agentRegistered) {
                    expiry = agentRegistered.expires_at();
                    id = agentRegistered.id();
                    if (pingTimeout == null) {
                        pingTimeout = timer.newTimeout(timeout -> {
                            var ch = ctx.channel();
                            sendPacket(ch, new ControlRpcRequest(200, new PingControlRequest(System.currentTimeMillis(), OptionalInt.of(rtt), Optional.of(id))));
                            pingTimeout = timer.newTimeout(timeout.task(), 1000, TimeUnit.MILLISECONDS);
                        }, 1000, TimeUnit.MILLISECONDS);
                    }
                    if (keepaliveTimeout == null) {
                        keepaliveTimeout = timer.newTimeout(timeout -> {
                            var ch = ctx.channel();
                            sendPacket(ch, new ControlRpcRequest(100, new AgentKeepAliveControlRequest(id)));
                            keepaliveTimeout = timer.newTimeout(timeout.task(), 10, TimeUnit.SECONDS);
                        }, 10, TimeUnit.SECONDS);
                    }
                    registered = true;
                    announce();
                } else {
                    logger.error("Unhandled response type!");
                }
            } else if (parsed instanceof AbstractNewClient newClient) {
                Bootstrap b = new Bootstrap();
                b.group(group);
                b.channel(NioSocketChannel.class);
                b.handler(new ChannelInboundHandlerAdapter() {
                    private int remaining = 8;
                    @Override
                    public void channelActive(ChannelHandlerContext ctx) throws Exception {
                        var token = newClient.claim_instructions().token();
                        var buf = ctx.alloc().buffer(token.length);
                        buf.writeBytes(token);
                        ctx.channel().writeAndFlush(buf);
                        for (AgentTunnel tunnel : cachedRundata.tunnels) {
                            if (newClient.matches(tunnel) && platform.active()) {
                                if ("minecraft-java".equals(tunnel.tunnel_type) && tunnel.disabled == null && registered) {
                                    platform.newMinecraftConnection(newClient.peer_addr().address(), (SocketChannel) ctx.channel());
                                } else {
                                    logger.error("No protocol registered for tunnel ID {}! Closing connection!", tunnel.id);
                                    ctx.channel().close();
                                }
                                super.channelActive(ctx);
                                return;
                            }
                        }
                        logger.error("Could not match TCP connection to a tunnel! Closing connection!");
                        super.channelActive(ctx);
                        ctx.channel().close();
                    }

                    @Override
                    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                        ByteBuf data = (ByteBuf) msg;
                        int skip = Math.min(remaining, data.readableBytes());
                        data.skipBytes(skip);
                        remaining -= skip;
                        if (!data.isReadable()) {
                            data.release();
                            if (remaining == 0) ctx.pipeline().remove(this);
                            ctx.read();
                            return;
                        }
                        ctx.pipeline().remove(this);
                        super.channelRead(ctx, msg);
                    }
                });
                b.connect(newClient.claim_instructions().address().address());
            }
        }

        private void sendPacket(Channel ch, ControlRpcRequest packet) throws IOException {
            var buffer = ch.alloc().buffer();
            pendingRequests.add(packet.request_id());
            packet.writeTo(buffer);
            ch.writeAndFlush(new DatagramPacket(buffer, addresses.get(currentTargetAddress)));
        }

        @Override
        public void channelActive(ChannelHandlerContext ctx) throws Exception {
            super.channelActive(ctx);
            sendPacket(ctx.channel(), new ControlRpcRequest(1, new PingControlRequest(System.currentTimeMillis(), OptionalInt.empty(), Optional.empty())));
            establishReattemptTimeout = timer.newTimeout(timeout -> {
                currentTargetAddressTries += 1;
                var isv6 = addresses.get(currentTargetAddress).getAddress() instanceof Inet6Address;
                var maxAttempts = isv6 ? 3 : 5;
                if (currentTargetAddressTries >= maxAttempts) {
                    currentTargetAddress += 1;
                    currentTargetAddress %= addresses.size();
                    logger.info("trying next tunnel_addr: {}", addresses.get(currentTargetAddress));
                }
                sendPacket(ctx.channel(), new ControlRpcRequest(1, new PingControlRequest(System.currentTimeMillis(), OptionalInt.empty(), Optional.empty())));
                establishReattemptTimeout = timer.newTimeout(timeout.task(), 500, TimeUnit.MILLISECONDS);
            }, 500, TimeUnit.MILLISECONDS);

            timer.newTimeout(timeout -> {
                timer.newTimeout(timeout.task(), 10, TimeUnit.SECONDS);
                if (apiClient.agentsRundata() instanceof AgentRundataResponse data) {
                    cachedRundata = data;
                    announce();
                }
            }, 10, TimeUnit.SECONDS);
        }

        @Override public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            platform.notifyError();
        }
    }
}
