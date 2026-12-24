package dev.couchcraft.mixin;

import dev.couchcraft.context.ArenaPearls;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class ArenaPearlMixin {
    @Inject(method="hitTargetOrDeflectSelf", at=@At("HEAD"), cancellable=true)
    private void mcvr$arenaPearl(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> result) {
        if (!((Object)this instanceof ThrownEnderpearl pearl)
            || !(pearl.level() instanceof ServerLevel level)
            || !(pearl.getOwner() instanceof ServerPlayer player)) return;
        var tags = player.entityTags();
        if (!tags.contains("hg_alive") && !tags.contains("sw_alive")) return;
        if (ArenaPearls.blocked(level.getWorldBorder(), hit, pearl.oldPosition(), player.getBbWidth()/2.0)) {
            pearl.discard();
            result.setReturnValue(ProjectileDeflection.NONE);
        }
    }
}
