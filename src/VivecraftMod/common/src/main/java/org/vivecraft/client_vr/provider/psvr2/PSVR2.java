package org.vivecraft.client_vr.provider.psvr2;
import java.lang.Math;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import org.vivecraft.client_vr.provider.ControllerType;
import org.vivecraft.client_vr.provider.openvr_lwjgl.VRInputAction;
import org.vivecraft.client_vr.gameplay.screenhandlers.GuiHandler;
import org.vivecraft.client_vr.gameplay.screenhandlers.KeyboardHandler;
import static org.vivecraft.client_vr.provider.psvr2.SenseHand.*;
import org.joml.*;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.VRState;
import org.vivecraft.client_vr.settings.VRSettings;
import org.vivecraft.client_vr.provider.VRRenderer;
import org.vivecraft.client_vr.provider.nullvr.NullVR;
import org.vivecraft.client_vr.provider.nullvr.NullVRStereoRenderer;
import org.vivecraft.client_vr.render.helpers.graphics.GraphicsHelper;
import org.vivecraft.client_vr.render.helpers.graphics.VulkanHelper;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;

/** Native PS VR2 poses and actions with Vivecraft RGBA eye targets. */
public final class PSVR2 extends NullVR {
    private final float[] optics = new float[7];
    private final float[] pose = new float[FRAME];
    private final SenseHand left = new SenseHand(0), right = new SenseHand(1);
    private final Matrix4fc component = new Matrix4f();
    private final Quaternionf orientation = new Quaternionf();
    private boolean reversed;
    private int context;
    private boolean senseActive;
    private final float[][] pulses = new float[2][2];
    private final long[] pulseAt = new long[2];
    private MethodHandle bridge;
    private StereoBuffers output;
    private boolean opened, lossless, activeFour;
    private boolean pendingCapture;
    private static MethodHandle questProbe;
    public static boolean questReady() {
        if (!quest()) return false;
        try {
            if (questProbe == null) {
                Class<?> startup = Class.forName("ClientStartup25", false, ClassLoader.getSystemClassLoader());
                questProbe = MethodHandles.publicLookup().findStatic(startup, "psvr2",
                    MethodType.methodType(int.class, int.class, float[].class, ByteBuffer.class,
                        ByteBuffer.class, ByteBuffer.class));
            }
            return (int) questProbe.invokeExact(47, (float[]) null, (ByteBuffer) null,
                (ByteBuffer) null, (ByteBuffer) null) == 1;
        } catch (Throwable error) {
            if (error instanceof Error fatal) throw fatal;
            throw new IllegalStateException("Quest connection check failed", error);
        }
    }

    public static boolean quest() { return Boolean.getBoolean("mcvr.quest"); }
    private int streamRate;
    private QuestControls touch = new QuestControls();

    public void menuPointer(Vector2f uv) {
        SenseHand hand = reversed ? left : right;
        touch.pointer(mc.gui.screen(), uv.x, uv.y, hand.x, hand.y, System.nanoTime());
        uv.set(touch.u, touch.v);
    }

    // The remote encoder timestamps the TV flip. Submit only after present().
    private void submitCapture() {
        if (!opened || !pendingCapture) return;
        pendingCapture = false;
        int status = call(2, pose);
        if (status < 0) { stop(status); return; }
        countFrame(System.nanoTime(), status);
    }

    public boolean uncappedGameplay() {
        return opened && headIsTracking && mc.level != null && mc.player != null &&
            mc.gui.screen() == null && mc.gui.overlay() == null && !mc.isPaused();
    }
    private long sampleStart;
    private int rendered, generated;
    private String fps = "", failure = "";
    private Object priorLevel;
    private double x, y, z;
    private float yaw;

    public String fpsLine() { return fps; }

    private boolean interpolate() {
        var player = mc.player;
        if (!lossless || player == null || mc.level == null || mc.gui.screen() != null ||
            mc.gui.overlay() != null || mc.isPaused() || !headIsTracking || context != 0) {
            priorLevel = null;
            return false;
        }
        boolean continuous = priorLevel == mc.level && player.distanceToSqr(x, y, z) < 4 &&
            Math.abs(Math.IEEEremainder(player.getYRot() - yaw, 360)) < 20;
        priorLevel = mc.level;
        x = player.getX();
        y = player.getY();
        z = player.getZ();
        yaw = player.getYRot();
        return continuous;
    }

