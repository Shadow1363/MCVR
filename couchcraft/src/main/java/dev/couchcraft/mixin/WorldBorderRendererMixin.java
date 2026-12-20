package dev.couchcraft.mixin;

import dev.couchcraft.context.PlayerContext;
import net.minecraft.client.renderer.WorldBorderRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WorldBorderRenderer.class)
abstract class WorldBorderRendererMixin {
    // Vanilla registers a reloadable forcefield at startup. A second registration closes
    // the live texture and replaces it with one that won't load until the next reload.
    // Every viewport already looks up the same key in prepare(). Keep its private buffers.
    @Redirect(method = "<init>", require = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/texture/TextureManager;register(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/renderer/texture/AbstractTexture;)V"))
    private void couchcraft$shareForcefield(TextureManager manager, Identifier id, AbstractTexture texture) {
        if (WorldBorderRenderer.FORCEFIELD_LOCATION.equals(id) && PlayerContext.buildingGuestRenderer()) return;
        manager.register(id, texture);
    }
}
