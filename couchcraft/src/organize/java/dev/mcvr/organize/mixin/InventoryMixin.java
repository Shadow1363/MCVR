package dev.mcvr.organize.mixin;

import dev.mcvr.organize.InventorySort;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryMixin extends Screen {
    protected InventoryMixin(Component title) { super(title); }
    @Shadow protected abstract ScreenPosition getRecipeBookButtonPosition();
    @Unique private Button organiz$button;
    @Unique private InventorySort organiz$sort;

    @Inject(method = "init", at = @At("TAIL"))
    private void organiz$init(CallbackInfo ci) {
        organiz$sort = null;
        var book = getRecipeBookButtonPosition();
        organiz$button = addRenderableWidget(Button.builder(Component.literal("Sort"), b -> {
            var menu = ((InventoryScreen)(Object)this).getMenu();
            if (menu.getCarried().isEmpty() && organiz$sort == null && minecraft.player != null &&
                    minecraft.player.containerMenu == menu && !minecraft.player.isSpectator()) {
                organiz$sort = new InventorySort(menu);
                b.active = false;
            }
        }).bounds(book.x()+22, book.y(), 40, 18).build());
        organiz$button.setTooltip(Tooltip.create(Component.literal("Sort using your Organiz Inventory settings in Mod Menu")));
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void organiz$tick(CallbackInfo ci) {
        if (organiz$button == null) return;
        var book = getRecipeBookButtonPosition();
        organiz$button.setPosition(book.x()+22, book.y());
        if (organiz$sort != null && !organiz$sort.advance(minecraft)) organiz$sort = null;
        organiz$button.active = organiz$sort == null && ((InventoryScreen)(Object)this).getMenu().getCarried().isEmpty();
    }
}