    private void countFrame(long now, int status) {
        if (status == 2) {
            lossless = dh.vrSettings.psLossless = dh.vrSettings.psLossless4 = false;
            failure = " FG failed";
            dh.vrSettings.saveOptions();
        }
        if (sampleStart == 0) sampleStart = now;
        rendered++;
        if (status == 1 || status == 3) generated += status;
        if (now - sampleStart >= 1_000_000_000L) {
            double scale = 1e9 / (now - sampleStart);
            fps = Math.round(rendered * scale) + " render + " + Math.round(generated * scale) +
                " FG | " + Math.round((rendered + generated) * scale) + " submitted / " + (quest() ? streamRate : timings.rate()) + " Hz" + failure;
            sampleStart = now;
            rendered = generated = 0;
        }
    }
    private int slot = -1;
    private final FrameStats timings = new FrameStats();

    private long vrStart;
    private int lateEyes, guiEyes, guiWidth, lastGui = -1, guiFrames;
    public void recordShaderGui(boolean left, boolean visible, int width) {
        int bit = left ? 1 : 2;
        lateEyes |= bit;
        if (visible) guiEyes |= bit;
        guiWidth = width;
    }
    public int activeRate() { return opened ? timings.rate() : 0; }
    public boolean skipTV() {
        return !quest() && opened && timings.skipTV(dh.vrSettings.psSlowTV, headIsTracking && slot >= 0 && slot < 3);
    }
    public void recordAcquire(long ns) { timings.acquire(ns); }
    public void recordPresent(long ns) { timings.present(ns); if (quest()) submitCapture(); }
    public void recordLimit(long ns, int fps) { timings.limit(ns, fps); }
    public void startGpuTiming() {
        lateEyes = guiEyes = guiWidth = 0;
        vrStart = System.nanoTime();
        if (!quest() && opened && slot >= 0 && slot < 3) output.gpu.start(dh.vrSettings.psGpuTiming);
    }

    public void recordMirror(long ns) { timings.mirror(ns); }

    public final SenseEffects effects;
    private boolean effectsActive;

    public PSVR2(Minecraft mc, ClientDataHolderVR dh) {
        super(mc, dh);
        effects = new SenseEffects(mc, dh, this);
    }

    private int call(int op, float[] state) {
        ByteBuffer[] buffers = output.mapped;
        try {
            return (int) bridge.invokeExact(op, state, buffers[0], buffers[1], buffers[2]);
        } catch (Throwable error) {
            throw new IllegalStateException("MCVR PS VR2 bridge unavailable", error);
        }
    }

