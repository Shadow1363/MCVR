package dev.couchcraft.mixin.access;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerAccess {
	@Accessor("leftPos") int couchcraft$left();
	@Accessor("topPos") int couchcraft$top();
}
