package org.vivecraft.client_vr.provider.psvr2;

import java.util.Arrays;

/** Render-thread wall times, never GPU timestamps. One report per 300 intervals. */
final class FrameStats {
    private static final int WINDOW = 300;
    private final int[] intervals = new int[WINDOW];
    private final float[] report = new float[30];
    private long last, copy, submit, idle, headset, mirror;
    private int count, late, mirrors;
    private boolean batched, reduced;
    private int tvPhase, skipped, presents, limiterCalls, lastLimit, acquires;
    private long acquireNs, presentNs, limiterNs, pollNs, renderNs, intervalNs;

    int rate() { return hz; }

    boolean skipTV(boolean enabled, boolean tracked) {
        boolean next = hz > 60 && enabled;
        if (next != reduced) {
            reset();
            tvPhase = 0;
            reduced = next;
        }
        if (!next || !tracked) { tvPhase = 0; return false; }
        boolean skip = tvPhase != 0;
        tvPhase = (tvPhase + 1) % (hz / 30);
        if (skip && last != 0) skipped++;
        return skip;
    }

    void acquire(long ns) { if (last != 0) { acquireNs += ns; acquires++; } }
    void present(long ns) { if (last != 0) { presentNs += ns; presents++; } }
    void limit(long ns, int fps) {
        if (last != 0) { limiterNs += ns; limiterCalls++; lastLimit = fps; }
    }
    void poll(long ns) { if (last != 0) pollNs += ns; }
    void render(long ns) { if (last != 0) renderNs += ns; }
    private int hz = 60, gpuCount;
    private final int[] gpuRender = new int[WINDOW];
    private long gpuCopy;

    static long elapsedUs(long a, long b, int bits, double periodNs) {
        long ticks = (b - a) & (-1L >>> (64 - bits));
        double us = ticks * periodNs / 1000.0;
        return us >= 0 && us <= 60_000_000 ? Math.round(us) : -1;
    }

    void mode(int target) {
        if (target != 60 && target != 90 && target != 120) throw new IllegalArgumentException();
        hz = target;
        reduced = false;
        tvPhase = 0;
        reset();
    }

    void gpu(long renderUs, long copyUs) {
        if (last != 0 && gpuCount < WINDOW) {
            gpuRender[gpuCount++] = (int)renderUs;
            gpuCopy += copyUs;
        }
    }

    void reset() {
        last = copy = submit = idle = headset = mirror = 0;
        count = late = mirrors = gpuCount = 0;
        gpuCopy = 0;
        skipped = presents = limiterCalls = lastLimit = acquires = 0;
        acquireNs = presentNs = limiterNs = pollNs = renderNs = intervalNs = 0;
    }

    void mirror(long elapsed) {
        if (last != 0) {
            mirror += elapsed;
            mirrors++;
        }
    }

    float[] frame(boolean batch, long now, long recordNs, long submitNs, long idleNs, long headsetNs) {
        if (batch != batched || now <= last) reset();
        batched = batch;
        long delta = now - last;
        boolean first = last == 0;
        last = now;
        if (first) return null;
        intervals[count++] = (int) Math.min(delta / 1000, 60_000_000L);
        if (delta > Math.round(1_000_000_000.0 / hz)) late++;
        intervalNs += delta;
        copy += recordNs;
        submit += submitNs;
        idle += idleNs;
        headset += headsetNs;
        if (count < WINDOW) return null;
        Arrays.sort(intervals);
        report[0] = batch ? 1 : 0;
        report[1] = intervals[WINDOW / 2 - 1];
        report[2] = intervals[WINDOW * 95 / 100 - 1];
        report[3] = late;
        report[4] = copy / (WINDOW * 1000L);
        report[5] = submit / (WINDOW * 1000L);
        report[6] = idle / (WINDOW * 1000L);
        report[7] = headset / (WINDOW * 1000L);
        report[8] = mirrors == 0 ? 0 : mirror / (mirrors * 1000L);
        report[9] = mirrors;
        Runtime runtime = Runtime.getRuntime();
        long committed = runtime.totalMemory();
        report[10] = Math.max(0L, committed - runtime.freeMemory()) >> 20;
        report[11] = committed >> 20;
        report[12] = runtime.maxMemory() >> 20;
        report[13] = hz;
        report[14] = gpuCount;
        Arrays.sort(gpuRender, 0, gpuCount);
        report[15] = gpuCount == 0 ? 0 : gpuRender[(gpuCount - 1) / 2];
        report[16] = gpuCount == 0 ? 0 : gpuRender[(gpuCount * 95 + 99) / 100 - 1];
        report[17] = gpuCount == 0 ? 0 : gpuCopy / gpuCount;
        report[18] = reduced ? 1 : 0;
        // All stage means use the same denominator, including skipped TV updates.
        report[19] = acquireNs / (WINDOW * 1000L);
        report[20] = presentNs / (WINDOW * 1000L);
        report[21] = limiterNs / (WINDOW * 1000L);
        report[22] = pollNs / (WINDOW * 1000L);
        report[23] = renderNs / (WINDOW * 1000L);
        report[24] = skipped;
        report[25] = presents;
        report[26] = limiterCalls;
        report[27] = lastLimit;
        report[28] = intervalNs / (WINDOW * 1000L);
        report[29] = acquires;
        reset();
        last = now;
        return report;
    }
}
