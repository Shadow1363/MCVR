// SPDX-License-Identifier: GPL-3.0-or-later
package org.vivecraft.client_vr.provider.psvr2;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import org.vivecraft.api.client.data.RenderPass;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.VRState;
import org.vivecraft.client_xr.render_pass.RenderPassManager;
import org.vivecraft.client_xr.render_pass.RenderPassType;
import org.vivecraft.client_xr.render_pass.WorldRenderPass;

/** Optional render-thread bridge. The guest owns a different GameRenderer and main target. */
public final class HybridTV {
    private HybridTV() {}
    private static Thread client;
    private static BiFunction<DeltaTracker, Boolean, GpuTextureView> renderer;
    private static boolean guest, running, initialized, enabled;
    private static RenderPass previous;
    private static RenderPassType type;
    private static WorldRenderPass world;

    public static BooleanSupplier bind(BiFunction<DeltaTracker, Boolean, GpuTextureView> draw,
                                       Consumer<Consumer<Boolean>> receiver) {
        if (!Boolean.getBoolean("mcvr.hybrid") || client != null) throw new IllegalStateException();
        client = Thread.currentThread();
        renderer = draw;
        receiver.accept(HybridTV::switchView);
        return () -> (guest ? running : VRState.VR_RUNNING)
            && ClientDataHolderVR.getInstance().vr instanceof PSVR2;
    }

    public static boolean guest() {
        return client == Thread.currentThread() && guest;
    }

    private static void switchView(boolean television) {
        if (Thread.currentThread() != client) throw new IllegalStateException("Hybrid context outside client thread");
        if (guest == television) return;
        if (television) {
            running = VRState.VR_RUNNING;
            initialized = VRState.VR_INITIALIZED;
            enabled = VRState.VR_ENABLED;
            if (initialized) previous = ClientDataHolderVR.getInstance().currentPass;
            type = RenderPassManager.RENDER_PASS_TYPE;
            world = RenderPassManager.WRP;
            // Do not call setVanillaRenderPass here. It binds the host's MainTarget.
            VRState.VR_RUNNING = VRState.VR_INITIALIZED = VRState.VR_ENABLED = false;
            RenderPassManager.WRP = null;
            RenderPassManager.RENDER_PASS_TYPE = RenderPassType.VANILLA;
            if (initialized) ClientDataHolderVR.getInstance().currentPass = RenderPass.VANILLA;
        } else {
            if (initialized) ClientDataHolderVR.getInstance().currentPass = previous;
            RenderPassManager.RENDER_PASS_TYPE = type;
            RenderPassManager.WRP = world;
            world = null;
            VRState.VR_ENABLED = enabled;
            VRState.VR_INITIALIZED = initialized;
            VRState.VR_RUNNING = running;
        }
        guest = television;
    }

    public static GpuTextureView render(DeltaTracker delta, boolean renderLevel) {
        return renderer == null ? null : renderer.apply(delta, renderLevel);
    }
}
