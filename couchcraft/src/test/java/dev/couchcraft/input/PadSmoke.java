package dev.couchcraft.input;

public final class PadSmoke {
    public static void check() throws Exception {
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
            System.out.println("PASS native P1 buttons, movement, touch tracking, lift and release");
        } finally {
            mask.setInt(null, 0);
            java.util.Arrays.fill(data, 0);
        }
    }
}
