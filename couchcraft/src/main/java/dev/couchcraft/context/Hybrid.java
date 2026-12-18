package dev.couchcraft.context;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.couchcraft.input.ConsolePads;
import dev.couchcraft.mixin.access.MinecraftAccessor;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;

/** The TV player uses a full-size, independent vanilla renderer after stereo submission. */
public final class Hybrid {
	public static final boolean ENABLED = Boolean.getBoolean("mcvr.hybrid");
	private static BooleanSupplier running = () -> false;
	private static Consumer<Boolean> switchView;
	private static boolean firstFrame;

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

	static VirtualWindow.Frame tvFrame(Minecraft mc) {
		select(true);
		try {
			var window = mc.getWindow();
			int w = Math.max(1, window.getWidth()), h = Math.max(1, window.getHeight());
			int scale = VirtualWindow.Frame.calculateScale(w, h, mc.options.guiScale().get(), mc.isEnforceUnicode());
			return VirtualWindow.Frame.of(new Viewport(0, 0, w, h),
				(double)Math.max(1, window.getScreenWidth()) / w,
				(double)Math.max(1, window.getScreenHeight()) / h, scale);
		} finally {
			select(false);
		}
	}

	private static GpuTextureView draw(DeltaTracker delta, boolean advance) {
		if (!active() || !Couch.isSplit()) return null;
		var guest = Couch.contexts().get(1);
		var mc = Minecraft.getInstance();
		int limit = mc.gameRenderer.gameRenderState().framerateLimit;
		try (var ignored = Couch.enter(guest)) {
			mc.gui.update();
			if (advance && mc.level != null) mc.level.update();
			mc.gameRenderer.update(delta);
			if (mc.player != null) ((MinecraftAccessor)mc).couchcraft$pick(delta.getGameTimeDeltaPartialTick(false));
			mc.gameRenderer.gameRenderState().framerateLimit = limit;
			mc.gameRenderer.extract(delta, advance);
			mc.gameRenderer.render();
			var target = mc.gameRenderer.mainRenderTarget();
			if (!firstFrame) {
				ConsolePads.note("hybrid TV frame " + target.width + "x" + target.height);
				firstFrame = true;
			}
			return target.getColorTextureView();
		}
	}
}
