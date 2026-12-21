package dev.couchcraft.input;

public final class PadSmoke {
    public static void check() throws Exception {
        var spectator = new net.minecraft.client.gui.components.spectator.SpectatorGui(null);
        var abilities = new net.minecraft.world.entity.player.Abilities();
        float speed = abilities.getFlyingSpeed();
        PadController.spectatorScroll(spectator, abilities, 1);
        if (spectator.isMenuActive() || abilities.getFlyingSpeed() <= speed) throw new AssertionError();
        for (int i = 0; i < 64; i++) PadController.spectatorScroll(spectator, abilities, -1);
        if (abilities.getFlyingSpeed() != 0F) throw new AssertionError();
        for (int i = 0; i < 64; i++) PadController.spectatorScroll(spectator, abilities, 1);
        if (abilities.getFlyingSpeed() != 0.2F) throw new AssertionError();
        System.out.println("PASS spectator bumpers with closed menu and flight speed bounds");
        var field = ConsolePads.class.getDeclaredField("samples");
        var mask = ConsolePads.class.getDeclaredField("mask");
        field.setAccessible(true);
        mask.setAccessible(true);
        float[] data = (float[])field.get(null);
        try {
            mask.setInt(null, 1);
            var pad = new Gamepad(1, 0, "DualSense");
            java.util.Arrays.fill(data, 1, 5, 128);
            data[0] = 0x104004;
            data[2] = 0;
            data[6] = 255;
            data[7] = 1;
            data[8] = 400;
            data[9] = 300;
            pad.update();
            if (!pad.pressed(Gamepad.A) || !pad.held(Gamepad.RT) || !pad.pressed(Gamepad.R3)
                    || !pad.held(Gamepad.BACK) || pad.leftY() != -1 || pad.touchDX != 0) throw new AssertionError();
            data[8] += 15;
            data[9] -= 10;
            pad.update();
            if (pad.pressed(Gamepad.R3) || pad.touchDX != 15 || pad.touchDY != -10) throw new AssertionError();
            data[0] = data[6] = data[7] = 0;
            pad.update();
            if (!pad.released(Gamepad.RT) || pad.touchDX != 0 || pad.touchDY != 0) throw new AssertionError();
            var timer = new LavaCountdown();
            data[0] = 32; pad.update();
            assert timer.frame(pad, 0, true) == LavaCountdown.Event.NONE;
            data[0] = 0; pad.update();
            assert timer.frame(pad, 200_000_000L, true) == LavaCountdown.Event.NONE;
            data[0] = 32; pad.update();
            assert timer.frame(pad, 1_000_000_000L, false) == LavaCountdown.Event.NONE;
            pad.update();
            assert timer.frame(pad, 1_599_999_999L, true) == LavaCountdown.Event.NONE;
            assert timer.frame(pad, 1_600_000_000L, false) == LavaCountdown.Event.NONE;
            assert timer.frame(pad, 1_600_000_000L, true) == LavaCountdown.Event.THREE;
            assert !pad.held(Gamepad.DPAD_RIGHT);
            assert timer.frame(pad, 2_600_000_000L, true) == LavaCountdown.Event.TWO;
            data[0] = 0x2000; pad.update();
            assert timer.frame(pad, 3_600_000_000L, true) == LavaCountdown.Event.CANCEL;
            assert !pad.pressed(Gamepad.B) && !timer.counting();
            data[0] = 32; pad.update();
            assert timer.frame(pad, 0, true) == LavaCountdown.Event.NONE;
            pad.update();
            assert timer.frame(pad, 600_000_000L, true) == LavaCountdown.Event.THREE;
            assert timer.frame(pad, 1_600_000_000L, true) == LavaCountdown.Event.TWO;
            assert timer.frame(pad, 2_600_000_000L, true) == LavaCountdown.Event.ONE;
            assert timer.frame(pad, 3_600_000_000L, true) == LavaCountdown.Event.START;
            pad.update();
            assert timer.frame(pad, 4_600_000_000L, true) == LavaCountdown.Event.NONE;
            System.out.println("PASS Lava Rises hold threshold, lobby gate, cancel, single start");
            System.out.println("PASS native P1 buttons, movement, touch tracking, lift and release");
        } finally {
            mask.setInt(null, 0);
            java.util.Arrays.fill(data, 0);
        }
    }
}
