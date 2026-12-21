package dev.couchcraft.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.couchcraft.CouchConfig;
import dev.couchcraft.context.Couch;
import dev.couchcraft.context.PlayerContext;
import dev.couchcraft.context.VirtualWindow;
import dev.couchcraft.gui.CursorHint;
import net.minecraft.client.gui.components.AbstractWidget;
import dev.couchcraft.mixin.access.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;
import com.mojang.logging.LogUtils;

/**
 * Turns one player's controller into vanilla input, every frame, while that player's context is live.
 * In the world it drives key bindings, analog look and the hotbar; in menus it drives a virtual cursor.
 */
public final class PadController {
	private static final int MOUSE_LEFT = 1;
	private static final int MOUSE_RIGHT = 3;
	private static final int SHIFT_MODIFIER = 1;
	private static final int SDLK_ESCAPE = 27;
	private static final long LEAVE_HOLD_NANOS = 1_200_000_000L;

	private final PlayerContext context;
	public final SearchKeyboard keyboard = new SearchKeyboard();
	/** Which world bindings this controller is currently holding down, so releases always match presses. */
	private final boolean[] holding = new boolean[Binding.values().length];
	private long lastFrameNanos = Util.getNanos();
	private long leaveComboSince = -1L;
	private @Nullable Screen cursorScreen;
	private int cursorWidth, cursorHeight;
	private boolean reportedMove, reportedClick;
	private double cursorX;
	private double cursorY;
	private double scrollAccumulator;
	private int heldMenuButton = -1;
	private int lastHurtTime;
	/** Frames left to wait for a {@link CursorHint} target to get its position (list rows are placed when drawn). */
	private int hintFramesLeft;
	private long lastPadActivityNanos;
	private boolean crouch;
	private boolean openChatKeyboard;
	private int focusHotbar = -1;
	private boolean hotbarMenu;
	private long lastUseReport;

	public boolean crouching() { return crouch; }

	public PadController(final PlayerContext context) {
		this.context = context;
	}

	/** Gameplay key bindings driven by face buttons, sticks and triggers. */
	private enum Binding {
		JUMP(Gamepad.A),
		DROP(Gamepad.B),
		PICK(Gamepad.X),
		INVENTORY(Gamepad.Y),
		ATTACK(Gamepad.RT),
		USE(Gamepad.LT),
		SPRINT(Gamepad.L3),
		PLAYER_LIST(Gamepad.BACK),
		PERSPECTIVE(Gamepad.DPAD_UP),
		SWAP_HANDS(Gamepad.DPAD_DOWN);

		final int button;

		Binding(final int button) {
			this.button = button;
		}

		KeyMapping mapping(final Options options) {
			return switch (this) {
				case JUMP -> options.keyJump;
				case DROP -> options.keyDrop;
				case PICK -> options.keyPickItem;
				case INVENTORY -> options.keyInventory;
				case ATTACK -> options.keyAttack;
				case USE -> options.keyUse;
				case SPRINT -> options.keySprint;
				case PLAYER_LIST -> options.keyPlayerList;
				case PERSPECTIVE -> options.keyTogglePerspective;
				case SWAP_HANDS -> options.keySwapOffhand;
			};
		}
	}

	private final LavaCountdown lava = new LavaCountdown();
	private @Nullable LocalPlayer lavaHost;
	private @Nullable Gamepad lavaPad;

	private java.util.concurrent.@Nullable CompletableFuture<Match> lobby;
	enum Match {
		NONE("", ""), LAVA("Lava Rises", "trigger setup set 20"), INFECTION("Infection", "trigger setup set 100");
		final String title, command;
		Match(String title, String command) { this.title = title; this.command = command; }
		static Match detect(boolean lava, boolean infection) {
			if (lava == infection) return NONE;
			return lava ? LAVA : INFECTION;
		}
	}

	private void displayCountdown(String number) {
		for (var seat : Couch.contexts()) {
			var hud = seat.gui.hud;
			if (number.isEmpty()) {
				hud.clearTitles();
				hud.resetTitleTimes();
			} else {
				hud.setTimes(0, 22, 0);
				hud.setSubtitle(net.minecraft.network.chat.Component.literal(lobby.getNow(Match.NONE).title + "  ·  P1 Circle to cancel"));
				hud.setTitle(net.minecraft.network.chat.Component.literal(number));
			}
		}
	}

	private void resetLava() {
		if (lava.counting()) displayCountdown("");
		lobby = null;
		lava.reset();
		lavaHost = null;
		lavaPad = null;
	}

