package dev.mcvr.lan.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldOptionsScreen.class)
public abstract class WorldPortMixin {
    @Shadow private int port;

    @ModifyExpressionValue(method = "publish", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/server/IntegratedServer;publishServer(Lnet/minecraft/server/MinecraftServer$MultiplayerScope;I)Z"))
    private boolean mcvr$publishedPort(boolean success, IntegratedServer server) {
        if (success) port = server.getPort();
        return success;
    }
}
