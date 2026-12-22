package dev.couchcraft.context;

import java.nio.file.Files;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelStorageSource;

final class FloodSmoke {
    static void run() throws Exception {
        var dir = Files.createTempDirectory("mcvr-flood");
        var storage = LevelStorageSource.createDefault(dir);
        try (var access = storage.createAccess("arena");
             var server = GameTestServer.create(Thread.currentThread(), access, ServerPacksSource.createPackRepository(access), Optional.empty(), false, 1)) {
            var init = GameTestServer.class.getDeclaredMethod("initServer");
            init.setAccessible(true);
            init.invoke(server);
            var level = server.overworld();
            var front = ((LavaFront.Access)level).mcvr$front();
            var pos = new BlockPos.MutableBlockPos();
            for (int offset : new int[]{0, 48}) {
                for (int x=-1; x<=32; x++) for (int z=-1; z<=32; z++) {
                    for (int y=49; y<=55; y++) {
                        level.setBlock(pos.set(x+offset,y,z), (y==49 ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
                    }
                }
                boolean guard = offset != 0;
                front.configure(2, 0, 20, guard ? 1 : 0, 49, 0, 0, 1);
                for (int x=0; x<32; x++) for (int z=0; z<32; z++) {
                    for (int y=50; y<=53; y++) level.setBlock(pos.set(x+offset,y,z), Blocks.AIR.defaultBlockState(), 3);
                }
                for (int x=0; x<32; x++) for (int z=0; z<32; z++)
                    level.setBlock(pos.set(x+offset,50,z), Blocks.LAVA.defaultBlockState(), 3);
                int solid = 0;
                for (int x=0; x<32; x++) for (int z=0; z<32; z++)
                    if (!level.getBlockState(pos.set(x+offset,50,z)).is(Blocks.LAVA)) solid++;
                // Advance the water source one scheduled step with the same server dispatch
                // that runs in a real match. Check the cell directly below it.
                var tick = net.minecraft.server.level.ServerLevel.class.getDeclaredMethod("tickFluid",
                    BlockPos.class, net.minecraft.world.level.material.Fluid.class);
                tick.setAccessible(true);
                int refilled = 0;
                for (int x=0; x<32; x++) for (int z=0; z<32; z++) {
                    tick.invoke(level, new BlockPos(x+offset,54,z), net.minecraft.world.level.material.Fluids.WATER);
                    if (!level.getFluidState(pos.set(x+offset,53,z)).isEmpty()) refilled++;
                }
                System.out.println("Flood test refilled=" + refilled);
                if (refilled != (guard ? 0 : 1024)) throw new AssertionError("Unexpected refill");
                System.out.println("Flood test solidified=" + solid + " " + front.sample());
                if (guard ? solid != 0 : solid != 124) throw new AssertionError("Unexpected lava edge conversion");
            }
        } finally {
            try (var files=Files.walk(dir)) {
                for(var path:files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }
}
