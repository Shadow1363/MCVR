package dev.couchcraft.mixin;

import dev.couchcraft.context.BedWars;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ServerPlayerGameMode.class)
abstract class BedRulesMixin {
    @Shadow protected ServerPlayer player;
    @Inject(method="destroyBlock",at=@At("HEAD"),cancellable=true)
    private void mcvr$protect(BlockPos pos,CallbackInfoReturnable<Boolean> result){
        var match=BedWars.get(player.level());
        if(match!=null&&!match.allowBreak(player,pos))result.setReturnValue(false);
    }
}

@Mixin(BlockItem.class)
abstract class BedBuildMixin {
    @Inject(method="placeBlock",at=@At("HEAD"),cancellable=true)
    private void mcvr$limit(BlockPlaceContext ctx,BlockState state,CallbackInfoReturnable<Boolean> result){
        var match=BedWars.get(ctx.getLevel());
        if(match==null)return;
        var pos=ctx.getClickedPos();
        if(!match.canPlace(pos))result.setReturnValue(false);
    }
    @Inject(method="placeBlock",at=@At("RETURN"))
    private void mcvr$recordBuild(BlockPlaceContext ctx,BlockState state,CallbackInfoReturnable<Boolean> result){
        if(!result.getReturnValueZ())return;
        var match=BedWars.get(ctx.getLevel());
        if(match!=null)match.track(ctx.getClickedPos());
    }
}

@Mixin(FlowingFluid.class)
abstract class BedWaterMixin {
    @Inject(method="spreadTo",at=@At("HEAD"),cancellable=true)
    private void mcvr$flow(LevelAccessor world,BlockPos pos,BlockState state,Direction direction,FluidState fluid,CallbackInfo ci){
        if(!(world instanceof ServerLevel level))return;
        var match=BedWars.get(level);
        if(match==null)return;
        if(!match.canPlace(pos)||!state.isAir())ci.cancel();
        else match.track(pos);
    }
}

@Mixin(Villager.class)
abstract class BedVendorMixin {
    @Inject(method="mobInteract",at=@At("HEAD"),cancellable=true)
    private void mcvr$trade(Player p,InteractionHand hand,CallbackInfoReturnable<InteractionResult> result){
        var match=BedWars.get(p.level());
        if(match!=null&&p instanceof ServerPlayer sp&&match.open(sp,(Villager)(Object)this))
            result.setReturnValue(InteractionResult.SUCCESS);
    }
}

// Both the inventory grid and the crafting table compute their output here.
@Mixin(net.minecraft.world.inventory.CraftingMenu.class)
abstract class BedCraftMixin {
    @Inject(method="slotChangedCraftingGrid",at=@At("HEAD"),cancellable=true)
    private static void mcvr$noCraft(net.minecraft.world.inventory.AbstractContainerMenu menu,
            ServerLevel level,Player player,net.minecraft.world.inventory.CraftingContainer grid,
            net.minecraft.world.inventory.ResultContainer result,
            net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe> recipe,
            CallbackInfo ci){
        if(BedWars.get(level)==null || !(player instanceof ServerPlayer owner))return;
        var empty=net.minecraft.world.item.ItemStack.EMPTY;
        result.setItem(0,empty);
        menu.setRemoteSlot(0,empty);
        owner.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
            menu.containerId,menu.incrementStateId(),0,empty));
        ci.cancel();
    }
}
