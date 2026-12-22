package dev.couchcraft.mixin;

import dev.couchcraft.context.Couch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.vitrail.render.TemporalAccumulation", remap = false)
abstract class VitrailTemporalMixin {
    // The previous image belongs to a different camera during split-screen.
    @Inject(method = "wanted()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void couchcraft$temporalHistory(CallbackInfoReturnable<Boolean> result) {
        if (Couch.isSplit()) result.setReturnValue(false);
    }
}
