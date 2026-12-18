package dev.couchcraft.mixin;

import dev.couchcraft.skin.CouchSkins;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void couchcraft$localSkin(CallbackInfoReturnable<PlayerSkin> result) {
        PlayerSkin skin = CouchSkins.lookup(((PlayerInfo)(Object)this).getProfile());
        if (skin != null) result.setReturnValue(skin);
    }
}
