package dev.couchcraft.context;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import dev.couchcraft.CouchConfig;
import dev.couchcraft.dev.DevHarness;
import dev.couchcraft.gui.CouchScreen;
import dev.couchcraft.gui.ProfileSelectScreen;
import dev.couchcraft.profile.Profile;
import dev.couchcraft.profile.Profiles;
import net.minecraft.client.server.IntegratedServer;
import dev.couchcraft.input.Gamepad;
import dev.couchcraft.input.ConsolePads;
import dev.couchcraft.input.Gamepads;
import dev.couchcraft.net.GuestConnector;
import dev.couchcraft.net.OnlineGuest;
import java.util.concurrent.CompletableFuture;
import dev.couchcraft.render.Compositor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Owns every couch player and decides whose state is live on the {@link Minecraft} singleton.
 * <p>
 * The resting state, outside of any {@link #enter} scope, is always the primary player with no virtual window,
 * which is exactly vanilla. Everything Couchcraft does happens inside short, nested scopes.
 */
public final class Couch {
	public static final int MAX_PLAYERS = 4;
	private static final Logger LOGGER = LogUtils.getLogger();

	private static final List<PlayerContext> CONTEXTS = new ArrayList<>();
	private static final Map<Connection, PlayerContext> BY_CONNECTION = Collections.synchronizedMap(new IdentityHashMap<>());
	private static final Set<Connection> GUEST_CONNECTIONS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
	/** Lower-case names of guests that are, or may still be, logged in. Read from the server thread. */
	private static final Map<String, UUID> GUEST_IDS = new ConcurrentHashMap<>();
	private static final List<PlayerContext> PENDING_REMOVALS = new ArrayList<>();

	private static @Nullable PlayerContext current;
    // Audio workers cannot use the mutable render context while the guest loads.
    private static volatile @Nullable LocalPlayer primaryVoice;
    public static @Nullable LocalPlayer voicePlayer() { return primaryVoice; }
	private static boolean layoutDirty = true;
	private static int lastWidth = -1;
	private static int lastHeight = -1;
	private static int lastGuiScaleOption = -1;

	private Couch() {
	}

	// ---------------------------------------------------------------- lifecycle

	public static boolean ready() {
		return !CONTEXTS.isEmpty();
	}

	// The launcher's detailed frame sampler expires long before the default lava phase.
	// Keep one aggregate per five seconds, and never block rendering on the server.
	private static long sampleStart, lastFrame, longestFrame;
	private static int frameCount;
	private static final java.util.concurrent.atomic.AtomicBoolean samplePending = new java.util.concurrent.atomic.AtomicBoolean();

	private static void sampleLocalMatch(Minecraft minecraft) {
		var server = minecraft.getSingleplayerServer();
		if (server == null || minecraft.level == null || minecraft.isPaused()) {
			sampleStart = 0;
			return;
		}
		long now = System.nanoTime();
		if (sampleStart == 0) {
			lastFrame = sampleStart = now;
			longestFrame = frameCount = 0;
			return;
		}
		longestFrame = Math.max(longestFrame, now - lastFrame);
		lastFrame = now;
		frameCount++;
		long elapsed = now - sampleStart;
		if (elapsed < 5_000_000_000L) return;
		long fps = frameCount * 1_000_000_000L / elapsed;
		long worst = longestFrame / 1_000_000;
		sampleStart = now;
		longestFrame = frameCount = 0;
		if (((MinigameCatalog.Access)server).mcvr$manhunt()) {
			Runtime heap = Runtime.getRuntime();
			LOGGER.info("[Couchcraft] Manhunt seats={} distance={} fps={} maxFrameMs={} tick={} usedMiB={} committedMiB={} maxMiB={}",
				CONTEXTS.size(), minecraft.options.getEffectiveRenderDistance(), fps, worst, server.getTickCount(),
				(heap.totalMemory()-heap.freeMemory())>>20, heap.totalMemory()>>20, heap.maxMemory()>>20);
			return;
		}
		if (!samplePending.compareAndSet(false, true)) return;
		server.submit(() -> {
			if (server.getFunctions().get(net.minecraft.resources.Identifier.parse("lavarising:start")).isEmpty()) return;
			var board = server.getScoreboard();
			var internal = board.getObjective("internal");
			if (internal == null) return;
			var period = board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly("period"), internal);
			if (period == null || period.value() != 2) return;
			var height = board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly("riser_height"), internal);
			var tile = board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly("#tile"), internal);
			long max = 0;
			int late = 0;
			for (long ns : server.getTickTimesNanos()) {
				max = Math.max(max, ns);
				if (ns > 50_000_000L) late++;
			}
			LOGGER.info("[Couchcraft] Lava y={} tile={} fps={} maxFrameMs={} avgTickMs={} maxTickMs={} ticksOver50ms={} {}",
				height == null ? "?" : height.value(), tile == null ? "original" : tile.value(), fps, worst,
				server.getAverageTickTimeNanos() / 1_000_000, max / 1_000_000, late, ((LavaFront.Access) server.overworld()).mcvr$front().sample());
		}).whenComplete((result, failure) -> samplePending.set(false));
	}

	/** Called at the top of every frame, in the resting state. */
	public static void frameStart(final Minecraft minecraft) {
		if (!ready()) {
			if (!minecraft.isGameLoadFinished()) {
				return;
			}

			PlayerContext primary = PlayerContext.primary(minecraft);
			CONTEXTS.add(primary);
			current = primary;
			Hybrid.initialize();
			ConsolePads.note("sodium " + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("sodium")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("off"));
			LOGGER.info("[Couchcraft] Ready. Press Options on a guest controller in a singleplayer world to join.");
		}

		sampleLocalMatch(minecraft);
		if (Hybrid.refresh()) {
			layoutDirty = true;
			LOGGER.info("[Couchcraft] Switching to {} with {} players",
				Hybrid.usingHeadset() ? "headset + TV" : "TV", CONTEXTS.size());
		}
		if (!PENDING_REMOVALS.isEmpty()) {
			for (PlayerContext context : List.copyOf(PENDING_REMOVALS)) {
				removeGuestNow(minecraft, context);
			}

			PENDING_REMOVALS.clear();
		}

		processPendingConnections(minecraft);
		DevHarness.frame(minecraft);
		Gamepads.poll();
		OnlineGuest.checkHost(minecraft);
		finishOnline(minecraft);
		handleControllerJoins(minecraft);
		processLocalQueue(minecraft);
		if (!Hybrid.usingHeadset()) {
			handleKeyboardShortcuts(minecraft);
			handleAutoGuests(minecraft);
		}
		updateLayout(minecraft);

		for (PlayerContext context : List.copyOf(CONTEXTS)) {
			if (!context.removed) {
				try (Scope ignored = enter(context)) {
					context.sampleNetwork(minecraft);
					context.controller.frame(minecraft);
				}
			}
		}
	}

	private static void handleControllerJoins(final Minecraft minecraft) {
		for (PlayerContext context : CONTEXTS) {
			if (context.pad != null && !context.pad.isConnected()) {
				if (!context.primary && context.connection == null && context.gui.screen() instanceof ProfileSelectScreen)
					requestRemove(context);
				LOGGER.info("[Couchcraft] Controller for {} disconnected", context.name);
				context.pad.release();
				context.pad = null;
			}
		}

		if (Hybrid.usingHeadset() && primary().pad != null) {
			primary().pad.release();
			primary().pad = null;
		}

		// The PS5 SDL driver exposes console user slots as IDs 1 through 4, even after reconnect.
		for (Gamepad pad : Gamepads.connected()) {
			if (pad.isActive()) minecraft.getFramerateLimitTracker().onInputReceived();
			if (pad.owner() != null) continue;
			if (Hybrid.usingHeadset()) {
				// The Sense pair belongs to P1. Assign the TV seats in join order.
				if (pad.pressed(Gamepad.START)) {
					PlayerContext returning = null;
					for (PlayerContext player : CONTEXTS) {
						if (!player.primary && player.pad == null && pad.deviceKey().equals(player.lastDevice)) {
							returning = player;
							break;
						}
					}
					if (returning != null) attachPad(returning, pad);
					else if (canAddGuest(minecraft) && minecraft.level != null && minecraft.player != null) {
						ConsolePads.note("hybrid TV join");
						queueLocal(pad, null);
					}
				}
				continue;
			}
			int seat = Gamepads.seat(Gamepads.number(pad));
			if (seat == 0) {
				if (primary().pad == null) attachPad(primary(), pad);
			} else if (seat > 0) {
				PlayerContext guest = padlessGuest(seat);
				if (guest != null) {
					attachPad(guest, pad);
				} else if (pad.pressed(Gamepad.START) && onlineAvailable(minecraft, seat)) {
					queueOnline(minecraft, pad, seat);
				} else if (pad.pressed(Gamepad.START) && minecraft.level != null && minecraft.player != null
						&& canAddGuest(minecraft)) {
					queueLocal(pad, null);
				}
			}
		}
	}

	private record Request(Connection host, Gamepad pad, int seat) {
		boolean valid(Minecraft mc) {
			return host.isConnected() && mc.getConnection() != null && mc.getConnection().getConnection() == host
				&& pad.isConnected() && pad.owner() == null && Gamepads.seat(Gamepads.number(pad)) == seat;
		}
	}
	private record Attempt(Request request, CompletableFuture<OnlineGuest> result) {}
	private static Attempt pendingOnline;
	/** One outstanding request per guest controller, in arrival order. Render thread only. */
	static final class JoinQueue<T> {
		private final java.util.LinkedHashMap<Integer,T> requests = new java.util.LinkedHashMap<>();
		boolean offer(int seat, T request) {
			return seat > 0 && seat < MAX_PLAYERS && requests.putIfAbsent(seat, request) == null;
		}
		boolean contains(int seat) { return requests.containsKey(seat); }
		T next() {
			var entry = requests.pollFirstEntry();
			return entry == null ? null : entry.getValue();
		}
		void clear() { requests.clear(); }
	}
	private static final JoinQueue<Request> waiting = new JoinQueue<>();

	private static boolean onlineAvailable(Minecraft mc, int seat) {
		if (Hybrid.usingHeadset() || seat < 1 || seat >= MAX_PLAYERS || mc.hasSingleplayerServer() || mc.level == null
				|| mc.player == null || mc.getConnection() == null || mc.getCurrentServer() == null
				|| mc.getCurrentServer().isRealm() || System.getProperty(OnlineGuest.key(seat)) == null) return false;
		if (pendingOnline != null && pendingOnline.request.seat == seat) return false;
		if (waiting.contains(seat)) return false;
		for (PlayerContext player : CONTEXTS) if (player.slot == seat) return false;
		return true;
	}

	public static String onlineHint(Minecraft mc) {
		StringBuilder seats = new StringBuilder();
		for (Gamepad pad : Gamepads.connected()) {
			int seat = Gamepads.seat(Gamepads.number(pad));
			if (pad.owner() == null && onlineAvailable(mc, seat)) {
				if (!seats.isEmpty()) seats.append(", ");
				seats.append("P").append(seat + 1);
			}
		}
		return seats.isEmpty() ? "" : seats + ": Options to join";
	}

	private static void queueOnline(Minecraft mc, Gamepad pad, int seat) {
		if (!waiting.offer(seat, new Request(mc.getConnection().getConnection(), pad, seat))) return;
		mc.player.sendOverlayMessage(Component.literal("P" + (seat + 1) + " joining as " + System.getProperty(OnlineGuest.key(seat))));
	}

	private static void onlineFailure(Minecraft mc, int seat, Throwable failure) {
		String who = "P" + (seat + 1);
		dev.couchcraft.input.ConsolePads.note(who + " online failed " + failure.getClass().getSimpleName());
		if (mc.player != null) mc.player.sendSystemMessage(Component.literal(System.getProperty(OnlineGuest.key(seat)) == null
			? who + " sign-in expired. Enable this guest again in the launcher."
			: who + " could not join. Check multiplayer access and press Options to retry."));
	}

	// Accept simultaneous Options presses, but only start one profile lookup and socket at a time.
	private static void finishOnline(Minecraft mc) {
		if (pendingOnline == null) {
			Request next = waiting.next();
			if (next == null || !next.valid(mc) || !onlineAvailable(mc, next.seat)) return;
			try {
				pendingOnline = new Attempt(next, OnlineGuest.prepare(mc, next.host, next.seat));
			} catch (Exception failure) {
				onlineFailure(mc, next.seat, failure);
			}
			return;
		}
		var attempt = pendingOnline;
		if (!attempt.result.isDone()) return;
		pendingOnline = null;
		int seat = attempt.request.seat;
		OnlineGuest online = null;
		PlayerContext guest = null;
		try {
			online = attempt.result.join();
			Gamepad pad = attempt.request.pad;
			if (!attempt.request.valid(mc) || !online.connection.isConnected()) throw new IllegalStateException();
			for (PlayerContext active : CONTEXTS) {
				if (active.slot == seat || active.profileId.equals(online.user.getProfileId())) throw new IllegalStateException();
			}
			guest = createGuest(mc, pad, true);
			if (guest == null) throw new IllegalStateException();
			guest.online = online;
			guest.name = online.user.getName();
			guest.profileId = online.user.getProfileId();
			guest.connection = online.connection;
			BY_CONNECTION.put(guest.connection, guest);
			GUEST_CONNECTIONS.add(guest.connection);
			attachPad(guest, pad);
			try (Scope ignored = enter(guest)) {
				guest.gui.setScreen(new GenericMessageScreen(Component.literal("Joining as " + guest.name)));
				online.login(mc);
			}
			dev.couchcraft.input.ConsolePads.note("P" + (seat + 1) + " online login started");
		} catch (RuntimeException failure) {
			if (guest != null) requestRemove(guest);
			else if (online != null) online.close();
			onlineFailure(mc, seat, failure.getCause() == null ? failure : failure.getCause());
		}
	}

	private static int autoGuestsRemaining = Integer.getInteger("couchcraft.autoGuests", 0);

	/** Development aid: {@code -Dcouchcraft.autoGuests=N} adds N guests once the host has spawned. */
	private static void handleAutoGuests(final Minecraft minecraft) {
		if (autoGuestsRemaining > 0 && localQueue.isEmpty() && delay.ready() && minecraft.player != null && minecraft.gui.screen() == null && canAddGuest(minecraft)) {
			autoGuestsRemaining--;
			Profile free = Profiles.firstFree();
			requestAddGuest(null, free != null ? free : Profiles.create(Profiles.suggestName()));
		}
	}

	private static final boolean[] SHORTCUT_WAS_DOWN = new boolean[4];

	/**
	 * Ctrl+Shift+J adds a player (they can pick up a controller later with START), Ctrl+Shift+K removes the last one,
	 * Ctrl+Shift+L flips the two-player layout between stacked and side by side, Ctrl+Shift+C opens the controller
	 * settings (players, controllers, vibrate-to-identify).
	 */
	private static void handleKeyboardShortcuts(final Minecraft minecraft) {
		boolean modifiers = minecraft.isWindowActive()
			&& InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
			&& InputConstants.isKeyDown(InputConstants.KEY_LSHIFT);
		int[] keys = {InputConstants.KEY_J, InputConstants.KEY_K, InputConstants.KEY_L, InputConstants.KEY_C};
		for (int i = 0; i < keys.length; i++) {
			boolean down = modifiers && InputConstants.isKeyDown(keys[i]);
			boolean pressed = down && !SHORTCUT_WAS_DOWN[i];
			SHORTCUT_WAS_DOWN[i] = down;
			if (!pressed) {
				continue;
			}

			switch (i) {
				case 0 -> {
					// Add a player from the keyboard: P1 picks the profile for them.
					Screen open = minecraft.gui.screen();
					minecraft.gui.setScreen(new ProfileSelectScreen(open, null, null, profile -> {
						minecraft.gui.setScreen(open);
						requestAddGuest(null, profile);
					}, () -> minecraft.gui.setScreen(open)));
				}
				case 1 -> {
					PlayerContext last = CONTEXTS.getLast();
					if (!last.primary) {
						requestRemove(last);
					}
				}
				case 3 -> {
					Screen open = minecraft.gui.screen();
					if (open instanceof CouchScreen couchScreen) {
						couchScreen.onClose();
					} else {
						minecraft.gui.setScreen(new CouchScreen(open));
					}
				}
				default -> {
					CouchConfig config = CouchConfig.get();
					config.twoPlayerLayout = (config.twoPlayerLayout() == Layouts.TwoPlayer.STACKED ? Layouts.TwoPlayer.SIDE_BY_SIDE : Layouts.TwoPlayer.STACKED).name();
					CouchConfig.save();
					markLayoutDirty();
				}
			}
		}
	}

	private static @Nullable PlayerContext padlessGuest(int seat) {
		for (PlayerContext context : CONTEXTS) {
			if (context.slot == seat && context.pad == null) {
				return context;
			}
		}

		return null;
	}

	public static void attachPad(final PlayerContext context, final Gamepad pad) {
		if (context.pad != null) {
			context.pad.release();
		}

		context.pad = pad;
		context.lastDevice = pad.deviceKey();
		pad.claim(context);
		pad.consumeAll();
		context.badgeSince = System.currentTimeMillis();
		LOGGER.info("[Couchcraft] P{} bound to DualSense slot {}", context.slot + 1, Gamepads.number(pad));
	}

	/**
	 * Gives {@code pad} to {@code context}, or takes its controller away when {@code pad} is null. If another player
	 * holds that pad, the two players swap: the other player gets {@code context}'s previous controller (or none).
	 */
	public static void assignPad(final PlayerContext context, final @Nullable Gamepad pad) {
		Gamepad previous = context.pad;
		if (pad == previous) {
			return;
		}

		PlayerContext otherOwner = pad == null ? null : pad.owner();
		if (previous != null) {
			previous.release();
			context.pad = null;
		}

		if (otherOwner != null && otherOwner != context) {
			otherOwner.pad = null;
			pad.release();
			if (previous != null) {
				attachPad(otherOwner, previous);
			}
		}

		if (pad != null) {
			attachPad(context, pad);
		} else {
			LOGGER.info("[Couchcraft] {} no longer uses a controller", context.name);
		}
	}

	// ---------------------------------------------------------------- scopes

	public static PlayerContext primary() {
		return CONTEXTS.getFirst();
	}

	public static @Nullable PlayerContext current() {
		return current;
	}

	/** True while a guest's state is live on the singleton. */
	public static boolean isGuestActive() {
		return current != null && !current.primary;
	}

	public static boolean isSplit() {
		return CONTEXTS.size() > 1;
	}

	public static List<PlayerContext> contexts() {
		return Collections.unmodifiableList(CONTEXTS);
	}

	/** Makes {@code context} live on the singleton (and its viewport the window) until the scope closes. Nestable. */
	public static Scope enter(final PlayerContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		PlayerContext previous = current;
		VirtualWindow.Frame previousFrame = VirtualWindow.active();
		if (previous != context) {
			if (previous != null) {
				if (previous.primary) primaryVoice = minecraft.player;
				previous.saveFrom(minecraft);
			}

			Hybrid.select(!context.primary);
			try {
				context.loadInto(minecraft);
				current = context;
				if (context.primary) primaryVoice = null;
			} catch (RuntimeException | Error failure) {
				if (previous != null && previous.primary) primaryVoice = null;
				Hybrid.select(previous != null && !previous.primary);
				throw failure;
			}
		}

		VirtualWindow.set(isSplit() ? context.frame : null);
		return new Scope(previous, previousFrame);
	}

	public static Scope enterPrimary() {
		return enter(primary());
	}

	public static final class Scope implements AutoCloseable {
		private final @Nullable PlayerContext previous;
		private final VirtualWindow.@Nullable Frame previousFrame;

		private Scope(final @Nullable PlayerContext previous, final VirtualWindow.@Nullable Frame previousFrame) {
			this.previous = previous;
			this.previousFrame = previousFrame;
		}

		@Override
		public void close() {
			Minecraft minecraft = Minecraft.getInstance();
			if (this.previous != null && current != this.previous) {
				try {
					if (current.primary) primaryVoice = minecraft.player;
					current.saveFrom(minecraft);
				} finally {
					Hybrid.select(!this.previous.primary);
				}
				this.previous.loadInto(minecraft);
				current = this.previous;
				if (this.previous.primary) primaryVoice = null;
			}

			VirtualWindow.set(this.previousFrame);
		}
	}

	/** Runs {@code action} once per player, each inside their own scope. Without guests it just runs it. */
	public static void forEachPlayer(final Runnable action) {
		if (!isSplit()) {
			action.run();
			return;
		}

		for (PlayerContext context : List.copyOf(CONTEXTS)) {
			if (!context.removed) {
				try (Scope ignored = enter(context)) {
					action.run();
				}
			}
		}
	}

	/** Runs {@code action} for every guest, each inside their own scope. */
	public static void forEachGuest(final Runnable action) {
		for (PlayerContext context : List.copyOf(CONTEXTS)) {
			if (!context.primary && !context.removed) {
				try (Scope ignored = enter(context)) {
					action.run();
				}
			}
		}
	}

	/** Runs {@code action} as the primary player, inside its viewport when split. */
	public static void asPrimary(final Runnable action) {
		if (!isSplit()) {
			action.run();
			return;
		}

		try (Scope ignored = enterPrimary()) {
			action.run();
		}
	}

	public static boolean allPausing() {
		for (PlayerContext context : CONTEXTS) {
			if (!context.gui.isPausing()) {
				return false;
			}
		}

		return true;
	}

	// ---------------------------------------------------------------- layout

	public static void markLayoutDirty() {
		layoutDirty = true;
	}

	private static void updateLayout(final Minecraft minecraft) {
		if (Hybrid.usingHeadset()) {
			if (!layoutDirty) return;
			layoutDirty = false;
			primary().frame = null;
			if (isSplit()) {
				var layout = Hybrid.layout(minecraft, CONTEXTS.size() - 1);
				for (int i = 1; i < CONTEXTS.size(); i++) {
					var guest = CONTEXTS.get(i);
					guest.viewport = layout.views().get(i - 1);
					guest.frame = layout.frame(minecraft, i - 1);
					try (Scope ignored = enter(guest)) {
						var screen = guest.gui.screen();
						if (screen != null) screen.resize(guest.frame.guiScaledWidth(), guest.frame.guiScaledHeight());
						guest.mouseHandler.setIgnoreFirstMove();
					}
				}
				Hybrid.apply(layout);
			}
			return;
		}
		var window = minecraft.getWindow();
		int width = window.getWidth();
		int height = window.getHeight();
		int guiScaleOption = minecraft.options.guiScale().get();
		if (!layoutDirty && width == lastWidth && height == lastHeight && guiScaleOption == lastGuiScaleOption) {
			return;
		}

		boolean wasSplit = lastWidth >= 0 && CONTEXTS.stream().anyMatch(c -> c.frame != null);
		layoutDirty = false;
		lastWidth = width;
		lastHeight = height;
		lastGuiScaleOption = guiScaleOption;
		if (width <= 0 || height <= 0) {
			return;
		}

		if (!isSplit()) {
			primary().viewport = new Viewport(0, 0, width, height);
			primary().frame = null;
			if (wasSplit) {
				// Back to one player: let vanilla re-measure the real window and the primary's screen.
				minecraft.resizeGui();
			}

			return;
		}

		double screenPerPixelX = (double)window.getScreenWidth() / width;
		double screenPerPixelY = (double)window.getScreenHeight() / height;
		List<Viewport> viewports = Layouts.compute(CONTEXTS.size(), width, height, CouchConfig.get().twoPlayerLayout());

		for (int i = 0; i < CONTEXTS.size(); i++) {
			PlayerContext context = CONTEXTS.get(i);
			Viewport viewport = viewports.get(i);
			int scale = VirtualWindow.Frame.calculateScale(viewport.width(), viewport.height(), guiScaleOption, minecraft.isEnforceUnicode());
			context.viewport = viewport;
			context.frame = VirtualWindow.Frame.of(viewport, screenPerPixelX, screenPerPixelY, scale);
		}

		for (PlayerContext context : CONTEXTS) {
			try (Scope ignored = enter(context)) {
				Screen screen = context.gui.screen();
				if (screen != null) {
					screen.resize(context.frame.guiScaledWidth(), context.frame.guiScaledHeight());
				}

				context.mouseHandler.setIgnoreFirstMove();
			}
		}
	}

	// ---------------------------------------------------------------- guests

	public static boolean canAddGuest(final Minecraft minecraft) {
		return ready() && CONTEXTS.size() < MAX_PLAYERS && minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null;
	}

	static int guestSlot(int controller) {
		return (Hybrid.usingHeadset() || controller == 0) ? freeSlot() : Gamepads.seat(controller);
	}

	private static int freeSlot() {
		for (int slot = 1; slot < MAX_PLAYERS; slot++) {
			final int s = slot;
			if (CONTEXTS.stream().noneMatch(c -> c.slot == s)) {
				return slot;
			}
		}

		return -1;
	}

	/** A free pad pressed START: the new player gets their viewport straight away and picks who they are there. */
	public static @Nullable PlayerContext beginJoin(final Minecraft minecraft, final Gamepad pad) {
		PlayerContext guest = createGuest(minecraft, pad);
		if (guest == null) {
			return null;
		}

		attachPad(guest, pad);
		String deviceKey = pad.deviceKey();
		try (Scope ignored = enter(guest)) {
			guest.gui.setScreen(new ProfileSelectScreen(null, guest, deviceKey, profile -> requestConnect(guest, profile), () -> requestRemove(guest)));
		}

		LOGGER.info("[Couchcraft] Player {} is choosing a profile", guest.slot + 1);
		return guest;
	}

	/** Adds a guest who plays as {@code profile} once the local world is ready. Safe to call from any screen. */
	public static void requestAddGuest(final @Nullable Gamepad pad, final Profile profile) {
		queueLocal(pad, profile);
	}

	/** Adds a guest with the first free profile (or a new one). For shortcuts and development tools. */
	public static @Nullable PlayerContext addGuestWithFreeProfile(final Minecraft minecraft, final @Nullable Gamepad pad) {
		Profile profile = Profiles.firstFree();
		return addGuest(minecraft, pad, profile != null ? profile : Profiles.create(Profiles.suggestName()));
	}

	public static @Nullable PlayerContext addGuest(final Minecraft minecraft, final @Nullable Gamepad pad, final Profile profile) {
		if (Profiles.inUse(profile)) {
			LOGGER.warn("[Couchcraft] Profile {} is already playing", profile.name());
			return null;
		}

		PlayerContext guest = createGuest(minecraft, pad);
		if (guest == null) {
			return null;
		}

		if (pad != null) {
			attachPad(guest, pad);
		}

		connectGuest(minecraft, guest, profile);
		return guest;
	}

	/** Logs a waiting guest in as {@code profile} at the start of the next frame. */
	public static void requestConnect(final PlayerContext guest, final Profile profile) {
		PENDING_CONNECTS.put(guest, profile);
	}

	private record PendingJoin(@Nullable Gamepad pad, @Nullable Profile profile) {}
	private static final java.util.ArrayDeque<PendingJoin> localQueue = new java.util.ArrayDeque<>();
	private static final JoinDelay delay = new JoinDelay();
	private static int lastNotice = -1;
	private static final SystemToast.SystemToastId JOIN_NOTICE = new SystemToast.SystemToastId(1800L);

	private static void queueLocal(@Nullable Gamepad pad, @Nullable Profile profile) {
		if (CONTEXTS.size() + localQueue.size() >= MAX_PLAYERS) return;
		for (var request : localQueue) {
			if (pad != null && request.pad() == pad || profile != null && profile.equals(request.profile())) return;
		}
		localQueue.addLast(new PendingJoin(pad, profile));
		LOGGER.info("[Couchcraft] Local join queued, waiting={}", localQueue.size());
		lastNotice = -1;
	}

	private static void processLocalQueue(Minecraft mc) {
		if (!canAddGuest(mc)) {
			localQueue.clear();
			delay.reset();
			return;
		}
		localQueue.removeIf(request -> {
			Gamepad pad = request.pad();
			return pad != null && (!pad.isConnected() || pad.owner() != null || pad.pressed(Gamepad.B));
		});
		boolean loaded = mc.level != null && mc.player != null;
		for (PlayerContext context : CONTEXTS) {
			if (context.player() == null || context.gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen
					|| context.gui.screen() instanceof GenericMessageScreen) loaded = false;
		}
		int seconds = delay.update(System.nanoTime(), loaded, mc.isPaused());
		if (localQueue.isEmpty() || mc.player == null) {
			if (lastNotice != -1) SystemToast.forceHide(mc.gui.toastManager(), JOIN_NOTICE);
			lastNotice = -1;
			return;
		}
		if (seconds != 0 || mc.isPaused()) {
			if (lastNotice != seconds) {
				lastNotice = seconds;
				String status = seconds < 0 ? "Waiting for player to load" : "Next player in " + seconds + "s";
				SystemToast.addOrUpdate(mc.gui.toastManager(), JOIN_NOTICE,
					Component.literal("Couch Co-op · " + localQueue.size() + " queued"), Component.literal(status));
			}
			return;
		}
		PendingJoin next = localQueue.removeFirst();
		SystemToast.forceHide(mc.gui.toastManager(), JOIN_NOTICE);
		lastNotice = -1;
		PlayerContext guest = next.profile() == null ? beginJoin(mc, next.pad()) : addGuest(mc, next.pad(), next.profile());
		if (guest != null) {
			delay.reset();
			LOGGER.info("[Couchcraft] Admitted P{} after local join delay, waiting={}", guest.slot + 1, localQueue.size());
		}
	}

	private static final Map<PlayerContext, Profile> PENDING_CONNECTS = Collections.synchronizedMap(new IdentityHashMap<>());

	private static void processPendingConnections(final Minecraft minecraft) {
		if (!PENDING_CONNECTS.isEmpty()) {
			Map<PlayerContext, Profile> connects = new IdentityHashMap<>(PENDING_CONNECTS);
			PENDING_CONNECTS.clear();
			connects.forEach((guest, profile) -> {
				if (!guest.removed && guest.connection == null) {
					connectGuest(minecraft, guest, profile);
				}
			});
		}

	}

	/** Creates a guest's viewport and engines, without logging in yet. Must run in the resting state. */
	private static @Nullable PlayerContext createGuest(final Minecraft minecraft, final @Nullable Gamepad pad) {
		return createGuest(minecraft, pad, false);
	}

	private static boolean shaderPackSelected() {
		if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("vitrail")) return false;
		try {
			var choice = Class.forName("dev.vitrail.render.PackChoice");
			return Boolean.FALSE.equals(choice.getMethod("noPackWanted").invoke(null));
		} catch (ReflectiveOperationException | LinkageError unavailable) {
			LOGGER.warn("[Couchcraft] Could not check Vitrail pack state", unavailable);
			return false;
		}
	}

	private static @Nullable PlayerContext createGuest(Minecraft minecraft, @Nullable Gamepad pad, boolean remote) {
		boolean allowed = remote ? ready() && CONTEXTS.size() < MAX_PLAYERS && !minecraft.hasSingleplayerServer()
			&& minecraft.level != null && minecraft.player != null : canAddGuest(minecraft);
		if (!allowed || current != primary()) {
			return null;
		}

		// Vitrail 0.13 shares shader targets across the headset and TV. Switching
		// dimensions every pass can crash Sodium's fluid mesh writer during join.
		if (Hybrid.usingHeadset() && shaderPackSelected()) {
			SystemToast.addOrUpdate(minecraft.gui.toastManager(), JOIN_NOTICE,
				Component.literal("VR + TV co-op"), Component.literal("Turn shaders off, then join again"));
			LOGGER.warn("[Couchcraft] Guest join paused while a Vitrail pack is selected in VR");
			return null;
		}

		// A late P2 must not claim a disconnected P3's viewport or identity.
		int slot = guestSlot(pad == null ? 0 : Gamepads.number(pad));
		if (slot <= 0 || CONTEXTS.stream().anyMatch(c -> c.slot == slot)) {
			return null;
		}

		String placeholder = "Player" + (slot + 1);
		UUID placeholderId = UUIDUtil.createOfflinePlayerUUID(placeholder);

		// Insert in slot order, then lay out so the new player's engines are created at their final size.
		int index = 0;
		while (index < CONTEXTS.size() && CONTEXTS.get(index).slot < slot) {
			index++;
		}

		Viewport viewport;
		VirtualWindow.Frame frame;
		if (Hybrid.usingHeadset()) {
			var layout = Hybrid.layout(minecraft, CONTEXTS.size());
			viewport = layout.views().get(index - 1);
			frame = layout.frame(minecraft, index - 1);
			Hybrid.select(true);
		} else {
			List<Viewport> viewports = Layouts.compute(CONTEXTS.size() + 1, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), CouchConfig.get().twoPlayerLayout());
			viewport = viewports.get(index);
			var window = minecraft.getWindow();
			int scale = VirtualWindow.Frame.calculateScale(viewport.width(), viewport.height(), minecraft.options.guiScale().get(), minecraft.isEnforceUnicode());
			frame = VirtualWindow.Frame.of(
				viewport, (double)window.getScreenWidth() / window.getWidth(), (double)window.getScreenHeight() / window.getHeight(), scale
			);
		}
		PlayerContext guest;
		VirtualWindow.Frame previous = VirtualWindow.active();
		VirtualWindow.set(frame);
		try {
			guest = PlayerContext.guest(minecraft, slot, placeholder, placeholderId);
		} finally {
			VirtualWindow.set(previous);
			Hybrid.select(false);
		}

		guest.viewport = viewport;
		guest.frame = frame;
		CONTEXTS.add(index, guest);
		layoutDirty = true;
		updateLayout(minecraft);
		return guest;
	}

	/** Logs {@code guest} into the world as {@code profile}: the server saves them under the profile's fixed ID. */
	private static void connectGuest(final Minecraft minecraft, final PlayerContext guest, final Profile profile) {
		IntegratedServer server = minecraft.getSingleplayerServer();
		if (server == null || Profiles.inUse(profile)) {
			requestRemove(guest);
			return;
		}

		// Never log in over someone already on the server (a LAN friend with the same name would be kicked).
		if (server.getPlayerList().getPlayerByName(profile.name()) != null) {
			LOGGER.warn("[Couchcraft] {} is already on this server; pick another profile", profile.name());
			requestRemove(guest);
			return;
		}

		guest.profile = profile;
		guest.name = profile.name();
		guest.profileId = profile.id();
		guest.badgeSince = System.currentTimeMillis();
		GUEST_IDS.put(guest.name.toLowerCase(Locale.ROOT), guest.profileId);
		Profiles.markPlayed(profile, guest.pad != null ? guest.pad.deviceKey() : null);
		try (Scope ignored = enter(guest)) {
			guest.gui.setScreen(new GenericMessageScreen(Component.translatableWithFallback("couchcraft.joining", "%s is joining…", guest.name)));
		}

		Connection connection = GuestConnector.connect(minecraft, guest);
		guest.connection = connection;
		BY_CONNECTION.put(connection, guest);
		GUEST_CONNECTIONS.add(connection);
		LOGGER.info("[Couchcraft] {} joined as player {}", guest.name, guest.slot + 1);
	}

	/** Schedules a guest to leave once the local world is ready. Safe to call from inside any scope. */
	public static void requestRemove(final PlayerContext context) {
		if (!context.primary && !PENDING_REMOVALS.contains(context)) {
			PENDING_REMOVALS.add(context);
		}
	}

	public static void clearLocalQueue() {
		localQueue.clear();
		PENDING_CONNECTS.clear();
		delay.reset();
		lastNotice = -1;
	}

	public static void cancelOnlineJoin(final Minecraft minecraft) {
		waiting.clear();
		if (pendingOnline != null) {
			pendingOnline.result.thenAccept(online -> minecraft.execute(online::close));
			pendingOnline = null;
		}
	}

	public static void removeAllGuests(final Minecraft minecraft) {
		cancelOnlineJoin(minecraft);
		clearLocalQueue();
		dev.couchcraft.skin.CouchSkins.reset();
		for (PlayerContext context : List.copyOf(CONTEXTS)) {
			if (!context.primary) {
				removeGuestNow(minecraft, context);
			}
		}

		PENDING_REMOVALS.clear();
	}

	private static void removeGuestNow(final Minecraft minecraft, final PlayerContext context) {
		if (context.removed || context.primary) {
			return;
		}

		if (current == context) {
			// Never tear down the live context; it will be handled when the scope unwinds.
			requestRemove(context);
			return;
		}

		LOGGER.info("[Couchcraft] {} left", context.name);
		try (Scope ignored = enter(context)) {
			if (context.connection != null && context.connection.isConnected()) {
				context.connection.disconnect(Component.translatableWithFallback("couchcraft.left", "Left the couch"));
			}

			context.levelExtractor.setLevel(null);
			context.particleEngine.setLevel(null);
			context.gameRenderer.setLevel(null);
			context.gameRenderer.resetData();
			minecraft.player = null;
			minecraft.level = null;
			minecraft.gameMode = null;
			minecraft.hitResult = null;
			minecraft.crosshairPickEntity = null;
		}

		context.removed = true;
		if (context.connection != null) {
			BY_CONNECTION.remove(context.connection);
		}

		CONTEXTS.remove(context);
		dev.couchcraft.skin.CouchSkins.forget(context.profileId);
		if (context.online != null) {
			context.online.close();
		} else if (context.connection != null) {
			GUEST_IDS.remove(context.name.toLowerCase(Locale.ROOT));
		}
		if (context.pad != null) {
			context.pad.release();
			context.pad = null;
		}

		Hybrid.select(true);
		try {
			context.destroy();
		} finally {
			Hybrid.select(false);
		}
		layoutDirty = true;
		updateLayout(minecraft);
		if (!isSplit()) {
			Compositor.release();
		}
	}

	// ---------------------------------------------------------------- lookups

	public static @Nullable PlayerContext byConnection(final @Nullable Connection connection) {
		return connection == null ? null : BY_CONNECTION.get(connection);
	}

	/** True for any connection that ever belonged to a guest, including ones that already left. */
	public static boolean isGuestConnection(final @Nullable Connection connection) {
		return connection != null && GUEST_CONNECTIONS.contains(connection);
	}

	public static boolean isGuestName(final String name) {
		return GUEST_IDS.containsKey(name.toLowerCase(Locale.ROOT));
	}

	/** The fixed save ID of the guest logging in as {@code name}. Read on the server thread. */
	public static @Nullable UUID guestId(final String name) {
		return GUEST_IDS.get(name.toLowerCase(Locale.ROOT));
	}

	/** Called when a resource reload finishes, so guests' private renderers pick up the new resources. */
	public static void onResourcesReloaded(final Minecraft minecraft) {
		for (PlayerContext context : CONTEXTS) {
			context.reloadResources(minecraft);
		}
	}
}
