package dev.couchcraft.mixin.access;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SkinTextureDownloader.class)
public interface SkinInvoker {
    @Invoker("processLegacySkin")
    static NativeImage normalize(NativeImage image, String source) {
        throw new AssertionError();
    }
}