    @Override
    public boolean init() {
        if (VRSettings.standingOnly()) dh.vrSettings.seated = false;
        if (opened) return true;
        if (!(GraphicsHelper.INSTANCE instanceof VulkanHelper vk)) {
            initStatus = "PS VR2 requires Vulkan";
            return false;
        }
        try {
            Class<?> startup = Class.forName("ClientStartup25", false, ClassLoader.getSystemClassLoader());
            bridge = MethodHandles.publicLookup().findStatic(startup, "psvr2",
                MethodType.methodType(int.class, int.class, float[].class, ByteBuffer.class,
                    ByteBuffer.class, ByteBuffer.class));
        } catch (ReflectiveOperationException error) {
            initStatus = "Requires a PS VR2 build of MCVR";
            return false;
        }
        boolean try120 = !quest() && dh.vrSettings.psTry120;
        boolean native90 = !quest() && !try120 && dh.vrSettings.psNext90;
        boolean four = dh.vrSettings.psLossless4;
        boolean requestFG = try120 && (four || dh.vrSettings.psLossless);
        activeFour = lossless = false;
        priorLevel = null;
        sampleStart = rendered = generated = 0;
        fps = failure = "";
        if (try120) {
            // Leave safe defaults on disk until native initialization completes.
            dh.vrSettings.psNext90 = dh.vrSettings.psLossless = dh.vrSettings.psLossless4 = false;
            dh.vrSettings.psTry120 = false;
            dh.vrSettings.saveOptions();
        } else if (native90) {
            // Arm a safe restart while initializing. Restore the preference on success.
            dh.vrSettings.psNext90 = false;
            dh.vrSettings.saveOptions();
        }
        timings.mode(try120 ? 120 : native90 ? 90 : 60);
        output = new StereoBuffers(vk, quest() ? 1024 : dh.vrSettings.psEye.size);
        try {
            output.allocate();
        } catch (IllegalStateException failure) {
            output.close();
            output = null;
            initStatus = failure.getMessage() + ". Try PS VR2 eye size 1024.";
            return false;
        }
        int status = call(try120 ? 24 : native90 ? 22 : 0, optics);
        if ((try120 || native90) && status == -5) {
            // The failed output session has been shut down. Reopen at the known rate.
            timings.mode(60);
            status = call(0, optics);
        }
        if (status != 0) {
            if (quest()) {
                output.close();
                output = null;
                initStatus = status == -5 ? "Quest video startup failed. Check the VR log in MCVR Support."
                    : "Quest unavailable (" + status + "). Connect in Ghost VR Wireless and retry VR.";
                return false;
            }
            initStatus = "PS VR2 initialization failed (" + status + ")";
            if (status == -3 || status == -5) {
                int stage = (int) optics[0];
                String step = switch (stage) {
                    case 1 -> "initial user";
                    case 2 -> "Hmd2 load";
                    case 3 -> "Hmd2 functions";
                    case 4 -> "VrTracker2 load";
                    case 5 -> "VrTracker2 functions";
                    case 6 -> "Hmd2 initialize";
                    case 7 -> "field of view";
                    case 8 -> "headset open";
                    case 9 -> "tracker memory query";
                    case 10 -> "tracker memory";
                    case 11 -> "tracker initialize";
                    case 12 -> "headset registration";
                    case 13 -> "reprojection work memory";
                    case 14 -> "reprojection display memory";
                    case 15 -> "reprojection initialize";
                    case 16 -> "VR output port";
                    case 17 -> "eye buffer registration";
                    case 18 -> "VR worker unavailable. Restart and press L3 + R3 in launcher";
                    case 19 -> "headset VR mode";
                    case 20 -> "display configuration";
                    case 21 -> "headset scanout";
                    default -> "startup";
                };
                int code = ((int) optics[1] << 16) | (int) optics[2];
                initStatus += String.format(java.util.Locale.ROOT, " %s [S%d] 0x%08X FW %04X",
                    step, stage, code, (int) optics[3]);
                VRSettings.LOGGER.error("{}", initStatus);
            }
            return false;
        }
        touch = new QuestControls();
        opened = true;
        if (quest()) streamRate = call(39, optics);
        var device = vk.getVulkanDevice();
        if (device instanceof org.vivecraft.client_vr.extensions.vulkan.VulkanDeviceExtension ext) {
            var available = ext.vivecraft$getAvailableDeviceExtensions();
            var enabled = device.getDeviceInfo().underlyingExtensions();
            int mask = 0;
            for (String name : new String[]{"VK_EXT_fragment_density_map", "VK_KHR_fragment_shading_rate"}) {
                mask = (mask << 2) | (available.contains(name) ? 1 : 0) | (enabled.contains(name + " (D)") ? 2 : 0);
            }
            call(14, new float[]{mask, available.size()});
        }
        super.init();
        hmdPoseLeftEye.translation(-getIPD() / 2, 0, 0);
        hmdPoseRightEye.translation(getIPD() / 2, 0, 0);
        headIsTracking = false;
        if (try120 && timings.rate() == 120) {
            dh.vrSettings.psTry120 = true;
            if (requestFG) {
                int result = -11;
                try {
                    result = (int) Class.forName("ClientStartup25", false, ClassLoader.getSystemClassLoader())
                        .getMethod("startLossless", int.class, int.class).invoke(null, 50, four ? 4 : 2);
                } catch (ReflectiveOperationException e) {
                    System.err.println("MCVR Lossless bridge unavailable: " + e);
                }
                lossless = result == 0;
                activeFour = dh.vrSettings.psLossless4 = lossless && four;
                dh.vrSettings.psLossless = lossless && !four;
                if (!lossless) failure = " FG error " + result;
            }
            dh.vrSettings.saveOptions();
        } else if (native90 && timings.rate() == 90) {
            dh.vrSettings.psNext90 = true;
            dh.vrSettings.saveOptions();
        }
        return true;
    }

    public int testFeedback(boolean trigger) {
        if (!opened || !VRState.VR_RUNNING) return -1;
        return call(trigger ? 16 : 15, new float[]{dh.vrSettings.psHit});
    }

    public void cancelFeedbackTest() {
        if (opened) call(17, optics);
    }

