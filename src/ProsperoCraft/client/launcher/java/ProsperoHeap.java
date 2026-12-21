// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

final class ProsperoHeap {
    static final List<Integer> SIZES = List.of(3,5,6,7,8,10);
    static final List<String> LABELS = SIZES.stream().map(gb -> switch(gb) {
        case 3 -> "Compact  3 GB";
        case 6 -> "High  6 GB (tested on PS5)";
        case 8 -> "Default  8 GB (tested on PS5 Pro)";
        default -> "Test  " + gb + " GB (experimental)";
    }).toList();
    private final Path saved, pending;
    private final int active;
    int selected;
    private boolean recovered;
    private String warning = "";

    ProsperoHeap(Path root, String status, long maxBytes) {
        saved = root.resolve("mcvr-heap.cfg");
        pending = root.resolve("mcvr-heap.boot");
        active = (int)(maxBytes >> 30);
        recovered = !SIZES.contains(active) || !Integer.toString(active).equals(status);
        try {
            if (recovered) {
                persist(0);
                Files.deleteIfExists(pending);
            } else if (active > 3) {
                selected = SIZES.indexOf(active);
                if (active == 8 && !Files.readString(pending).equals("8")) {
                    persist(selected);
                    Files.deleteIfExists(pending);
                } else {
                    Files.move(pending, saved, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException failure) {
            warning = "Could not confirm preset. Check storage before restart.";
        }
    }

    // Persist all choices, including Compact after an interrupted boot.
    private void persist(int choice) throws IOException {
        Path tmp = Files.createTempFile(saved.getParent(), ".mcvr-heap-", ".tmp");
        try {
            Files.writeString(tmp, Integer.toString(SIZES.get(choice)), StandardOpenOption.TRUNCATE_EXISTING);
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
        if (SIZES.get(selected) != active) return active + " GB active. Close and reopen MCVR to apply " + (SIZES.get(selected)) + " GB.";
        if (active == 10) return "10 GB test active. Switch to 8 GB if gameplay is unstable.";
        return active + " GB active for all instances. Changes require restarting MCVR.";
    }
}
