package org.vivecraft.client.gui.settings;

import org.vivecraft.client.gui.framework.VROptionLayout;
import net.minecraft.client.gui.screens.Screen;
import org.vivecraft.client.gui.framework.screens.GuiVROptionsBase;
import org.vivecraft.client_vr.settings.VRSettings.VrOptions;

public final class GuiPSVRSettings extends GuiVROptionsBase {
    public GuiPSVRSettings(Screen previous) { super(previous); }

    @Override public void init() {
        if (org.vivecraft.client_vr.provider.psvr2.PSVR2.quest()) {
            this.vrTitle = "vivecraft.options.screen.quest";
            super.init(new VrOptions[]{
                VrOptions.PSVR_INVENTORY, VrOptions.PSVR_REACH,
                VrOptions.HUD_WRIST_OFFSET, VrOptions.TOUCH_HOTBAR,
                VrOptions.PSVR_DEADZONE,
                VrOptions.PSVR_RUMBLE, VrOptions.PSVR_FPS, VrOptions.PSVR_SEATED, VrOptions.PSVR_GRIP_HOTBAR
            }, true);
            super.addDefaultButtons();
            return;
        }
        int rate = org.vivecraft.client_vr.ClientDataHolderVR.getInstance().vr instanceof
            org.vivecraft.client_vr.provider.psvr2.PSVR2 ps ? ps.activeRate() : 0;
        this.vrTitle = "vivecraft.options.screen.psvr." + rate;
        super.init(new VrOptions[]{
            VrOptions.PSVR_EYE, VrOptions.PSVR_INVENTORY,
            VrOptions.PSVR_REACH, VrOptions.HUD_WRIST_OFFSET,
            VrOptions.PSVR_PITCH, VrOptions.PSVR_DEADZONE,
            VrOptions.PSVR_RUMBLE, VrOptions.TOUCH_HOTBAR
        }, true);
        super.init(new VROptionLayout[]{
            new VROptionLayout(GuiPSFeedback.class, VROptionLayout.Position.POS_LEFT, 4f, true,
                "vivecraft.options.screen.psfeedback.button"),
            new VROptionLayout(VrOptions.PSVR_BATCH, VROptionLayout.Position.POS_RIGHT, 4f, true, null),
            new VROptionLayout(GuiPSDisplay.class, VROptionLayout.Position.POS_LEFT, 5f, true,
                "vivecraft.options.screen.psdisplay.button"),
            new VROptionLayout(VrOptions.PSVR_SEATED, VROptionLayout.Position.POS_RIGHT, 5f, true, null),
            new VROptionLayout(VrOptions.PSVR_GRIP_HOTBAR, VROptionLayout.Position.POS_CENTER, 6f, true, null)
        }, false);
        super.addDefaultButtons();
    }
}
