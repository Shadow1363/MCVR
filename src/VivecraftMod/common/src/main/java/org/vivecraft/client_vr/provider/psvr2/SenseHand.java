package org.vivecraft.client_vr.provider.psvr2;

/** Physical Sense state. The JNI array has the head followed by left and right hands. */
final class SenseHand {
    static final int TRIGGER = 1, GRIP = 2, CROSS = 4, CIRCLE = 8, SQUARE = 16,
        TRIANGLE = 32, MENU = 64, STICK = 128;
    static final int FRAME = 29;
    final int offset;
    boolean tracked;
    float x, y, deadzone = .18f;
    private int blocked, buttons;
    private boolean centered;
    private int context = -1;

    SenseHand(int side) {
        offset = 7 + 11 * side;
    }

    void update(float[] data, boolean enabled, int mode, boolean suppress) {
        boolean valid = enabled && data[offset] == 1;
        int raw = valid ? (int) data[offset + 8] : 0;
        if (!tracked || !valid || context != mode || suppress) {
            // Never turn a held trigger into a new click when a menu opens or tracking resumes.
            blocked = raw;
            gripHeld = slotGrip = false;
            centered = false;
        }
        tracked = valid;
        context = mode;
        blocked &= raw;
        buttons = raw & ~blocked;
        float sx = valid ? data[offset + 9] : 0;
        float sy = valid ? data[offset + 10] : 0;
        float radius = (float) Math.hypot(sx, sy);
        if (radius <= deadzone) centered = true;
        float scale = centered && radius > deadzone ? Math.min(1f, (radius - deadzone) / (1f - deadzone)) / radius : 0;
        x = sx * scale;
        y = sy * scale;
    }

    private boolean gripHeld, slotGrip;

    // Choose once per squeeze. Moving over the wrist or a ladder while
    // cycling slots must not turn the same squeeze into an interaction.
    boolean routeGrip(boolean world, boolean enabled, boolean reserved) {
        boolean held = world && down(GRIP);
        if (!held || !gripHeld) slotGrip = held && enabled && !reserved;
        gripHeld = held;
        return slotGrip;
    }

    private boolean arrowTrigger;

    // A held trigger must never become Attack or Use after a draw is cancelled.
    void routeArrow(boolean arrow) {
        if (arrowTrigger != arrow) {
            blocked |= buttons & TRIGGER;
            buttons &= ~TRIGGER;
            arrowTrigger = arrow;
        }
    }

    boolean down(int mask) {
        return (buttons & mask) != 0;
    }
}
