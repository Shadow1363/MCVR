package dev.mcvr.lan;

import java.io.IOException;
import java.net.BindException;

public final class LanBinding {
    private LanBinding() {}

    @FunctionalInterface
    public interface Listener {
        int open(int port) throws IOException;
    }

    public static int start(int requested, Listener listener) throws IOException {
        try {
            int actual;
            try {
                actual = listener.open(requested);
            } catch (BindException denied) {
                if (requested <= 0) throw denied;
                System.err.println("[MCVR] LAN bind rejected port=" + requested + " retry=system");
                actual = listener.open(0);
            }
            System.err.println("[MCVR] LAN listening requested=" + requested + " actual=" + actual);
            return actual;
        } catch (IOException failure) {
            System.err.println("[MCVR] LAN bind failed requested=" + requested + " error=" + failure);
            throw failure;
        }
    }
}
