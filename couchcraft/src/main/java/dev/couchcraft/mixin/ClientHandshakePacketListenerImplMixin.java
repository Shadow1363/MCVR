package dev.couchcraft.mixin;

import dev.couchcraft.mixin.access.ClientHandshakePacketListenerImplAccessor;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import dev.couchcraft.net.GuestDisconnects;
import dev.couchcraft.net.OnlineGuest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class ClientHandshakePacketListenerImplMixin implements OnlineGuest.Login {
	@Unique private volatile OnlineGuest couchcraft$online;
	@Unique private volatile boolean couchcraft$authenticated;

	public void couchcraft$bind(OnlineGuest guest) {
		couchcraft$online = guest;
	}

	// Session service authentication runs on a worker, outside a render scope.
	@Redirect(method = "authenticateServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getUser()Lnet/minecraft/client/User;"), require = 2)
	private User couchcraft$loginUser(Minecraft mc) {
		return couchcraft$online == null ? mc.getUser() : couchcraft$online.user;
	}

	@Redirect(method = "handleLoginFinished", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTelemetryManager()Lnet/minecraft/client/telemetry/ClientTelemetryManager;"))
	private ClientTelemetryManager couchcraft$telemetry(Minecraft mc) {
		return couchcraft$online == null ? mc.getTelemetryManager() : couchcraft$online.telemetry;
	}

	@Inject(method = "authenticateServer", at = @At("RETURN"))
	private void couchcraft$authResult(String hash, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Component> result) {
		if (couchcraft$online != null) couchcraft$authenticated = result.getReturnValue() == null;
	}

	@Inject(method = "handleHello", at = @At("HEAD"), cancellable = true)
	private void couchcraft$onlineMode(ClientboundHelloPacket hello, CallbackInfo ci) {
		if (couchcraft$online != null && !hello.shouldAuthenticate()) {
			ci.cancel();
			couchcraft$online.connection.disconnect(Component.literal("Guest requires server authentication"));
		}
	}

	@Inject(method = "handleLoginFinished", at = @At("HEAD"), cancellable = true)
	private void couchcraft$checkIdentity(ClientboundLoginFinishedPacket packet, CallbackInfo ci) {
		if (couchcraft$online != null && (!couchcraft$authenticated ||
				!packet.gameProfile().id().equals(couchcraft$online.user.getProfileId()))) {
			ci.cancel();
			couchcraft$online.connection.disconnect(Component.literal("Guest account was not verified"));
		}
	}

	@Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
	private void couchcraft$guestOnly(final DisconnectionDetails details, final CallbackInfo ci) {
		if (GuestDisconnects.handle(((ClientHandshakePacketListenerImplAccessor)this).couchcraft$connection(), details)) {
			ci.cancel();
		}
	}
}
