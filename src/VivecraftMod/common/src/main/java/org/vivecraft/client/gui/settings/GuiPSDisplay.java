package org.vivecraft.client.gui.settings;

import org.vivecraft.client.gui.framework.VROptionLayout;
import net.minecraft.client.gui.screens.Screen;
import org.vivecraft.client.gui.framework.screens.GuiVROptionsBase;
import org.vivecraft.client_vr.settings.VRSettings.VrOptions;

public final class GuiPSDisplay extends GuiVROptionsBase {
    public GuiPSDisplay(Screen previous) { super(previous); }

    @Override public void init() {
        int rate = org.vivecraft.client_vr.ClientDataHolderVR.getInstance().vr instanceof
            org.vivecraft.client_vr.provider.psvr2.PSVR2 ps ? ps.activeRate() : 0;
        this.vrTitle = "vivecraft.options.screen.psvr." + rate;
        super.init(new VrOptions[]{
            VrOptions.PSVR_NEXT90, VrOptions.PSVR_TRY120,
            VrOptions.PSVR_LSFG, VrOptions.PSVR_LSFG4,
            VrOptions.PSVR_FPS, VrOptions.PSVR_ADAPTIVE,
            VrOptions.PSVR_GPU, VrOptions.PSVR_SLOW_TV
        }, true);
        super.addDefaultButtons();
    }

    @Override protected void actionPerformed(net.minecraft.client.gui.components.AbstractWidget widget) {
        this.reinit = true;
    }
}
