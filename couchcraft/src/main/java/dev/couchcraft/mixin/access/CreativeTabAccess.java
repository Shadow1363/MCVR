package dev.couchcraft.mixin.access;

import java.util.Collection;
import java.util.Set;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreativeModeTab.class)
public interface CreativeTabAccess {
    @Accessor("displayItems") void couchcraft$items(Collection<ItemStack> items);
    @Accessor("displayItemsSearchTab") Set<ItemStack> couchcraft$searchItems();
    @Accessor("displayItemsSearchTab") void couchcraft$searchItems(Set<ItemStack> items);
}
