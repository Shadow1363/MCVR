package dev.couchcraft.context;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.couchcraft.input.ConsolePads;
import dev.couchcraft.CouchConfig;
import dev.couchcraft.render.Compositor;
import java.util.List;
import dev.couchcraft.mixin.access.MinecraftAccessor;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;

/** Only the TV guests share the compositor after stereo submission. */
public final class Hybrid {
	public static final boolean ENABLED = Boolean.getBoolean("mcvr.hybrid");
	private static BooleanSupplier running = () -> false;
	private static Consumer<Boolean> switchView;
	private static boolean firstFrame;
	// A guest temporarily masks Vivecraft state. Choose one layout at the host frame boundary.
	private static boolean headset;

	public static boolean usingHeadset() {
		return headset;
	}

	static boolean refresh() {
		boolean next = active();
		if (next == headset) return false;
		headset = next;
		tv = null;
		return true;
	}
	private static Layout tv;

	private Hybrid() {}

	static void initialize() {
		if (!ENABLED) return;
		try {
			Class<?> bridge = Class.forName("org.vivecraft.client_vr.provider.psvr2.HybridTV");
			BiFunction<DeltaTracker,Boolean,GpuTextureView> draw = Hybrid::draw;
			Consumer<Consumer<Boolean>> install = callback -> switchView = callback;
			running = (BooleanSupplier)bridge.getMethod("bind", BiFunction.class, Consumer.class).invoke(null, draw, install);
			ConsolePads.note("hybrid ready");
		} catch (ReflectiveOperationException | LinkageError failure) {
			ConsolePads.note("hybrid bridge unavailable " + failure.getClass().getSimpleName());
		}
	}

	public static boolean active() {
		return ENABLED && switchView != null && running.getAsBoolean();
	}

	static void select(boolean guest) {
		if (ENABLED && switchView != null) switchView.accept(guest);
	}

	record Layout(int width, int height, double sx, double sy, List<Viewport> views) {
		VirtualWindow.Frame frame(Minecraft mc, int index) {
			var v = views.get(index);
			int scale = VirtualWindow.Frame.calculateScale(v.width(), v.height(), mc.options.guiScale().get(), mc.isEnforceUnicode());
			return VirtualWindow.Frame.of(v, sx, sy, scale);
		}
	}

	static Layout layout(Minecraft mc, int guests) {
		select(true);
		try {
			var window = mc.getWindow();
			int w = Math.max(1, window.getWidth()), h = Math.max(1, window.getHeight());
			return new Layout(w, h, (double)Math.max(1, window.getScreenWidth()) / w,
				(double)Math.max(1, window.getScreenHeight()) / h,
				Layouts.compute(guests, w, h, CouchConfig.get().twoPlayerLayout()));
		} finally {
			select(false);
		}
	}

	static void apply(Layout layout) {
		tv = layout;
		firstFrame = true;
		if (layout.views.size() == 1) Compositor.release();
	}

	private static GpuTextureView draw(DeltaTracker delta, boolean advance) {
		if (!headset || !active() || tv == null || !Couch.isSplit()) return null;
		var players = Couch.contexts();
		var guests = players.subList(1, players.size());
		var mc = Minecraft.getInstance();
		int limit = mc.gameRenderer.gameRenderState().framerateLimit;
		Couch.forEachGuest(() -> {
			mc.gui.update();
			if (advance && mc.level != null) mc.level.update();
			mc.gameRenderer.update(delta);
			if (mc.player != null) ((MinecraftAccessor)mc).couchcraft$pick(delta.getGameTimeDeltaPartialTick(false));
			mc.gameRenderer.gameRenderState().framerateLimit = limit;
			mc.gameRenderer.extract(delta, advance);
			mc.gameRenderer.render();
			if (firstFrame) {
				var target = mc.gameRenderer.mainRenderTarget();
				ConsolePads.note("hybrid TV P" + (Couch.current().slot + 1) + " " + target.width + "x" + target.height);
			}
		});
		firstFrame = false;
		if (guests.size() == 1) return guests.getFirst().gameRenderer.mainRenderTarget().getColorTextureView();
		Compositor.composite(guests, tv.width, tv.height);
		return Compositor.view();
	}
}
