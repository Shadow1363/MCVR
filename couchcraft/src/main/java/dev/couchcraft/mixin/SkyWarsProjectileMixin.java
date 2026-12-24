package dev.couchcraft.mixin;

import dev.couchcraft.context.SkyWarsCombat;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.*;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Snowball.class,ThrownEgg.class})
abstract class SkyWarsProjectileMixin {
    @Inject(method="onHitEntity",at=@At("TAIL"))
    private void mcvr$hit(EntityHitResult hit, CallbackInfo ci) {
        SkyWarsCombat.impact((Projectile)(Object)this,hit.getEntity());
    }
}
