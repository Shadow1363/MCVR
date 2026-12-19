package dev.couchcraft.net;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import com.mojang.authlib.services.ProfileActionType;
import com.mojang.authlib.services.ProfileResult;
import dev.couchcraft.mixin.access.MinecraftAccessor;
import dev.couchcraft.mixin.access.ConnectScreenAccessor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.multiplayer.chat.report.*;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.server.network.EventLoopGroupHolder;

/** One remote seat. Never mutate Minecraft's process-wide host identity. */
public final class OnlineGuest implements AutoCloseable {
	public interface Login {
		void couchcraft$bind(OnlineGuest guest);
	}

	public final User user;
	public final ProfileResult profile;
	public final UserApiService.UserProperties properties;
	public final ProfileKeyPairManager keys;
	public final ReportingContext reports;
	public final ClientTelemetryManager telemetry;
	public final PlayerSocialManager social;
	private final RemoteFriendListUpdateHandler updates;
	private final ServerData server;
	public final Connection connection;

	public static boolean allowed(boolean servers, boolean banned, boolean rename, UUID host, UUID requested, UUID verified) {
		return servers && !banned && !rename && !host.equals(requested) && requested.equals(verified);
	}

	private static Connection enabledHost;
    private record Transfer(ConnectScreen screen, String destination, long started) {}
    private static Transfer pendingTransfer;
    private static String destination;

    // Only a vanilla P1 transfer may move the existing seat selection. A new
    // guest still needs an explicit Options press and all normal join checks.
    public static void transferring(Connection old, ClientboundTransferPacket packet) {
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread() || old != enabledHost || !(mc.gui.screen() instanceof ConnectScreen screen)) return;
        String host = packet.host();
        if (host.contains(":") && !host.startsWith("[")) host = "[" + host + "]";
        pendingTransfer = new Transfer(screen, host + ":" + packet.port(), System.nanoTime());
        System.out.println("MCVR_COUCH P1 transfer pending");
    }

	public static String key(int seat) {
		if (seat < 1 || seat > 3) throw new IllegalArgumentException("Invalid guest slot");
		return "mcvr.online.guest." + seat;
	}

	// The launcher rechecks both account sessions on every explicit Options press.
	public static void checkHost(Minecraft mc) {
		if (enabledHost == null) return;
        Transfer move = pendingTransfer;
        if (move != null) {
            Connection next = ((ConnectScreenAccessor)(Object)move.screen()).couchcraft$connection();
            var listener = mc.getConnection();
            if (System.nanoTime() - move.started() < 60_000_000_000L) {
                if (next != null && next.isConnected() && listener != null && listener.getConnection() == next) {
                    enabledHost = next;
                    destination = move.destination();
                    pendingTransfer = null;
                    System.out.println("MCVR_COUCH P1 transfer complete; Options to rejoin");
                    return;
                }
                if (mc.gui.screen() == move.screen() || (next != null && next.isConnected() && listener == null
                        && mc.gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen)) return;
            }
            pendingTransfer = null;
        }
		if (enabledHost.isConnected() && (mc.getConnection() == null || mc.getConnection().getConnection() == enabledHost)) return;
		enabledHost = null;
		destination = null;
		for (int seat = 1; seat <= 3; seat++) System.clearProperty(key(seat));
		try {
			Class.forName("ProsperoLauncher", false, ClassLoader.getSystemClassLoader())
				.getMethod("finishCouchUser").invoke(null);
		} catch (ReflectiveOperationException ignored) {}
	}

	public static CompletableFuture<OnlineGuest> prepare(Minecraft mc, Connection host, int seat) throws Exception {
		var target = mc.getCurrentServer();
		if (target == null || target.isRealm() || !(host.getRemoteAddress() instanceof InetSocketAddress address)
				|| address.isUnresolved() || !mc.allowsMultiplayer()) throw new IllegalStateException();
		var server = new ServerData(target.name, destination == null ? target.ip : destination, ServerData.Type.OTHER);
		var hostId = mc.getUser().getProfileId();
		if (enabledHost != null && enabledHost != host) throw new IllegalStateException();
		enabledHost = host;
		String requested = System.getProperty(key(seat));
		User user = (User)Class.forName("ProsperoLauncher", false, ClassLoader.getSystemClassLoader())
			.getMethod("takeCouchUser", int.class).invoke(null, seat);
		if (user == null || !user.getName().equals(requested)) {
			System.clearProperty(key(seat));
			throw new IllegalStateException();
		}
		return CompletableFuture.supplyAsync(() -> {
			try {
				var services = MinecraftServicesDiscoveryService.create(mc.getProxy());
				var api = services.createUserApiService(user.getAccessToken());
				var properties = api.fetchProperties();
				var profile = mc.services().sessionService().fetchProfile(user.getProfileId(), true);
				if (profile == null || !user.getName().equals(profile.profile().name())
						|| !allowed(properties.flag(UserApiService.UserFlag.SERVERS_ALLOWED),
						properties.bannedScopes().containsKey("MULTIPLAYER"),
						profile.actions().contains(ProfileActionType.FORCED_NAME_CHANGE),
						hostId, user.getProfileId(), profile.profile().id())) throw new SecurityException();
				Connection connection = Connection.connectToServer(address, EventLoopGroupHolder.remote(false), null);
				try {
					return new OnlineGuest(mc, user, services, api, properties, profile, server, connection);
				} catch (Throwable failure) {
					connection.disconnect(Component.literal("Guest setup failed"));
					throw failure;
				}
			} catch (Exception failure) {
				throw new CompletionException(failure);
			}
		});
	}

	private OnlineGuest(Minecraft mc, User user, MinecraftServicesDiscoveryService services, UserApiService api,
			UserApiService.UserProperties properties, ProfileResult profile, ServerData server, Connection connection) {
		this.user = user;
		this.properties = properties;
		this.profile = profile;
		this.server = server;
		this.connection = connection;
		keys = ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath());
		reports = ReportingContext.create(ReportEnvironment.thirdParty(server.ip), api);
		var friends = services.createFriendsService(user.getAccessToken());
		updates = new RemoteFriendListUpdateHandler(friends, mc);
		social = new PlayerSocialManager(mc, api, friends, updates);
		telemetry = new ClientTelemetryManager(mc, UserApiService.OFFLINE, user);
	}

	public void login(Minecraft mc) {
		social.startOnlineMode();
		var address = ServerAddress.parseString(server.ip);
		var listener = new ClientHandshakePacketListenerImpl(connection, mc, server, null, false, null,
			status -> {}, new LevelLoadTracker(), null);
		((Login)(Object)listener).couchcraft$bind(this);
		connection.initiateServerboundPlayConnection(address.getHost(), address.getPort(), listener);
		connection.send(new ServerboundHelloPacket(user.getName(), user.getProfileId()));
		((MinecraftAccessor)mc).couchcraft$setPendingConnection(connection);
	}

	public void close() {
		if (connection.isConnected()) connection.disconnect(Component.literal("Guest left"));
		social.stopOnlineMode();
		updates.close();
		telemetry.close();
	}
}
