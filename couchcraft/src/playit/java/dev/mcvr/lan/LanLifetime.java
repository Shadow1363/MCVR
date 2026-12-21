package dev.mcvr.lan;

import java.util.function.IntFunction;

/** Called once per host frame, including when the world is paused. */
public final class LanLifetime {
    private Object owner;
    private int port;
    private Runnable stop;
    public void update(Object world, int published, IntFunction<Runnable> open) {
        if (world == null || published < 1 || published > 65535) {
            close();
        } else if (owner != world || published != port) {
            close();
            stop = open.apply(published);
            owner = world;
            port = published;
        }
    }
    public void close() {
        if (stop != null) stop.run();
        owner = null;
        stop = null;
        port = 0;
    }
}
