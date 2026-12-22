package dev.couchcraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "dev.vitrail.render.FrameState", remap = false)
public interface VitrailFrameAccess {
    @Accessor("oldHandLight") boolean couchcraft$oldHandLight();
}
