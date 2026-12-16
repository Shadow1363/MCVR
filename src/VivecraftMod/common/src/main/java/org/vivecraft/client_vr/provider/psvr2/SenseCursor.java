package org.vivecraft.client_vr.provider.psvr2;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;
import org.vivecraft.client_vr.provider.InputSimulator;
import org.vivecraft.client_vr.settings.VRSettings;

/** Flat Minecraft screens only. In standing VR the pointer belongs to GuiHandler. */
public final class SenseCursor {
    private static final float[] state = new float[7];
    private static MethodHandle bridge;
    private static boolean disabled, visible, pressed, back, suspended;
    private static String previousHint;
    private static Object screen;
    private static long last;
    private static float x = .5f, y = .5f;
    private static int blocked, connected;

    private static int call(int op) throws Throwable {
        if (bridge == null) {
            Class<?> owner = Class.forName("ClientStartup25", false, ClassLoader.getSystemClassLoader());
            bridge = MethodHandles.publicLookup().findStatic(owner, "psvr2",
                MethodType.methodType(int.class, int.class, float[].class, ByteBuffer.class,
                    ByteBuffer.class, ByteBuffer.class));
        }
        ByteBuffer none = null;
        return (int) bridge.invokeExact(op, state, none, none, none);
    }

    private static void suspendPad(boolean on) {
        if (on == suspended) return;
        if (on) previousHint = SDLHints.SDL_GetHint("PS5_TEMPORARY_CONTROLS");
        SDLHints.SDL_SetHint("PS5_TEMPORARY_CONTROLS", on ? "0" : previousHint == null ? "1" : previousHint);
        suspended = on;
    }

    private static void release() {
        if (pressed) InputSimulator.releaseMouse(SDLMouse.SDL_BUTTON_LEFT);
        pressed = back = false;
    }

    private static void hide(boolean vr) throws Throwable {
        release();
        if (visible) {
            state[0] = 0;
            call(9);
        }
        visible = false;
        connected = 0;
        screen = null;
        last = 0;
        suspendPad(vr);
    }

    public static void tick(boolean vr, boolean standing) {
        if (disabled) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            Object current = mc.gui.screen();
            if (vr || current == null || !mc.isWindowActive()) {
                hide(vr && standing);
                return;
            }
            int mask = call(8);
            if (mask <= 0) {
                hide(false);
                return;
            }
            long now = System.nanoTime();
            int buttons = (int) state[2];
            if (screen != current || connected != mask) {
                release();
                blocked = buttons;
                screen = current;
                connected = mask;
                last = now;
            }
            blocked &= buttons;
            buttons &= ~blocked;
            float dt = Math.min(.05f, (now - last) * 1e-9f);
            last = now;
            float dx = state[0], dy = state[1];
            float r = (float) Math.hypot(dx, dy);
            float move = r > .2f ? (Math.min(r, 1f) - .2f) / (.8f * r) : 0;
            if (!visible && move == 0 && buttons == 0) return;
            suspendPad(true);
            visible = true;
            x = Math.clamp(x + dx * move * dt * .55f, 0f, 1f);
            y = Math.clamp(y + dy * move * dt * .92f, 0f, 1f);
            state[0] = 1; state[1] = x; state[2] = y;
            call(9);
            InputSimulator.setMousePos(x * (mc.getWindow().getScreenWidth() - 1),
                y * (mc.getWindow().getScreenHeight() - 1));
            boolean click = (buttons & 1) != 0;
            if (pressed != click) {
                pressed = click;
                if (click) InputSimulator.pressMouse(SDLMouse.SDL_BUTTON_LEFT);
                else InputSimulator.releaseMouse(SDLMouse.SDL_BUTTON_LEFT);
            }
            if ((buttons & 2) != 0 && !back && !click) {
                InputSimulator.pressKey(SDLScancode.SDL_SCANCODE_ESCAPE);
                InputSimulator.releaseKey(SDLScancode.SDL_SCANCODE_ESCAPE);
            }
            back = (buttons & 2) != 0;
        } catch (Throwable t) {
            disabled = true;
            release();
            suspendPad(false);
            VRSettings.LOGGER.error("PS VR2 flat menu input unavailable", t);
        }
    }
}
