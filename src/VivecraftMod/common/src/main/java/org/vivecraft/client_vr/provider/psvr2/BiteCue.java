package org.vivecraft.client_vr.provider.psvr2;

/** Two short pulses separated by a silent interval. Sample once per VR frame. */
final class BiteCue {
    private long start;
    private int phase;
    private boolean active;

    void begin(long now) {
        start = now;
        active = true;
        phase = 0;
    }

    void reset() {
        active = false;
        phase = 0;
    }

    int phase(long now) {
        if (!active) return 0;
        long elapsed = now - start;
        if (elapsed < 0 || elapsed >= 360_000_000L) {
            reset();
            return 0;
        }
        return elapsed < 130_000_000L ? 1 : elapsed < 230_000_000L ? 0 : 2;
    }

    boolean startPulse(int current) {
        boolean edge = current != 0 && current != phase;
        phase = current;
        return edge;
    }
}
