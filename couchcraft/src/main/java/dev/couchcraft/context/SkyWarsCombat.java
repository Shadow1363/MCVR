package dev.couchcraft.context;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.ScoreHolder;

/** Server-only ownership, scoped to the synchronous placement or egg hatch. */
public final class SkyWarsCombat {
    private SkyWarsCombat() {}
    public interface Ally {
        UUID mcvr$owner();
        void mcvr$bind(UUID owner);
    }
    private static final ThreadLocal<UUID> SPAWNER = new ThreadLocal<>();

    public static boolean live(Player p) {
        if (!(p instanceof ServerPlayer sp) || !sp.entityTags().contains("sw_alive") || !sp.isAlive() || sp.isSpectator()) return false;
        var board = sp.level().getServer().getScoreboard();
        var obj = board.getObjective("internal");
        var phase = obj == null ? null : board.getPlayerScoreInfo(ScoreHolder.forNameOnly("period"),obj);
        return phase != null && phase.value()==1;
    }
    public static <T> T spawning(Entity entity, Supplier<T> action) {
        if (!(entity instanceof Player p) || !live(p)) return action.get();
        UUID previous=SPAWNER.get();
        SPAWNER.set(p.getUUID());
        try { return action.get(); }
        finally {
            if (previous == null) SPAWNER.remove();
            else SPAWNER.set(previous);
        }
    }
    public static void bind(Entity entity) {
        if (entity instanceof Mob mob && SPAWNER.get()!=null) ((Ally)mob).mcvr$bind(SPAWNER.get());
    }
    public static boolean owns(Entity entity, Entity player) {
        return entity instanceof Ally ally && player.getUUID().equals(ally.mcvr$owner());
    }
    public static void impact(Projectile shot, Entity target) {
        if (!(target instanceof ServerPlayer player) || !live(player) || !(shot.level() instanceof ServerLevel level)) return;
        Entity source=shot.getOwner();
        if (source==player || owns(source,player)) return;
        if (source instanceof Player p) {
            if (!live(p)) return;
        } else if (!(source instanceof Ally ally) || ally.mcvr$owner()==null) return;
        if (!level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.PVP)) return;
        var v=shot.getDeltaMovement();
        double length=Math.hypot(v.x,v.z);
        if (length<0.001) return;
        var old=player.getDeltaMovement();
        double force=source instanceof Player ? 0.42 : 0.32;
        player.setDeltaMovement(old.x*0.5+v.x/length*force, Math.max(old.y,0.24),old.z*0.5+v.z/length*force);
        player.syncVelocity=true;
    }
}
