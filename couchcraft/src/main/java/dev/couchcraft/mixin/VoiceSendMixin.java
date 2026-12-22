package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.MicThread", remap = false)
abstract class VoiceSendMixin {
    @Unique private int couchcraft$sent, couchcraft$failed;

    @ModifyExpressionValue(method = "sendAudioPacket", at = @At(value = "INVOKE",
            target = "Lde/maxhenkel/voicechat/voice/client/ClientVoicechatConnection;sendToServer(Lde/maxhenkel/voicechat/voice/common/NetworkMessage;)Z"), require = 0)
    private boolean couchcraft$voiceResult(boolean ok) {
        int count = ok ? ++couchcraft$sent : ++couchcraft$failed;
        if (count == 1 || count % 250 == 0)
            System.out.println("MCVR_MIC sendOk=" + couchcraft$sent + " sendFailed=" + couchcraft$failed);
        return ok;
    }
}
