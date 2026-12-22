package dev.couchcraft.input;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;

/** Poll once per frame. No pad events are consumed by this optional PS5 bridge. */
public final class ConsolePads {
	private static final float[] samples = new float[40];
	private static Method poll, checkpoint;
	private static int mask;
	static {
		try {
			var startup = Class.forName("ClientStartup25", false, ClassLoader.getSystemClassLoader());
			checkpoint = startup.getMethod("checkpoint", String.class);
			poll = startup.getMethod("psvr2", int.class, float[].class, ByteBuffer.class, ByteBuffer.class, ByteBuffer.class);
		} catch (ReflectiveOperationException ignored) {}
	}

	public static void note(String text) {
		if (checkpoint == null) return;
		try {
			checkpoint.invoke(null, "MCVR_COUCH " + text);
		} catch (ReflectiveOperationException ignored) { checkpoint = null; }
	}

	static void update() {
		if (poll == null) return;
		int result = 0;
		try {
			result = (int)poll.invoke(null, 45, samples, null, null, null);
		} catch (ReflectiveOperationException ignored) { poll = null; }
		if (result < 0) { poll = null; result = 0; }
		if (mask != result) note("padMask=" + result);
		mask = result;
	}

	static boolean connected(int id) { return (mask & (1 << (id - 1))) != 0; }
	static int value(int id, int index) { return connected(id) ? (int)samples[10 * (id - 1) + index] : 0; }
}
