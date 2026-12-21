package dev.couchcraft.mixin;

import dev.couchcraft.context.Couch;
import dev.couchcraft.context.MinigameCatalog;
import dev.couchcraft.gui.MinigameSettingsScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class MinigamePauseMixin extends Screen {
    protected MinigamePauseMixin(Component title){super(title);}
    @Inject(method="init",at=@At("TAIL"))
    private void mcvr$settings(CallbackInfo ci){
        if(!Boolean.getBoolean("mcvr.minigames") || Couch.isGuestActive()
            || !((PauseScreen)(Object)this).showsPauseMenu()) return;
        var server=minecraft.getSingleplayerServer();
        if(server==null)return;
        var lobby=((MinigameCatalog.Access)server).mcvr$lobby();
        if(lobby==null)return;
        addRenderableWidget(Button.builder(Component.literal("Minigame settings"),b->{
            minecraft.gui.setScreen(new MinigameSettingsScreen(this,lobby.game(),lobby.values(),values->{
                minecraft.gui.setScreen(null);
                server.execute(()->{
                    boolean ok=lobby.game().apply(server,values);
                    minecraft.execute(()->{
                        if(minecraft.getSingleplayerServer()==server && minecraft.player!=null)
                            minecraft.player.sendOverlayMessage(Component.literal(ok?"Minigame settings applied":"Lobby closed. Settings unchanged."));
                    });
                });
            }));
        }).bounds(width/2-90,4,180,20).build());
    }
}
