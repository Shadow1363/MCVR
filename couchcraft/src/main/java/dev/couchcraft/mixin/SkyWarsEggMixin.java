package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.couchcraft.context.SkyWarsCombat;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ThrownEgg.class)
abstract class SkyWarsEggMixin {
    @WrapMethod(method="onHit")
    private void mcvr$hatch(HitResult hit, Operation<Void> original) {
        SkyWarsCombat.spawning(((ThrownEgg)(Object)this).getOwner(), () -> original.call(hit));
    }
}
