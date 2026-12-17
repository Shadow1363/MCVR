package org.vivecraft.client.gui.settings;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.vivecraft.client_vr.provider.psvr2.PSVR2;
import org.vivecraft.client_vr.VRState;
import org.vivecraft.client.gui.framework.screens.GuiVROptionsBase;
import org.vivecraft.client_vr.settings.VRSettings.VrOptions;

public final class GuiPSFeedback extends GuiVROptionsBase {
    public GuiPSFeedback(Screen previous) { super(previous); }

    @Override public void init() {
        this.vrTitle = "vivecraft.options.screen.psfeedback";
        super.init(new VrOptions[]{
            VrOptions.PSVR_HIT, VrOptions.PSVR_BLAST,
            VrOptions.PSVR_BOW, VrOptions.PSVR_CROSSBOW,
            VrOptions.PSVR_MINING, VrOptions.PSVR_FISH,
            VrOptions.PSVR_HEART, VrOptions.PSVR_THUNDER,
            VrOptions.PSVR_WATER, VrOptions.PSVR_GAZE
        }, true);
        unavailable("psfixed", width / 2 - 155);
        unavailable("psdynamic", width / 2 + 5);
        Button test = Button.builder(Component.translatable("vivecraft.options.pstest"), b -> {
            int rc = this.dataHolder.vr instanceof PSVR2 ps ? ps.testHeadset() : -1;
            b.setMessage(Component.translatable(rc == 0 ? "vivecraft.options.pssent" :
                rc == -2 ? "vivecraft.options.pswait" : "vivecraft.options.psfailed", rc));
        }).bounds(width / 2 - 100, height / 6 + 130, 200, 20).build();
        test.active = VRState.VR_RUNNING && this.dataHolder.vr instanceof PSVR2;
        addRenderableWidget(test);
        super.addDefaultButtons();
    }

    private void unavailable(String key, int x) {
        Button button = Button.builder(Component.translatable("vivecraft.options." + key), b -> {})
            .bounds(x, height / 6 + 106, 150, 20).build();
        button.active = false;
        addRenderableWidget(button);
    }
}
