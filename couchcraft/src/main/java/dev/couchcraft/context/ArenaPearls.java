package dev.couchcraft.context;

import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A pearl lands its owner at the previous tick position in Java 26.3. */
public final class ArenaPearls {
    private ArenaPearls() {}

    public static boolean blocked(WorldBorder border, HitResult impact, Vec3 landing, double halfWidth) {
        if (impact instanceof BlockHitResult block && block.isWorldBorderHit()) return true;
        return !border.isWithinBounds(impact.getLocation())
            || border.getDistanceToBorder(landing.x, landing.z) <= halfWidth;
    }
}
