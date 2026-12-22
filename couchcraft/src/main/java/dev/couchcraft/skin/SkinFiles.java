package dev.couchcraft.skin;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.Locale;
import java.util.regex.Pattern;

// OfflineSkins' cachedImages/skins/<profile>.png convention. See OfflineSkins-MIT.txt.
public final class SkinFiles {
    private static final int LIMIT = 512 * 1024;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    public static Path local(Path dir, String name) {
        if (!NAME.matcher(name).matches()) throw new IllegalArgumentException("Invalid skin name");
        Path exact = dir.resolve(name + ".png");
        return Files.isRegularFile(exact) ? exact : dir.resolve(name.toLowerCase(Locale.ROOT) + ".png");
    }

    public static byte[] read(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(LIMIT + 1);
        ByteBuffer head = ByteBuffer.wrap(bytes);
        if (bytes.length < 33 || bytes.length > LIMIT || head.getLong() != 0x89504e470d0a1a0aL
                || head.getInt() != 13 || head.getInt() != 0x49484452 || head.getInt() != 64
                || (head.getInt(20) != 64 && head.getInt(20) != 32)) {
            throw new IOException("Expected a 64x64 or 64x32 skin PNG");
        }
        return bytes;
    }

    public static void save(Path path, byte[] data) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "skin-", ".tmp");
        try {
            Files.write(temp, data);
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
