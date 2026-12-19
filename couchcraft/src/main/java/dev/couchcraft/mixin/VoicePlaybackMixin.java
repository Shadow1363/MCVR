package dev.couchcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.couchcraft.context.Couch;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** An audio worker can run while Minecraft's fields point at the guest loading screen. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.AudioChannel", remap = false)
abstract class VoicePlaybackMixin {
    @ModifyExpressionValue(method = {"run", "writeToSpeaker"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Minecraft;level:Lnet/minecraft/client/multiplayer/ClientLevel;"), require = 0)
    private ClientLevel couchcraft$voiceLevel(ClientLevel live) {
        var primary = Couch.voicePlayer();
        return primary == null ? live : (ClientLevel)primary.level();
    }

    @ModifyExpressionValue(method = "run", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;"), require = 0)
    private LocalPlayer couchcraft$voicePlayer(LocalPlayer live) {
        var primary = Couch.voicePlayer();
        return primary == null ? live : primary;
    }
}
