package dev.couchcraft.mixin;

import dev.couchcraft.context.LavaFront;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class LavaLevelMixin implements LavaFront.Access {
    @Unique private final LavaFront mcvr$front = new LavaFront();

    @Override public LavaFront mcvr$front() { return mcvr$front; }

    @Inject(method = "tick", at = @At("HEAD"))
    private void mcvr$prepareFront(BooleanSupplier time, CallbackInfo ci) {
        mcvr$front.refresh((ServerLevel)(Object)this);
    }

    @Inject(method = "tickFluid", at = @At("HEAD"), cancellable = true)
    private void mcvr$stopRefill(BlockPos pos, Fluid fluid, CallbackInfo ci) {
        boolean water = fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
        if ((water || fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA)
                && mcvr$front.skipTick(pos, water)) ci.cancel();
    }
}
