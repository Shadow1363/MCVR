package dev.couchcraft.mixin;

import dev.couchcraft.context.LavaFront;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LiquidBlock.class)
public abstract class LavaContactMixin {
    // Prevent the rising sheet from turning to obsidian and emitting a fizz per block
    // where a neighboring tile has not yet been cleared.
    @Inject(method = "shouldSpreadLiquid", at = @At("HEAD"), cancellable = true)
    private void mcvr$keepLava(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof LavaFront.Access access && state.is(Blocks.LAVA)
                && access.mcvr$front().skipContact(pos)) cir.setReturnValue(false);
    }
}
