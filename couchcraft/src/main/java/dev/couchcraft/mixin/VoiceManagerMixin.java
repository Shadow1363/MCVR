package dev.couchcraft.mixin;

import dev.couchcraft.context.Couch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Simple Voice Chat has a single process-wide manager and one PS5 input. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.ClientManager", remap = false)
abstract class VoiceManagerMixin {
    @Inject(method = {"onJoinWorld()V", "onDisconnect()V"}, at = @At("HEAD"),
            cancellable = true, require = 0)
    private void couchcraft$keepPrimaryVoice(CallbackInfo ci) {
        if (!Couch.isGuestActive()) return;
        System.out.println("MCVR_COUCH voice P1 retained during guest " + ci.getId());
        ci.cancel();
    }
}
