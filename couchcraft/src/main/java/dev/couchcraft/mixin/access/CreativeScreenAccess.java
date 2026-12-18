package dev.couchcraft.mixin.access;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeScreenAccess {
    @Accessor("searchBox") EditBox couchcraft$search();
    @Invoker("refreshSearchResults") void couchcraft$refresh();

    @Accessor("selectedTab") static CreativeModeTab couchcraft$selected() { throw new AssertionError(); }
    @Accessor("selectedTab") static void couchcraft$select(CreativeModeTab tab) { throw new AssertionError(); }
    @Accessor("CONTAINER") static SimpleContainer couchcraft$grid() { throw new AssertionError(); }
    @Mutable @Accessor("CONTAINER") static void couchcraft$grid(SimpleContainer grid) { throw new AssertionError(); }
}