    @Override public float getIPD() { return optics[4]; }
    @Override public String getName() { return quest() ? "Quest" : "PS VR2"; }
    @Override public String getRuntimeName() { return "MCVR Hmd2"; }
    @Override public boolean handleKeyboardInputs(int key, int keyCode, int action, int modifiers) {
        return false;
    }

    private void stop(int status) {
        VRSettings.LOGGER.error("PS VR2 frame failure ({}), disabling VR", status);
        headIsTracking = false;
        VRState.VR_ENABLED = false;
        dh.vrSettings.vrEnabled = false;
    }

    @Override public boolean isActive() { return opened; }
    @Override public boolean capFPS() { return false; }

    @Override
    public void poll(long frameIndex) {
        if (!opened) return;
        if (VRSettings.standingOnly()) dh.vrSettings.seated = false;
        boolean sense = !dh.vrSettings.seated && !dh.viewOnly;
        long begin = System.nanoTime();
        pendingCapture = false;
        slot = call(sense ? 4 : (dh.viewOnly ? 12 : 1), pose);
        timings.poll(System.nanoTime() - begin);
        if (quest() && sense && slot >= 0 && slot < 3 && touch.transform(pose, begin, mc.level == null)) {
            VRSettings.LOGGER.info("Quest: recentered room");
            ignorePressesNextFrame = true;
            dh.swingTracker.disableSwing = 5;
            if (mc.gui.screen() != null) GuiHandler.onScreenChanged(null, mc.gui.screen(), true);
        }
        updateHands(sense && slot >= 0 && slot < 3);
        if (slot < 0) {
            stop(slot);
            return;
        }
        headIsTracking = slot < 3;
        if (headIsTracking) {
            hmdPose.rotation(new Quaternionf(pose[3], pose[4], pose[5], pose[6]))
                .setTranslation(pose[0], pose[1], pose[2]);
            updateAim();
            hmdSampling();
        }
        processInputs();
    }

    @Override public Matrix4fc getControllerComponentTransform(int index, String name) {
        // Both component orientations are already calibrated in locate().
        return component;
    }

    @Override public String getOriginName(long origin) {
        if (quest()) return origin == 1 ? "Left Touch" : origin == 2 ? "Right Touch" : "Quest";
        return origin == 1 ? "Left Sense" : origin == 2 ? "Right Sense" : "PS VR2";
    }

    // Ghost-VR takes amplitude and duration. Coalesce pending feedback per physical
    // hand and submit on the render thread, never from a background timer.
    @Override public synchronized void triggerHapticPulse(ControllerType controller, float duration,
        float frequency, float amplitude, float delay) {
        amplitude *= dh.vrSettings.psRumble / 100f;
        if (!opened || dh.vrSettings.seated || !(amplitude > 0 && duration > 0)) return;
        int side = (controller == ControllerType.LEFT) != reversed ? 0 : 1;
        pulses[side][0] = java.lang.Math.min(1f, amplitude);
        pulses[side][1] = java.lang.Math.min(.25f, duration);
        pulseAt[side] = System.nanoTime() + (long) (java.lang.Math.max(0f, delay) * 1e9);
    }

    private synchronized void feedback(int side, boolean tracked) {
        if (pulses[side][0] == 0) return;
        if (tracked) {
            if (System.nanoTime() < pulseAt[side]) return;
            call(5 + side, pulses[side]);
        }
        pulses[side][0] = 0;
    }

    private void updateHands(boolean validFrame) {
        context = KeyboardHandler.SHOWING ? 2 : mc.gui.screen() != null ? 1 : 0;
        boolean swapped = reversed != dh.vrSettings.reverseHands;
        reversed = dh.vrSettings.reverseHands;
        left.deadzone = right.deadzone = java.lang.Math.clamp(dh.vrSettings.psDeadzone / 100f, .05f, .4f);
        left.update(pose, validFrame, context, swapped || ignorePressesNextFrame);
        right.update(pose, validFrame, context, swapped || ignorePressesNextFrame);
        effects.update(validFrame && context == 0 && !swapped && left.tracked && right.tracked,
            reversed, System.nanoTime());
        float[] cmd = effects.command;
        boolean sending = cmd[0] > 0 || cmd[1] != 0 || cmd[2] != 0 || cmd[3] > 0;
        if (!quest() && (effectsActive || sending)) call(13, cmd);
        effectsActive = sending;
        feedback(0, left.tracked && !swapped);
        feedback(1, right.tracked && !swapped);
        locate(MAIN_CONTROLLER, reversed ? left : right, swapped);
        locate(OFFHAND_CONTROLLER, reversed ? right : left, swapped);
    }

