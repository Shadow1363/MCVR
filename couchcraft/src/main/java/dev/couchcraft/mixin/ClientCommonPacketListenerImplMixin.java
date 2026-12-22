package dev.couchcraft.mixin;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.Connection;
import dev.couchcraft.net.GuestDisconnects;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerImplMixin {
	@Shadow
	@Final
	protected Connection connection;

	@Inject(method = "handleTransfer", at = @At("HEAD"), cancellable = true)
	private void couchcraft$singleServer(CallbackInfo ci) {
		if (dev.couchcraft.context.Couch.isGuestConnection(connection) && !connection.isMemoryConnection()) {
			ci.cancel();
			dev.couchcraft.input.ConsolePads.note("Guest transfer requested");
			connection.disconnect(net.minecraft.network.chat.Component.literal("Guest cannot follow a server transfer. Join the destination with P1 first."));
		}
	}

    @Inject(method = "handleTransfer", at = @At("RETURN"))
    private void couchcraft$hostTransfer(net.minecraft.network.protocol.common.ClientboundTransferPacket packet, CallbackInfo ci) {
        dev.couchcraft.net.OnlineGuest.transferring(connection, packet);
    }

	@Inject(method = "handleResourcePackPush", at = @At("HEAD"), cancellable = true)
	private void couchcraft$guestPack(net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket pack, CallbackInfo ci) {
		if (!dev.couchcraft.context.Couch.isGuestConnection(connection) || connection.isMemoryConnection()) return;
		ci.cancel();
		var mc = net.minecraft.client.Minecraft.getInstance();
		var guest = connection;
		mc.execute(() -> dev.couchcraft.net.GuestPacks.respond(mc, guest, pack));
	}

	// The resource manager belongs to P1. A guest pop must never unload P1's textures.
	@Inject(method = "handleResourcePackPop", at = @At("HEAD"), cancellable = true)
	private void couchcraft$guestPop(CallbackInfo ci) {
		if (dev.couchcraft.context.Couch.isGuestConnection(connection) && !connection.isMemoryConnection()) ci.cancel();
	}

	@Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
	private void couchcraft$guestOnly(final DisconnectionDetails details, final CallbackInfo ci) {
		if (GuestDisconnects.handle(this.connection, details)) {
			ci.cancel();
		}
	}
}
