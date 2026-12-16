package org.vivecraft.client.gui.settings;

import net.minecraft.client.gui.screens.Screen;
import org.vivecraft.client.gui.framework.screens.GuiVROptionsBase;
import org.vivecraft.client_vr.settings.VRSettings.VrOptions;

public final class GuiPSVRSettings extends GuiVROptionsBase {
    public GuiPSVRSettings(Screen previous) { super(previous); }

    @Override public void init() {
        this.vrTitle = "vivecraft.options.screen.psvr";
        super.init(new VrOptions[]{
            VrOptions.PSVR_EYE, VrOptions.PSVR_INVENTORY,
            VrOptions.PSVR_REACH, VrOptions.HUD_WRIST_OFFSET,
            VrOptions.PSVR_PITCH, VrOptions.PSVR_DEADZONE,
            VrOptions.PSVR_RUMBLE, VrOptions.TOUCH_HOTBAR
        }, true);
        super.addDefaultButtons();
    }
}
