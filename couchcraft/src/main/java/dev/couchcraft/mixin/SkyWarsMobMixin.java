package dev.couchcraft.mixin;

import dev.couchcraft.context.SkyWarsCombat;
import java.util.UUID;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
abstract class SkyWarsMobMixin implements SkyWarsCombat.Ally {
    @Shadow @Final protected GoalSelector targetSelector;
    @Shadow @Final protected GoalSelector goalSelector;
    @Unique private UUID mcvr$summoner;
    @Unique private int mcvr$cooldown;
    @Unique private ServerPlayer mcvr$enemy;

    public UUID mcvr$owner() { return mcvr$summoner; }
    public void mcvr$bind(UUID owner) {
        mcvr$summoner=owner;
        targetSelector.removeAllGoals(g -> true);
        Mob self=(Mob)(Object)this;
        // Creepers and snow golems keep their native fuse and ranged combat.
        if (!(self instanceof Creeper || self instanceof SnowGolem)) goalSelector.removeAllGoals(g -> true);
    }

    @Inject(method="serverAiStep",at=@At("HEAD"))
    private void mcvr$seek(CallbackInfo ci) {
        if (mcvr$summoner==null) return;
        Mob self=(Mob)(Object)this;
        ServerLevel level=(ServerLevel)self.level();
        var owner=level.getServer().getPlayerList().getPlayer(mcvr$summoner);
        if (!SkyWarsCombat.live(owner)) { self.discard(); return; }
        if (mcvr$cooldown>0) mcvr$cooldown--;
        if (self.tickCount%5==1 || (mcvr$enemy!=null && !SkyWarsCombat.live(mcvr$enemy))) {
            mcvr$enemy=null;
            double best=32*32;
            for (var p:level.players()) {
                double d=self.distanceToSqr(p);
                if (p!=owner && d<best && SkyWarsCombat.live(p)) { mcvr$enemy=p; best=d; }
            }
            self.setTarget(mcvr$enemy);
            if (mcvr$enemy==null) self.getNavigation().stop();
            else if (!(self instanceof SnowGolem || self instanceof Creeper || self instanceof Bat) && !self.isVehicle())
                self.getNavigation().moveTo(mcvr$enemy,1.2);
        }
        if (mcvr$enemy==null || self instanceof SnowGolem || self instanceof Creeper) return;
        if (self instanceof Bat bat) {
            bat.setResting(false);
            bat.setDeltaMovement(mcvr$enemy.getEyePosition().subtract(bat.position()).normalize().scale(0.32));
        }
        if (mcvr$cooldown==0 && self.distanceToSqr(mcvr$enemy)<3.24 && self.hasLineOfSight(mcvr$enemy) && level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.PVP)) {
            mcvr$enemy.hurtServer(level,self.damageSources().mobAttack(self),2.0F);
            mcvr$cooldown=20;
        }
    }
}
