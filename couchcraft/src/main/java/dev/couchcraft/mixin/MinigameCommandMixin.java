package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.brigadier.ParseResults;
import dev.couchcraft.context.MinigameCommands;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class MinigameCommandMixin {
    @Shadow public ServerPlayer player;

    // Check only player packets, after signature handling. Pack functions can still run as guests.
    @WrapWithCondition(method = {"performUnsignedChatCommand", "performSignedChatCommand"}, require = 2,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/Commands;performCommand(Lcom/mojang/brigadier/ParseResults;Ljava/lang/String;)V"))
    private boolean mcvr$allowCommand(Commands commands, ParseResults<CommandSourceStack> parsed, String command) {
        if (!(player.level().getServer() instanceof IntegratedServer server) || !MinigameCommands.active(server))
            return true;
        String reason = MinigameCommands.denial(MinigameCommands.owner(server), player.getUUID(), command);
        if (reason == null) return true;
        player.sendSystemMessage(Component.literal(reason));
        return false;
    }
}