    private void locate(int index, SenseHand hand, boolean swapped) {
        if (swapped || controllerTracking[index] != hand.tracked) {
            controllerHistory[index].clear();
            controllerForwardHistory[index].clear();
            controllerUpHistory[index].clear();
            dh.swingTracker.disableSwing = 4;
            VRSettings.LOGGER.info("PS VR2: {} Sense tracking {}", hand == left ? "left" : "right", hand.tracked);
        }
        controllerTracking[index] = hand.tracked;
        if (!hand.tracked) return;
        int i = hand.offset;
        // Touch already supplies an OpenXR aim ray.
        orientation.set(pose[i+4], pose[i+5], pose[i+6], pose[i+7]).normalize();
        if (!quest()) orientation.rotateX((float) Math.toRadians(dh.vrSettings.psPitch));
        controllerPose[index].rotation(orientation).setTranslation(pose[i+1], pose[i+2], pose[i+3]);
    }

    private ControllerType logical(SenseHand hand) {
        return (hand == left) != reversed ? ControllerType.LEFT : ControllerType.RIGHT;
    }

    @Override protected ControllerType findActiveBindingControllerType(KeyMapping key) {
        VRInputAction action = getInputAction(key);
        if (action == null) return null;
        long origin = action.getLastOrigin();
        return origin == 1 ? logical(left) : origin == 2 ? logical(right) : null;
    }

    private void button(KeyMapping key, SenseHand hand, boolean active, boolean down) {
        bind(key, hand, active, down ? 1f : 0f, 0f);
    }

    private void bind(KeyMapping key, SenseHand hand, boolean active, float x, float y) {
        VRInputAction action = getInputAction(key);
        if (action == null) return;
        ControllerType type = logical(hand);
        action.setCurrentHand(type);
        int index = action.isHanded() ? type.ordinal() : 0;
        active &= hand.tracked && action.isEnabledRaw(type);
        long origin = active ? (hand == left ? 1 : 2) : 0;
        if (!active) x = y = 0;
        if ("boolean".equals(action.type)) {
            var data = action.digitalData[index];
            data.isChanged = data.state != (x > .5f);
            data.state = x > .5f;
            data.activeOrigin = origin;
            data.isActive = active;
        } else {
            var data = action.analogData[index];
            data.deltaX = x - data.x;
            data.deltaY = y - data.y;
            data.x = x;
            data.y = y;
            data.isChanged = data.deltaX != 0 || data.deltaY != 0;
            data.activeOrigin = origin;
            data.isActive = active;
        }
        if (!active) action.unpressBindingImmediately(type);
        else if (action.isButtonChanged()) {
            if (action.isButtonPressed()) action.pressBinding();
            else action.unpressBinding();
        }
    }

    private boolean grip(SenseHand hand, boolean world, boolean arrow) {
        hand.routeArrow(arrow);
        boolean climb = getInputAction(MOD.keyClimbeyGrab).isEnabledRaw(logical(hand));
        boolean cycle = hand.routeGrip(world, dh.vrSettings.psGripHotbar, climb || arrow ||
            getInputAction(MOD.keyVRInteract).isEnabledRaw(logical(hand)));
        button(MOD.keyClimbeyGrab, hand, world && climb && !cycle, hand.down(GRIP));
        button(MOD.keyVRInteract, hand, world && !climb && !cycle, hand.down(arrow ? GRIP | TRIGGER : GRIP));
        button(GuiHandler.KEY_KEYBOARD_CLICK, hand, context == 2, hand.down(TRIGGER));
        button(GuiHandler.KEY_KEYBOARD_SHIFT, hand, context == 2, hand.down(GRIP));
        return cycle;
    }

