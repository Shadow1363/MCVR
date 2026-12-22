package dev.couchcraft.sound;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayDeque;

/** Match each world event once per seat, even when another copy arrives several ticks late. */
public final class SoundCopies {
    private static final long MAX_DELAY = 350;
    private static final class Event {
        final long time;
        int seats;
        Event(long time, int seat) { this.time = time; this.seats = seat; }
    }
    private final Long2ObjectOpenHashMap<ArrayDeque<Event>> recent = new Long2ObjectOpenHashMap<>();
    private long cleanup;

    public boolean accept(long key, int slot, long now) {
        if (now - cleanup >= 1000) {
            cleanup = now;
            recent.values().removeIf(q -> now - q.getLast().time > MAX_DELAY);
        }
        var queue = recent.get(key);
        if (queue == null) {
            queue = new ArrayDeque<>();
            recent.put(key, queue);
        }
        while (!queue.isEmpty() && now - queue.getFirst().time > MAX_DELAY) queue.removeFirst();
        int seat = 1 << slot;
        for (var event : queue) {
            if ((event.seats & seat) != 0) continue;
            event.seats |= seat;
            return false;
        }
        if (queue.size() >= 32) queue.removeFirst();
        queue.addLast(new Event(now, seat));
        return true;
    }
}
