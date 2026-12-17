// SPDX-License-Identifier: LGPL-3.0-or-later
package org.vivecraft.client_vr.provider.psvr2;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Optional integration. Resolve the hook once, sample its result for each eye. */
public final class VitrailGui {
    private VitrailGui() {}
    private static MethodHandle find() {
        try {
            Class<?> chain = Class.forName("dev.vitrail.render.PackChain", false, VitrailGui.class.getClassLoader());
            return MethodHandles.publicLookup().findStatic(chain, "drawingPack", MethodType.methodType(boolean.class));
        } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
            return null;
        }
    }

    private static MethodHandle drawing = find();

    public static boolean active() {
        if (drawing == null) return false;
        try {
            return (boolean) drawing.invokeExact();
        } catch (Throwable failure) {
            if (failure instanceof VirtualMachineError fatal) throw fatal;
            if (failure instanceof ThreadDeath exit) throw exit;
            drawing = null;
            return false;
        }
    }
}
