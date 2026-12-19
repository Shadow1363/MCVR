package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.couchcraft.input.VoiceGain;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.microphone.ALMicrophone", remap = false)
abstract class VoiceInputMixin {
    @Unique private int couchcraft$factor = 1;
    @Unique private int couchcraft$count, couchcraft$peak;

    @ModifyReturnValue(method = "getAllMicrophones", at = @At("RETURN"), require = 0)
    private static List<String> couchcraft$micProfiles(List<String> names) {
        return VoiceGain.profiles(names);
    }

    @ModifyArg(method = "open", at = @At(value = "INVOKE",
            target = "Lde/maxhenkel/voicechat/voice/client/microphone/ALMicrophone;openMic(Ljava/lang/String;)J"),
            index = 0, require = 0)
    private String couchcraft$selectGain(String name) {
        couchcraft$factor = VoiceGain.factor(name);
        System.out.println("MCVR_MIC gain=" + couchcraft$factor);
        return couchcraft$factor == 1 ? name : null;
    }

    @ModifyReturnValue(method = "read", at = @At("RETURN"), require = 0)
    private short[] couchcraft$adjustInput(short[] samples) {
        if (samples == null || samples.length == 0) return samples;
        couchcraft$peak = Math.max(couchcraft$peak, VoiceGain.apply(samples, couchcraft$factor));
        if (++couchcraft$count == 50 || couchcraft$count % 500 == 0) {
            System.out.println("MCVR_MIC frames=" + couchcraft$count + " peak=" + couchcraft$peak);
            couchcraft$peak = 0;
        }
        return samples;
    }
}
