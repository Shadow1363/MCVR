package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.couchcraft.input.VoiceMeter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.microphone.ALMicrophone", remap = false)
abstract class VoiceInputMixin {
    @Unique private final VoiceMeter couchcraft$meter = new VoiceMeter();

    @ModifyArg(method = "open", at = @At(value = "INVOKE",
            target = "Lde/maxhenkel/voicechat/voice/client/microphone/ALMicrophone;openMic(Ljava/lang/String;)J"),
            index = 0, require = 0)
    private String couchcraft$originalInput(String name) {
        return VoiceMeter.device(name);
    }

    @ModifyReturnValue(method = "read", at = @At("RETURN"), require = 0)
    private short[] couchcraft$observeInput(short[] samples) {
        String stats = couchcraft$meter.measure(samples);
        if (stats != null) System.out.println(stats);
        return samples;
    }
}
