package dev.couchcraft.input;

import java.util.ArrayList;
import java.util.List;

/** Gain profiles for the selected PS5 input. Do not change mute or activation. */
public final class VoiceGain {
    private VoiceGain() {}
    public static final String LOW = "PS5 mic +12 dB";
    public static final String HIGH = "PS5 mic +24 dB";
    public static int factor(String name) {
        return LOW.equals(name) ? 4 : HIGH.equals(name) ? 16 : 1;
    }
    public static List<String> profiles(List<String> devices) {
        if (devices == null || devices.stream().noneMatch(s -> s != null && s.startsWith("PS5 system microphone"))) return devices;
        var result = new ArrayList<>(devices);
        if (!result.contains(LOW)) result.add(LOW);
        if (!result.contains(HIGH)) result.add(HIGH);
        return result;
    }
    public static int apply(short[] pcm, int factor) {
        int peak = 0;
        for (int i=0; i<pcm.length; i++) {
            int v = Math.clamp(pcm[i] * factor, Short.MIN_VALUE, Short.MAX_VALUE);
            pcm[i] = (short)v;
            peak = Math.max(peak, Math.abs(v));
        }
        return peak;
    }
}
