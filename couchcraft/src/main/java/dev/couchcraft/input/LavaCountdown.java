package dev.couchcraft.input;

/** One host gesture per press. An uninterrupted hold avoids starting on a stray tap. */
final class LavaCountdown {
    enum Event { NONE, THREE, TWO, ONE, CANCEL, START }
    private int remaining;
    private long next;

    boolean counting() { return remaining > 0; }
    void reset() { remaining = 0; }

    Event frame(Gamepad pad, long now, boolean lobby) {
        if (!counting()) {
            if (pad.pressed(Gamepad.DPAD_RIGHT)) next = now + 600_000_000L;
            if (!pad.held(Gamepad.DPAD_RIGHT) || !lobby || now < next) return Event.NONE;
            pad.consume(Gamepad.DPAD_RIGHT);
            if (pad.held(Gamepad.B)) {
                pad.consume(Gamepad.B);
                return Event.CANCEL;
            }
            remaining = 3;
            next = now + 1_000_000_000L;
            return Event.THREE;
        }
        if (pad.pressed(Gamepad.B)) {
            pad.consume(Gamepad.B);
            reset();
            return Event.CANCEL;
        }
        if (now < next) return Event.NONE;
        next = now + 1_000_000_000L;
        return switch (--remaining) {
            case 2 -> Event.TWO;
            case 1 -> Event.ONE;
            default -> Event.START;
        };
    }
}
