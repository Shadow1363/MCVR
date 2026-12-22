package dev.mcvr.lan;

import gg.playit.ForwardingSocketCompatLayer;
import gg.playit.Platform;
import gg.playit.PlayitAgent;
import io.netty.channel.socket.SocketChannel;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class LanSession implements Platform, Runnable {
    private final Minecraft client;
    private final IntegratedServer server;
    private final int port;
    private final CountDownLatch ready = new CountDownLatch(1);
    private final CountDownLatch stopped = new CountDownLatch(1);
    private volatile String domain;
    private volatile ForwardingSocketCompatLayer bridge;
    private final Thread worker;

    public LanSession(Minecraft client, IntegratedServer server, int port) {
        this.client = client;
        this.server = server;
        this.port = port;
        worker = Thread.ofPlatform().daemon().name("MCVR-playit").unstarted(this::host);
        worker.start();
    }

    private void chat(String text) {
        client.execute(() -> {
            if (client.getSingleplayerServer() == server && server.isPublished()
                    && server.getPort() == port && client.player != null)
                client.player.sendSystemMessage(Component.literal("[playit.gg] " + text));
        });
    }

    private void host() {
        chat("Connecting to LAN port " + port + "...");
        try {
            var path = Path.of(System.getProperty("mcvr.playit.path"));
            var key = Files.readString(path).strip();
            if (key.isBlank() || !active()) return;
            try (var agent = new PlayitAgent(this, key)) {
                bridge = new ForwardingSocketCompatLayer("minecraft-java", new InetSocketAddress("127.0.0.1", port), agent);
                agent.run();
                if (!ready.await(45,TimeUnit.SECONDS) || domain == null)
                    throw new java.io.IOException("No registered tunnel");
                maintainListing();
            }
        } catch (InterruptedException cancelled) {
            Thread.currentThread().interrupt();
        } catch (Exception | LinkageError failure) {
            if (active()) {
                System.err.println("[MCVR] playit unavailable: " + failure.getClass().getSimpleName());
                chat("Public link unavailable. LAN stays local. Check playit.gg and reopen LAN.");
            }
        } finally {
            stopped.countDown();
            bridge = null;
        }
    }

    // Run on the existing host worker after tunnel registration. Network delays
    // must never block rendering, game ticks or the Playit callback thread.
    private void maintainListing() throws InterruptedException {
        String name = System.getProperty("mcvr.discord.host", "");
        if (name.isEmpty()) {
            stopped.await();
            return;
        }
        DiscordListing listing = null;
        try {
            listing = DiscordListing.create(name, server.getWorldData().getLevelName());
            boolean warned = false;
            while (active()) {
                boolean sent = listing.refresh(domain, server.getPlayerList().getMaxPlayers());
                if (!sent && !warned) chat("Discord listing unavailable. Your Playit link still works.");
                warned = !sent;
                if (stopped.await(30, TimeUnit.SECONDS)) break;
            }
        } catch (RuntimeException | LinkageError unavailable) {
            chat("Discord listing unavailable. Your Playit link still works.");
            stopped.await();
        } finally {
            // An interrupted host worker still needs to send its final DELETE.
            boolean interrupted = Thread.interrupted();
            if (listing != null) listing.close();
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    @Override public boolean active() {
        return stopped.getCount() != 0 && server.isRunning() && server.isPublished() && server.getPort() == port;
    }
    @Override public void run() {
        stopped.countDown();
        ready.countDown();
        worker.interrupt();
    }
    @Override public void newMinecraftConnection(InetSocketAddress peer, SocketChannel channel) {
        var target = bridge;
        if (target == null || !active()) channel.close();
        else target.receivedConnection(null, peer, channel);
    }
    @Override public synchronized void tunnelAddressInformation(String address) {
        if (!active() || address.equals(domain) || !address.matches("[a-zA-Z0-9.-]{1,253}(:[0-9]{1,5})?")) return;
        domain = address;
        ready.countDown();
        chat("Public server: " + address);
    }
    @Override public void notifyError() {
        if (active()) chat("Connection error. Reopen LAN to retry.");
        run();
    }
    @Override public Logger getLogger() { return NOPLogger.NOP_LOGGER; }
}
