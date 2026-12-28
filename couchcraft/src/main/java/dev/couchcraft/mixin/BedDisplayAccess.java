package dev.couchcraft.mixin;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface BedDisplayAccess {
    @Invoker("setBillboardConstraints")
    void mcvr$billboard(Display.BillboardConstraints mode);
}