    @Override public void processInputs() {
        boolean active = !dh.vrSettings.seated && !dh.viewOnly;
        if (active || senseActive) {
            SenseHand main = reversed ? left : right;
            SenseHand off = reversed ? right : left;
            SenseHand move = dh.vrSettings.swapControls ? off : left;
            SenseHand turn = move == left ? right : left;
            boolean world = active && context == 0;
            boolean gui = active && context == 1;

            boolean bow = world && effects.bowInput();
            boolean arrowOff = bow && effects.arrowOffhand();
            boolean next = grip(right, world, bow && (right == off ? arrowOff : !arrowOff));
            boolean previous = grip(left, world, bow && (left == off ? arrowOff : !arrowOff));
            bind(MOD.keyFreeMoveStrafe, move, world, move.x, move.y);
            bind(MOD.keyRotateAxis, turn, world, turn.x, 0);
            button(MOD.keyHotbarNext, next ? right : turn, world, next || turn.y > .7f);
            button(MOD.keyHotbarPrev, previous ? left : turn, world, previous || turn.y < -.7f);
            button(mc.options.keyAttack, main, world && (!bow || arrowOff), main.down(TRIGGER));
            button(mc.options.keyUse, off, world && !arrowOff, off.down(TRIGGER));
            button(mc.options.keyJump, right, world, right.down(CROSS));
            button(mc.options.keyShift, right, world, right.down(CIRCLE));
            button(mc.options.keyInventory, left, world, left.down(dh.vrSettings.psSwapInventory ? TRIANGLE : SQUARE));
            button(mc.options.keySwapOffhand, left, world, left.down(dh.vrSettings.psSwapInventory ? SQUARE : TRIANGLE));
            button(mc.options.keySprint, move, world, move.down(STICK));
            button(MOD.keyTeleport, turn, world, turn.down(STICK));
            button(MOD.keyMenuButton, right, active, right.down(MENU) || ((gui || quest()) && right.down(CIRCLE)));
            button(GuiHandler.KEY_LEFT_CLICK, main, gui, main.down(TRIGGER | CROSS));
            button(GuiHandler.KEY_RIGHT_CLICK, off, gui, off.down(TRIGGER));
            button(GuiHandler.KEY_SHIFT, off, gui, off.down(GRIP));
            button(GuiHandler.KEY_SCROLL_UP, turn, gui && (!quest() || turn != main), turn.y > .7f);
            button(GuiHandler.KEY_SCROLL_DOWN, turn, gui && (!quest() || turn != main), turn.y < -.7f);
        }
        senseActive = active;
        ignorePressesNextFrame = false;
    }

    @Override
    public VRRenderer createVRRenderer() {
        return new NullVRStereoRenderer(this) {
            @Override public String getName() { return quest() ? "Quest" : "PS VR2"; }

            @Override public Vector2ic getRenderTextureSizes() {
                if (resolution == null) resolution = new Vector2i(output.eye, output.eye);
                return resolution;
            }

            @Override protected Matrix4f getProjectionMatrix(int eye, float near, float far) {
                return new Matrix4f().setFrustum(-optics[eye] * near, optics[1-eye] * near,
                    -optics[3] * near, optics[2] * near, near, far,
                    RenderSystem.getDevice().getDeviceInfo().isZZeroToOne());
            }

            @Override public void endFrame() {
                if (slot < 0 || slot >= 3) return;
                int target = slot;
                slot = -1;
                if (vrStart != 0) timings.render(System.nanoTime() - vrStart);
                vrStart = 0;
                if (quest()) {
                    pendingCapture = true;
                    return;
                }
                boolean batch = dh.vrSettings.psBatch;
                output.copy(target, framebufferEye[0].getColorTexture(), framebufferEye[1].getColorTexture(), batch);
                long before = System.nanoTime();
                int status = call(interpolate() ? (activeFour && dh.vrSettings.psAdaptive ? 37 : 35) : 2, pose);
                long now = System.nanoTime();
                if (status < 0) { stop(status); return; }
                countFrame(now, status);
                int gui = (lateEyes << 2) | guiEyes;
                if (gui != lastGui || ++guiFrames >= 300) {
                    call(28, new float[]{lateEyes, guiEyes, guiWidth});
                    lastGui = gui;
                    guiFrames = 0;
                }
                output.gpu.collect(timings);
                float[] report = timings.frame(batch, now, output.recordNs, output.submitNs, output.idleNs, now - before);
                if (report != null) call(19, report);
            }
        };
    }

    @Override public void destroy() {
        if (initialized) {
            for (VRInputAction action : getInputActions()) action.unpressBindingImmediately();
        }
        if (opened) call(3, pose);
        pendingCapture = false;
        opened = false;
        if (output != null) output.close();
        output = null;
        super.destroy();
    }
}
