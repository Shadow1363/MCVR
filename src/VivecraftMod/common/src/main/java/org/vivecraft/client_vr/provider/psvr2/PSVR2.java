package org.vivecraft.client_vr.provider.psvr2;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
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

/** Seated provider. Reuse Vivecraft's ordinary RGBA eye targets and non-OpenVR input plumbing. */
public final class PSVR2 extends NullVR {
    private final float[] optics = new float[7];
    private final float[] pose = new float[7];
    private MethodHandle bridge;
    private StereoBuffers output;
    private boolean opened;
    private int slot = -1;

    public PSVR2(Minecraft mc, ClientDataHolderVR dh) {
        super(mc, dh);
    }

    private int call(int op, float[] state) {
        ByteBuffer[] buffers = output.mapped;
        try {
            return (int) bridge.invokeExact(op, state, buffers[0], buffers[1], buffers[2]);
        } catch (Throwable error) {
            throw new IllegalStateException("ProsperoCraft PS VR2 bridge unavailable", error);
        }
    }

    @Override
    public boolean init() {
        if (opened) return true;
        if (!(GraphicsHelper.INSTANCE instanceof VulkanHelper vk) || !dh.vrSettings.seated) {
            initStatus = "PS VR2 requires Vulkan and seated mode";
            return false;
        }
        try {
            Class<?> startup = Class.forName("ClientStartup25", false, ClassLoader.getSystemClassLoader());
            bridge = MethodHandles.publicLookup().findStatic(startup, "psvr2",
                MethodType.methodType(int.class, int.class, float[].class, ByteBuffer.class,
                    ByteBuffer.class, ByteBuffer.class));
        } catch (ReflectiveOperationException error) {
            initStatus = "Requires a PS VR2 build of ProsperoCraft";
            return false;
        }
        output = new StereoBuffers(vk);
        output.allocate();
        int status = call(0, optics);
        if (status != 0) {
            initStatus = "PS VR2 initialization failed (" + status + ")";
            return false;
        }
        opened = true;
        super.init();
        hmdPoseLeftEye.translation(-getIPD() / 2, 0, 0);
        hmdPoseRightEye.translation(getIPD() / 2, 0, 0);
        headIsTracking = false;
        return true;
    }

    @Override public float getIPD() { return optics[4]; }
    @Override public String getName() { return "PS VR2"; }
    @Override public String getRuntimeName() { return "ProsperoCraft Hmd2"; }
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
        slot = call(1, pose);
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

    @Override
    public VRRenderer createVRRenderer() {
        return new NullVRStereoRenderer(this) {
            @Override public String getName() { return "PS VR2"; }

            @Override public Vector2ic getRenderTextureSizes() {
                if (resolution == null) resolution = new Vector2i(StereoBuffers.EYE, StereoBuffers.EYE);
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
                RenderSystem.getDevice().createCommandEncoder().submit();
                output.copy(target, framebufferEye[0].getColorTexture(), framebufferEye[1].getColorTexture());
                int status = call(2, pose);
                if (status != 0) stop(status);
            }
        };
    }

    @Override public void destroy() {
        if (opened) call(3, pose);
        opened = false;
        if (output != null) output.close();
        output = null;
        super.destroy();
    }
}
