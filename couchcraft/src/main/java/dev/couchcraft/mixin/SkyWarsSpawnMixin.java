package dev.couchcraft.mixin;

import dev.couchcraft.context.SkyWarsCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class SkyWarsSpawnMixin {
    @Inject(method="addFreshEntity",at=@At("HEAD"))
    private void mcvr$spawn(Entity entity, CallbackInfoReturnable<Boolean> result) {
        SkyWarsCombat.bind(entity);
    }
}
