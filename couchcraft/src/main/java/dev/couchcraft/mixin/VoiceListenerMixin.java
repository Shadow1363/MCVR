package dev.couchcraft.mixin;

import dev.couchcraft.context.Couch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One spatial mix on the shared output. A guest render must not move the listener. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.camera.CameraTracker", remap = false)
abstract class VoiceListenerMixin {
    @Inject(method = "update()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void couchcraft$primaryListener(CallbackInfo ci) {
        if (Couch.isGuestActive()) ci.cancel();
    }
}

/** The local mic and connection status belong on P1's HUD only. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.RenderEvents", remap = false)
abstract class VoiceHudMixin {
    @Inject(method = "onRenderHUD", at = @At("HEAD"), cancellable = true, require = 0)
    private void couchcraft$primaryVoiceHud(CallbackInfo ci) {
        if (Couch.isGuestActive()) ci.cancel();
    }
}

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.KeyEvents", remap = false)
abstract class VoiceKeyMixin {
    @Inject(method = "handleKeybinds()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void couchcraft$primaryVoiceKeys(CallbackInfo ci) {
        if (Couch.isGuestActive()) ci.cancel();
    }
}

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.PTTKeyHandler", remap = false)
abstract class VoiceTalkMixin {
    @Inject(method = {"onKeyboardEvent", "onMouseEvent"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void couchcraft$primaryTalk(CallbackInfo ci) {
        if (Couch.isGuestActive()) ci.cancel();
    }
}
