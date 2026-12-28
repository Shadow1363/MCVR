/* SPDX-License-Identifier: GPL-3.0-or-later */
import java.nio.file.Files;
import java.nio.file.Path;

// The native worker defines only this class from memory before resolving run().
public final class BootstrapIsolationTest extends ClassLoader {
    private BootstrapIsolationTest() { super(getPlatformClassLoader()); }

    public static void main(String[] args) throws Exception {
        byte[] data = Files.readAllBytes(Path.of(args[0]));
        var isolated = new BootstrapIsolationTest();
        Class<?> entry = isolated.defineClass("HelloLts", data, 0, data.length);
        Class.forName(entry.getName(), true, isolated);
        var run = entry.getDeclaredMethod("run");
        if (run.getReturnType() != int.class || !java.lang.reflect.Modifier.isStatic(run.getModifiers()))
            throw new AssertionError("Worker needs static run()I");
        System.out.println("PASS single-class Java 17 worker startup");
    }
}
