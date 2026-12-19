package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.couchcraft.context.Couch;
import dev.couchcraft.context.PlayerContext;
import dev.vitrail.render.FrameState;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.vitrail.render.PackValues", remap = false)
abstract class VitrailViewMixin {
    // Each PackValues belongs to one pack load. Guest history must not outlive it.
    @Unique private final WeakHashMap<PlayerContext, FrameState> couchcraft$views = new WeakHashMap<>();

    @ModifyExpressionValue(method = {"advance", "world", "view", "convention", "modelView",
        "projection", "passColour", "passAlphaTest", "renderStage", "shadowFrustum",
        "shadowCullPlan", "drawnShadowPair"}, at = @At(value = "FIELD",
        target = "Ldev/vitrail/render/PackValues;state:Ldev/vitrail/render/FrameState;"),
        require = 0, remap = false)
    private FrameState couchcraft$playerFrame(FrameState host) {
        PlayerContext player = Couch.current();
        if (player == null || player.primary || !Couch.isSplit()) return host;
        FrameState guest = couchcraft$views.get(player);
        if (guest == null) {
            guest = new FrameState();
            guest.directives(host.directives());
            guest.endFlashShadows(host.endFlashShadows());
            guest.oldHandLight(((VitrailFrameAccess) host).couchcraft$oldHandLight());
            couchcraft$views.put(player, guest);
            System.out.println("MCVR_COUCH Vitrail camera P" + (player.slot + 1));
        }
        return guest;
    }

    @Inject(method = "leaveWorld", at = @At("HEAD"), require = 0)
    private void couchcraft$clearViews(CallbackInfo ci) {
        couchcraft$views.clear();
    }
}
