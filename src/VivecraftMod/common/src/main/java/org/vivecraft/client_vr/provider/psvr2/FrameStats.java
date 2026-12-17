package org.vivecraft.client_vr.provider.psvr2;

import java.util.Arrays;

/** Render-thread wall times, never GPU timestamps. One report per 300 intervals. */
final class FrameStats {
    private static final int WINDOW = 300;
    private final int[] intervals = new int[WINDOW];
    private final float[] report = new float[13];
    private long last, copy, submit, idle, headset, mirror;
    private int count, late, mirrors;
    private boolean batched;

    void reset() {
        last = copy = submit = idle = headset = mirror = 0;
        count = late = mirrors = 0;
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
        if (delta > 16_666_667L) late++;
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
        reset();
        last = now;
        return report;
    }
}
