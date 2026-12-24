package dev.couchcraft.mixin;

import dev.couchcraft.context.SkyWarsCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class SkyWarsExplosionMixin {
    @Inject(method="ignoreExplosion",at=@At("HEAD"),cancellable=true)
    private void mcvr$protectOwner(Explosion blast, CallbackInfoReturnable<Boolean> result) {
        if (SkyWarsCombat.owns(blast.getDirectSourceEntity(),(Entity)(Object)this)) result.setReturnValue(true);
    }
}
