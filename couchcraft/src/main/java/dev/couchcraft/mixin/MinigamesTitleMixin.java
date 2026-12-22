package dev.couchcraft.mixin;

import dev.couchcraft.gui.MinigamesScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class MinigamesTitleMixin extends Screen {
    protected MinigamesTitleMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void mcvr$minigames(CallbackInfo ci) {
        if (!Boolean.getBoolean("mcvr.minigames")) return;
        for (var child : children()) {
            if (child instanceof Button play && play.getMessage().getContents() instanceof TranslatableContents t
                    && t.getKey().equals("menu.singleplayer") && play.getWidth() >= 160) {
                int half = (play.getWidth() - 4) / 2;
                play.setWidth(half);
                var games = Button.builder(Component.literal("Minigames"),
                    b -> minecraft.gui.setScreen(new MinigamesScreen(this)))
                    .bounds(play.getX() + half + 4, play.getY(), half, play.getHeight()).build();
                games.active = play.active;
                addRenderableWidget(games);
                return;
            }
        }
    }
}
