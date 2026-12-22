package dev.mcvr.lan.mixin;

import dev.mcvr.lan.LanLifetime;
import dev.mcvr.lan.LanSession;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer.MultiplayerScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class LanMixin {
    @Unique private final boolean mcvr$publicLan = System.getProperty("mcvr.playit.path") != null;
    @Unique private final LanLifetime mcvr$sharing = new LanLifetime();

    @Inject(method = "runTick", at = @At("HEAD"))
    private void mcvr$watchLan(boolean render, CallbackInfo ci) {
        if (!mcvr$publicLan) return;
        var mc = (Minecraft)(Object)this;
        var server = mc.getSingleplayerServer();
        int port = server != null && server.isRunning() && server.getMultiplayerScope() == MultiplayerScope.LAN
            ? server.getPort() : -1;
        mcvr$sharing.update(server, port, p -> new LanSession(mc, server, p));
    }

    @Inject(method = {"close", "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V"}, at = @At("TAIL"))
    private void mcvr$stopLan(CallbackInfo ci) {
        if (!mcvr$publicLan) return;
        var mc = (Minecraft)(Object)this;
        if (mc.getSingleplayerServer() == null || !mc.isRunning()) mcvr$sharing.close();
    }
}
