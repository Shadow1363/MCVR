package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.couchcraft.context.SkyWarsCombat;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemStack.class)
abstract class SkyWarsUseMixin {
    @WrapMethod(method="useOn")
    private InteractionResult mcvr$place(UseOnContext ctx, Operation<InteractionResult> original) {
        if (!(ctx.getPlayer() instanceof net.minecraft.server.level.ServerPlayer)) return original.call(ctx);
        return SkyWarsCombat.spawning(ctx.getPlayer(), () -> original.call(ctx));
    }
    @WrapMethod(method="use")
    private InteractionResult mcvr$use(Level level, Player player, InteractionHand hand, Operation<InteractionResult> original) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer)) return original.call(level,player,hand);
        return SkyWarsCombat.spawning(player, () -> original.call(level,player,hand));
    }
}
