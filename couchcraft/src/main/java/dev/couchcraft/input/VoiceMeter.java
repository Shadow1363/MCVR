package dev.couchcraft.input;

import java.util.Arrays;

/** Observe the unmodified OpenAL frames. Never retain or log audio samples. */
public final class VoiceMeter {
    private int frames, peak, silent, repeated, previous;
    private long energy, samples, lastRead, maxGap;
    private boolean priorSignal;

    public static String device(String selected) {
        // Users may still have one of Test 64's synthetic profiles saved.
        return "PS5 mic +12 dB".equals(selected) || "PS5 mic +24 dB".equals(selected)
            ? null : selected;
    }

    public String measure(short[] pcm) {
        return measure(pcm, System.nanoTime());
    }

    public String measure(short[] pcm, long now) {
        if (pcm == null || pcm.length == 0) return null;
        if (lastRead != 0) maxGap = Math.max(maxGap, now - lastRead);
        lastRead = now;
        int max = 0;
        for (int value : pcm) {
            max = Math.max(max, Math.abs(value));
            energy += (long)value * value;
        }
        int signature = Arrays.hashCode(pcm);
        if (max == 0) silent++;
        else if (priorSignal && signature == previous) repeated++;
        priorSignal = max != 0;
        previous = signature;
        samples += pcm.length;
        peak = Math.max(peak, max);
        if (++frames != 50 && frames % 500 != 0) return null;
        String line = "MCVR_MIC rawFrames=" + frames + " peak=" + peak
            + " rms=" + (int)Math.sqrt((double)energy / samples)
            + " silent=" + silent + " repeated=" + repeated + " maxReadGapMs=" + maxGap / 1_000_000;
        peak = silent = repeated = 0;
        samples = energy = maxGap = 0;
        return line;
    }
}
