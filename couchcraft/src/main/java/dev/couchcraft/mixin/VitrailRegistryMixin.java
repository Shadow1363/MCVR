package dev.couchcraft.mixin;

import dev.couchcraft.context.PlayerContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Change only the pack reload key. Leave both players' actual registry lookups intact. */
@Pseudo
@Mixin(targets = "dev.vitrail.render.PackDefines", remap = false)
abstract class VitrailRegistryMixin {
    @Redirect(method = "stamp()J", at = @At(value = "INVOKE",
        target = "Ljava/lang/System;identityHashCode(Ljava/lang/Object;)I"), require = 0, remap = false)
    private static int couchcraft$shaderRegistryStamp(Object registry) {
        return System.identityHashCode(PlayerContext.shaderRegistryKey(registry));
    }
}
