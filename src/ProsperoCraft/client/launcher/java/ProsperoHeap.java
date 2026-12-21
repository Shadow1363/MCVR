// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

final class ProsperoHeap {
    static final List<String> LABELS = List.of("Compact  3 GB", "Standard  4 GB", "Extended  5 GB (experimental)",
        "High  6 GB (tested on PS5)", "Test  7 GB (experimental)", "Max  8 GB (tested on PS5 Pro)");
    private final Path saved, pending;
    private final int active;
    int selected;
    private boolean recovered;
    private String warning = "";

    ProsperoHeap(Path root, String status, long maxBytes) {
        saved = root.resolve("mcvr-heap.cfg");
        pending = root.resolve("mcvr-heap.boot");
        active = (int)(maxBytes >> 30);
        recovered = "recovered".equals(status);
        int requested = status != null && status.length() == 1 && status.charAt(0) >= '3'
            && status.charAt(0) <= '8' ? status.charAt(0) - '0' : 3;
        if (requested != active) recovered = true;
        try {
            if (recovered) {
                persist(0);
                Files.deleteIfExists(pending);
            } else if (requested > 3) {
                Files.move(pending, saved, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                selected = active - 3;
            }
        } catch (IOException failure) {
            warning = "Could not confirm preset. Check storage before restart.";
        }
    }

    // Persist all choices, including Compact after an interrupted boot.
    private void persist(int choice) throws IOException {
        Path tmp = Files.createTempFile(saved.getParent(), ".mcvr-heap-", ".tmp");
        try {
            Files.writeString(tmp, Integer.toString(choice + 3), StandardOpenOption.TRUNCATE_EXISTING);
            Files.move(tmp, saved, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }

    void save(int choice) throws IOException {
        if (choice < 0 || choice >= LABELS.size()) throw new IOException("Unknown memory preset");
        try {
            persist(choice);
            Files.deleteIfExists(pending);
        } catch (IOException failure) {
            warning = "Memory change failed. Check storage.";
            throw new IOException(warning, failure);
        }
        selected = choice;
        warning = "";
        recovered = false;
    }

    String detail() {
        if (!warning.isEmpty()) return warning;
        if (recovered) return "Startup interrupted or preset invalid. Restored 3 GB.";
        if (selected + 3 != active) return active + " GB active. Close and reopen MCVR to apply " + (selected + 3) + " GB.";
        return active + " GB active for all instances. Changes require restarting MCVR.";
    }
}
