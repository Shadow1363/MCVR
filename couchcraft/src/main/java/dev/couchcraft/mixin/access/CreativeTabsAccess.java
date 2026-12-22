package dev.couchcraft.mixin.access;

import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreativeModeTabs.class)
public interface CreativeTabsAccess {
    @Accessor("CACHED_PARAMETERS") static ItemDisplayParameters couchcraft$params() { throw new AssertionError(); }
    @Accessor("CACHED_PARAMETERS") static void couchcraft$params(ItemDisplayParameters value) { throw new AssertionError(); }
}
