package dev.couchcraft.mixin;

import dev.couchcraft.context.Couch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.vitrail.render.ShadowAmortisation", remap = false)
abstract class VitrailShadowMixin {
    // The shadow texture is shared. Never reuse another camera's depth pass.
    @Inject(method = "frames()I", at = @At("HEAD"), cancellable = true, require = 0)
    private static void couchcraft$shadowInterval(CallbackInfoReturnable<Integer> result) {
        if (Couch.isSplit()) result.setReturnValue(0);
    }
}