	// Only the integrated server owns the lobby scoreboard. Never wait on it from the render thread.
	private void lavaInput(Minecraft minecraft, Gamepad pad, LocalPlayer player) {
		if (!context.primary) return;
		var server = minecraft.getSingleplayerServer();
		if (server == null) return;
		if (!lava.counting() && pad.pressed(Gamepad.DPAD_RIGHT)) {
			lavaHost = player;
			lavaPad = pad;
			lobby = server.submit(() -> {
				var functions = server.getFunctions();
				Match game = Match.detect(functions.get(net.minecraft.resources.Identifier.parse("lavarising:start")).isPresent(),
					functions.get(net.minecraft.resources.Identifier.parse("infection:start")).isPresent());
				if (game == Match.NONE) return Match.NONE;
				var board = server.getScoreboard();
				var objective = board.getObjective("internal");
				if (objective == null) return Match.NONE;
				var period = board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly("period"), objective);
				return period != null && period.value() == -1 ? game : Match.NONE;
			});
		}
		if (lobby == null) return;
		if (!lava.counting() && (!pad.held(Gamepad.DPAD_RIGHT) || lobby.isCompletedExceptionally())) {
			resetLava();
			return;
		}
		Match match = lobby.getNow(Match.NONE);
		var event = lava.frame(pad, Util.getNanos(), match != Match.NONE);
		switch (event) {
			case THREE, TWO, ONE -> displayCountdown(event == LavaCountdown.Event.THREE ? "3" :
				event == LavaCountdown.Event.TWO ? "2" : "1");
			case CANCEL, START -> {
				displayCountdown("");
				if (event == LavaCountdown.Event.START) {
					// The pack's normal trigger still enforces the lobby, player-count and team rules.
					player.connection.sendCommand(match.command);
					ConsolePads.note(match.title + " lobby start requested");
				} else {
					for (var seat : Couch.contexts()) seat.gui.hud.setTitle(net.minecraft.network.chat.Component.literal("Cancelled"));
					ConsolePads.note(match.title + " lobby countdown cancelled");
				}
				resetLava();
			}
			default -> {}
		}
	}

	public void frame(final Minecraft minecraft) {
		long now = Util.getNanos();
		float dt = Math.clamp((now - this.lastFrameNanos) / 1.0E9F, 0.0F, 0.1F);
		this.lastFrameNanos = now;
		Gamepad pad = this.context.pad;
		if (lobby != null && (pad != lavaPad || minecraft.player != lavaHost || minecraft.gui.screen() != null
				|| minecraft.getSingleplayerServer() == null)) resetLava();
		if (pad == null || minecraft.player == null) crouch = false;
		if (pad == null) {
			this.keyboard.reset();
			this.releaseWorldBindings(minecraft.options);
			return;
		}

		if (pad.isActive()) {
			this.lastPadActivityNanos = now;
		}

		if (!this.context.primary && this.checkLeaveCombo(pad, now)) {
			return;
		}

		Screen screen = minecraft.gui.screen();
		if (screen != this.cursorScreen) this.keyboard.reset();
		if (screen != null || minecraft.player == null) {
			this.releaseWorldBindings(minecraft.options);
			if (screen != null) {
				this.menuFrame(minecraft, pad, screen, dt);
			}
		} else {
			this.heldMenuButton = -1;
			this.cursorScreen = null;
			this.worldFrame(minecraft, pad, minecraft.player, dt);
		}

		this.rumbleOnDamage(minecraft.player, pad);
	}

	private boolean checkLeaveCombo(final Gamepad pad, final long now) {
		if (pad.held(Gamepad.BACK) && pad.held(Gamepad.START)) {
			if (this.leaveComboSince < 0L) {
				this.leaveComboSince = now;
			} else if (now - this.leaveComboSince > LEAVE_HOLD_NANOS) {
				this.leaveComboSince = -1L;
				pad.consumeAll();
				pad.rumble(0.6F, 0.2F, 250);
				Couch.requestRemove(this.context);
				return true;
			}
		} else {
			this.leaveComboSince = -1L;
		}

		return false;
	}

	// ---------------------------------------------------------------- in the world

	private void worldFrame(final Minecraft minecraft, final Gamepad pad, final LocalPlayer player, final float dt) {
		lavaInput(minecraft, pad, player);
		Options options = minecraft.options;
		if (pad.pressed(Gamepad.DPAD_LEFT)) {
			minecraft.gui.openChatScreen(net.minecraft.client.gui.components.ChatComponent.ChatMethod.MESSAGE);
			openChatKeyboard = minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen;
			pad.consumeAll();
			return;
		}

		Inventory inventory = player.getInventory();
		boolean remote = !minecraft.hasSingleplayerServer();
		boolean spectatorItems = remote && player.isSpectator() && hasHotbarItem(inventory)
			&& !minecraft.gui.hud.getSpectatorGui().isMenuActive();
		if (pad.pressed(Gamepad.LB) || pad.pressed(Gamepad.RB)) {
			int step = pad.pressed(Gamepad.RB) ? 1 : -1;
			if (player.isSpectator() && !spectatorItems) {
				spectatorScroll(minecraft.gui.hud.getSpectatorGui(), step);
			} else {
				inventory.setSelectedSlot(Math.floorMod(inventory.getSelectedSlot() + step, Inventory.getSelectionSize()));
			}
		}
		if (remote && (pad.pressed(Gamepad.LT) || pad.pressed(Gamepad.RT)) && Util.getNanos() - lastUseReport > 2_000_000_000L) {
			lastUseReport = Util.getNanos();
			ConsolePads.note("P" + (context.slot + 1) + " trigger=" + (pad.pressed(Gamepad.LT) ? "use" : "attack")
				+ " spectator=" + player.isSpectator() + " hotbar=" + inventory.getSelectedSlot());
		}
		// Spectator mode ignores normal item use. Let the player confirm a real inventory click.
		if (remote && (pad.pressed(Gamepad.DPAD_RIGHT) || spectatorItems && pad.pressed(Gamepad.LT))
				&& player.containerMenu == player.inventoryMenu && !player.isCreative()) {
			minecraft.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player));
			focusHotbar = inventory.getSelectedSlot();
			pad.consumeAll();
			return;
		}

		for (Binding binding : Binding.values()) {
			KeyMapping mapping = binding.mapping(options);
			if (pad.pressed(binding.button)) {
				mapping.setDown(true);
				KeyMappingAccessor access = (KeyMappingAccessor)mapping;
				access.couchcraft$setClickCount(access.couchcraft$clickCount() + 1);
				this.holding[binding.ordinal()] = true;
			} else if (this.holding[binding.ordinal()] && pad.held(binding.button)) {
				// A physical key-up or focus refresh can clear a still-held controller action.
				if (binding != Binding.SPRINT && !mapping.isDown()) mapping.setDown(true);
			} else if (this.holding[binding.ordinal()] && !pad.held(binding.button)) {
				mapping.setDown(false);
				this.holding[binding.ordinal()] = false;
			}
		}

		// A separate latch survives keyboard state refreshes and screen changes.
		crouch = PadMath.crouch(crouch, CouchConfig.get().toggleCrouch, pad.pressed(Gamepad.R3), pad.held(Gamepad.R3));

		if (pad.pressed(Gamepad.START)) {
			minecraft.pauseGame(false);
			return;
		}

		this.look(player, pad, dt);
	}

	// Vanilla drops its menu when it fades. Open it before delivering a bumper step.
	static void spectatorScroll(net.minecraft.client.gui.components.spectator.SpectatorGui gui, int step) {
		boolean closed = !gui.isMenuActive();
		if (closed) gui.onHotbarActionKeyPressed();
		// A newly opened menu starts at -1. Select the first enabled action with either bumper.
		if (gui.isMenuActive()) gui.onMouseScrolled(closed ? 1 : step);
	}

	private static boolean hasHotbarItem(Inventory inventory) {
		for (int i = 0; i < Inventory.getSelectionSize(); i++) if (!inventory.getItem(i).isEmpty()) return true;
		return false;
	}

	private void look(final LocalPlayer player, final Gamepad pad, final float dt) {
		CouchConfig config = CouchConfig.get();
		float x = PadMath.curve(pad.rightX(), config.stickDeadzone);
		float y = PadMath.curve(pad.rightY(), config.stickDeadzone);
		if (config.touchpadMouse && (pad.touchDX != 0 || pad.touchDY != 0)) {
			float sensitivity = player.isScoping() ? 0.08f : 0.42f;
			player.turn(pad.touchDX * sensitivity, pad.touchDY * sensitivity * (config.invertLookY ? -1 : 1));
		}
		if (x == 0.0F && y == 0.0F) {
			return;
		}

		float scale = player.isScoping() ? 0.2F : 1.0F;
		double yawDegrees = x * config.lookSpeedYaw * dt * scale;
		double pitchDegrees = y * config.lookSpeedPitch * dt * scale * (config.invertLookY ? -1.0F : 1.0F);
		// Entity.turn works in mouse units of 0.15 degrees.
		player.turn(yawDegrees / 0.15, pitchDegrees / 0.15);
	}

	private void releaseWorldBindings(final Options options) {
		for (Binding binding : Binding.values()) {
			if (this.holding[binding.ordinal()]) {
				binding.mapping(options).setDown(false);
				this.holding[binding.ordinal()] = false;
			}
		}
	}

	// ---------------------------------------------------------------- in menus

	private void menuFrame(final Minecraft minecraft, final Gamepad pad, final Screen screen, final float dt) {
		Window window = minecraft.getWindow();
		VirtualWindow.Frame frame = VirtualWindow.active();
		double originX = frame == null ? 0.0 : frame.screenX();
		double originY = frame == null ? 0.0 : frame.screenY();
		int screenWidth = window.getScreenWidth();
		int screenHeight = window.getScreenHeight();
		double screenPerGui = (double)screenWidth / Math.max(1, window.getGuiScaledWidth());

		if (screenWidth <= 0 || screenHeight <= 0) return;
		if (this.cursorScreen != screen || cursorWidth != screenWidth || cursorHeight != screenHeight) {
			this.cursorScreen = screen;
			cursorWidth = screenWidth;
			cursorHeight = screenHeight;
			this.hintFramesLeft = screen instanceof CursorHint ? 20 : 0;
			this.cursorX = screenWidth / 2.0;
			this.cursorY = screenHeight / 2.0;
			hotbarMenu = false;
			if (focusHotbar >= 0 && screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen inventory) {
				hotbarMenu = true;
				var bounds = (dev.couchcraft.mixin.access.ContainerAccess)inventory;
				var slot = inventory.getMenu().getSlot(36 + focusHotbar);
				this.cursorX = (bounds.couchcraft$left() + slot.x + 8) * screenPerGui;
				this.cursorY = (bounds.couchcraft$top() + slot.y + 8) * screenHeight / (double)window.getGuiScaledHeight();
			}
			focusHotbar = -1;
			this.moveCursor(minecraft, originX, originY, 0.0, 0.0);
			LogUtils.getLogger().info("[Couchcraft] P{} menu {} {}x{}", context.slot + 1,
				screen.getClass().getSimpleName(), screenWidth, screenHeight);
		}

		boolean chatRequest = openChatKeyboard;
		openChatKeyboard = false;
		if (keyboard.handle(screen, pad, dt, context.slot, chatRequest, heldMenuButton >= 0, cursorGuiX(window), cursorGuiY(window))) return;

		if (this.hintFramesLeft > 0) {
			this.hintFramesLeft--;
			AbstractWidget target = ((CursorHint)screen).couchcraft$cursorTarget();
			boolean usingPad = !this.context.primary || Util.getNanos() - this.lastPadActivityNanos < 600_000_000L;
			if (target == null || !usingPad) {
				this.hintFramesLeft = 0;
			} else if (target.getWidth() > 0 && (target.getX() != 0 || target.getY() != 0)) {
				this.hintFramesLeft = 0;
				double oldX = this.cursorX;
				double oldY = this.cursorY;
				this.cursorX = (target.getX() + target.getWidth() / 2.0) * screenPerGui;
				this.cursorY = (target.getY() + target.getHeight() / 2.0) * screenPerGui;
				this.moveCursor(minecraft, originX, originY, this.cursorX - oldX, this.cursorY - oldY);
			}
		}

		CouchConfig config = CouchConfig.get();
		float sx = PadMath.curve(pad.leftX(), config.stickDeadzone);
		float sy = PadMath.curve(pad.leftY(), config.stickDeadzone);
		double dx = sx * config.cursorSpeed * screenPerGui * dt;
		double dy = sy * config.cursorSpeed * screenPerGui * dt;
		if (config.touchpadMouse) {
			dx += pad.touchDX * 0.26 * screenPerGui;
			dy += pad.touchDY * 0.26 * screenPerGui;
		}
		double slot = 18.0 * screenPerGui;
		if (pad.pressed(Gamepad.DPAD_LEFT)) {
			dx -= slot;
		}

		if (pad.pressed(Gamepad.DPAD_RIGHT)) {
			dx += slot;
		}

		if (pad.pressed(Gamepad.DPAD_UP)) {
			dy -= slot;
		}

		if (pad.pressed(Gamepad.DPAD_DOWN)) {
			dy += slot;
		}

		if (dx != 0.0 || dy != 0.0) {
			if (!reportedMove) {
				reportedMove = true;
				LogUtils.getLogger().info("[Couchcraft] P{} menu movement", context.slot + 1);
			}
			double oldX = this.cursorX;
			double oldY = this.cursorY;
			this.cursorX = Math.clamp(this.cursorX + dx, 0.0, screenWidth - 1);
			this.cursorY = Math.clamp(this.cursorY + dy, 0.0, screenHeight - 1);
			this.moveCursor(minecraft, originX, originY, this.cursorX - oldX, this.cursorY - oldY);
		}

		long handle = window.handle();
		if ((config.touchpadMouse && !pad.held(Gamepad.START)) || heldMenuButton == Gamepad.BACK) {
			this.mirrorButton(minecraft, pad, handle, Gamepad.BACK, MOUSE_LEFT, 0);
		}
		if (hotbarMenu) this.mirrorButton(minecraft, pad, handle, Gamepad.LT, MOUSE_LEFT, 0);
		this.mirrorButton(minecraft, pad, handle, Gamepad.A, MOUSE_LEFT, 0);
		this.mirrorButton(minecraft, pad, handle, Gamepad.X, MOUSE_LEFT, SHIFT_MODIFIER);
		this.mirrorButton(minecraft, pad, handle, Gamepad.Y, MOUSE_RIGHT, 0);

		float scroll = PadMath.curve(pad.rightY(), config.stickDeadzone);
		this.scrollAccumulator += -scroll * dt * 14.0;
		while (Math.abs(this.scrollAccumulator) >= 1.0) {
			double step = Math.signum(this.scrollAccumulator);
			this.scrollAccumulator -= step;
			minecraft.mouseHandler.onScroll(handle, 0.0, step);
		}

		if (pad.pressed(Gamepad.B) || pad.pressed(Gamepad.START) && screen instanceof PauseScreen) {
			screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, SDLK_ESCAPE, 0));
		}
	}

	private void moveCursor(final Minecraft minecraft, final double originX, final double originY, final double dx, final double dy) {
		Window window = minecraft.getWindow();
		// PS5 has no desktop pointer. The host mouse handler uses window coordinates,
		// while each guest handler accepts coordinates relative to its own viewport.
		minecraft.mouseHandler.onMove(window.handle(),
			cursorPosition(this.cursorX, originX, context.primary),
			cursorPosition(this.cursorY, originY, context.primary), dx, dy);
	}

	public static double cursorPosition(double local, double origin, boolean primary) {
		return primary ? local + origin : local;
	}

	/** Mirrors a pad button onto a mouse button, so dragging items and holding buttons behave like a real mouse. */
	private void mirrorButton(final Minecraft minecraft, final Gamepad pad, final long handle, final int padButton, final int mouseButton, final int modifiers) {
		if (pad.pressed(padButton) && this.heldMenuButton < 0) {
			if (!reportedClick) {
				reportedClick = true;
				LogUtils.getLogger().info("[Couchcraft] P{} menu click", context.slot + 1);
			}
			this.heldMenuButton = padButton;
			minecraft.mouseHandler.onButton(handle, new MouseButtonInfo(mouseButton, modifiers), 1);
		} else if (this.heldMenuButton == padButton && !pad.held(padButton)) {
			this.heldMenuButton = -1;
			minecraft.mouseHandler.onButton(handle, new MouseButtonInfo(mouseButton, modifiers), 0);
		}
	}

	// ---------------------------------------------------------------- feel

	private void rumbleOnDamage(final @Nullable LocalPlayer player, final Gamepad pad) {
		if (player == null || !CouchConfig.get().rumble) {
			this.lastHurtTime = 0;
			return;
		}

		if (player.hurtTime > this.lastHurtTime) {
			pad.rumble(0.45F, 0.75F, 180);
		}

		this.lastHurtTime = player.hurtTime;
	}

	/** Cursor position in GUI pixels, for drawing either player's cursor. */
	public double cursorGuiX(final Window window) {
		return this.cursorX * window.getGuiScaledWidth() / Math.max(1, window.getScreenWidth());
	}

	public double cursorGuiY(final Window window) {
		return this.cursorY * window.getGuiScaledHeight() / Math.max(1, window.getScreenHeight());
	}

	public boolean hasCursor() {
		return this.cursorScreen != null;
	}
}
