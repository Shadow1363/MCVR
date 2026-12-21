package dev.couchcraft.context;

/** Count active frame time only. A stalled frame cannot consume the entire grace period. */
final class JoinDelay {
    private static final long SECOND = 1_000_000_000L;
    private long previous, remaining = 10 * SECOND;
    private boolean sampling;

    void reset() {
        remaining = 10 * SECOND;
        sampling = false;
    }

    boolean ready() { return remaining == 0; }

    int update(long now, boolean loaded, boolean paused) {
        if (!loaded) {
            reset();
            return -1;
        }
        if (sampling && !paused) {
            long elapsed = Math.clamp(now - previous, 0L, SECOND / 4);
            remaining = Math.max(0L, remaining - elapsed);
        }
        previous = now;
        sampling = !paused;
        return (int)((remaining + SECOND - 1) / SECOND);
    }
}
