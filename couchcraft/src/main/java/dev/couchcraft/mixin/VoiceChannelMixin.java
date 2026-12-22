package dev.couchcraft.mixin;

import dev.couchcraft.context.Couch;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Filter before dispatch, including callbacks scheduled outside the guest's render scope. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.net.ClientServerChannel", remap = false)
abstract class VoiceChannelMixin {
    @Inject(method = "onClientPacket(Lnet/minecraft/client/player/LocalPlayer;Lde/maxhenkel/voicechat/net/Packet;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void couchcraft$primaryVoicePackets(LocalPlayer player, @Coerce Object packet, CallbackInfo ci) {
        if (player != null && Couch.isGuestConnection(player.connection.getConnection())) ci.cancel();
    }
}
