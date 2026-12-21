package dev.couchcraft.context;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

/** Snapshot once per server tick, never scan the scoreboard per block. */
public final class LavaFront {
    public interface Access { LavaFront mcvr$front(); }
    private static final Identifier TILED = Identifier.parse("mcvr_lava:main");
    private static final int MISSING = Integer.MIN_VALUE;
    private int x, z, height;
    private boolean active;
    private int waterTicks, lavaTicks, contacts;

    private static int score(Scoreboard board, Objective objective, String name) {
        var value = board.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), objective);
        return value == null ? MISSING : value.value();
    }

    public void refresh(ServerLevel level) {
        active = false;
        var server = level.getServer();
        if (level != server.overworld() || server.getFunctions().get(TILED).isEmpty()) return;
        var board = level.getScoreboard();
        var internal = board.getObjective("internal");
        var global = board.getObjective("global");
        if (internal == null || global == null) return;
        configure(score(board, internal, "period"), score(board, global, "hazard"),
            score(board, global, "rise_ticks"), score(board, global, "clear_illegal_blocks"),
            score(board, internal, "riser_height"), score(board, global, "center_x"),
            score(board, global, "center_z"), score(board, internal, "#tile"));
    }

    void configure(int period, int hazard, int interval, int clear, int y, int cx, int cz, int tile) {
        active = period == 2 && hazard == 0 && interval >= 16 && clear > 0
            && y >= -65 && y <= 316 && cx != MISSING && cz != MISSING && tile >= 0 && tile <= 16;
        x = cx;
        z = cz;
        // The pack records marker Y minus one before a possible one-block rise.
        height = y + 1;
    }

    private boolean inside(BlockPos pos, int top) {
        return active && pos.getY() >= height - 1 && pos.getY() <= height + top
            && Math.abs(pos.getX() - x) <= 80 && Math.abs(pos.getZ() - z) <= 80;
    }

    public boolean skipTick(BlockPos pos, boolean water) {
        // The uppermost cleared cell can be four above the last recorded marker.
        if (!inside(pos, water ? 4 : 1)) return false;
        if (water) waterTicks++; else lavaTicks++;
        return true;
    }

    public boolean skipContact(BlockPos pos) {
        if (!inside(pos, 1)) return false;
        contacts++;
        return true;
    }

    public String sample() {
        String stats = "guard=" + active + " waterTicksSkipped=" + waterTicks +
            " lavaTicksSkipped=" + lavaTicks + " lavaChecksSkipped=" + contacts;
        waterTicks = lavaTicks = contacts = 0;
        return stats;
    }
}
