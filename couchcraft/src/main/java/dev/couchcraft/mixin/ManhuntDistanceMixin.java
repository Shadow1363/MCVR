package dev.couchcraft.mixin;

import dev.couchcraft.context.MinigameCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bound guest chunk uploads from the first frame, avoiding a full rebuild when P3 joins. */
@Mixin(Options.class)
public abstract class ManhuntDistanceMixin {
    @Inject(method="getEffectiveRenderDistance", at=@At("RETURN"), cancellable=true)
    private void mcvr$limitDistance(CallbackInfoReturnable<Integer> result) {
        if (result.getReturnValueI() <= 8) return;
        var client = Minecraft.getInstance();
        if (client != null && client.getSingleplayerServer() instanceof MinigameCatalog.Access server
                && server.mcvr$manhunt()) result.setReturnValue(8);
    }
}
