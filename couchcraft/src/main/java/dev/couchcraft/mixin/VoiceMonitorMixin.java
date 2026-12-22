package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Only the local test thread. Keep the mod's mic lock, output volume and test lifetime. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.gui.widgets.MicTestButton$VoiceThread", remap = false)
abstract class VoiceMonitorMixin {
    @Unique private int couchcraft$monitorFrames;

    // Use the built-in raw monitoring mode for both polling and local playback.
    // Ordinary voice activation and push-to-talk are handled in MicThread.
    @ModifyExpressionValue(method = "run", at = @At(value = "FIELD",
            target = "Lde/maxhenkel/voicechat/gui/widgets/MicTestButton;raw:Z"), require = 0)
    private boolean couchcraft$localMonitor(boolean original) {
        return true;
    }

    @ModifyArg(method = "run", at = @At(value = "INVOKE",
            target = "Lde/maxhenkel/voicechat/voice/client/speaker/Speaker;play([SFLjava/lang/String;)V"),
            index = 1, require = 0)
    private float couchcraft$monitorLevel(float volume) {
        if (++couchcraft$monitorFrames == 1 || couchcraft$monitorFrames % 100 == 0)
            System.out.println("MCVR_MIC localPlayback=" + couchcraft$monitorFrames + " volume=" + volume);
        return volume;
    }
}
