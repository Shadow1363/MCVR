package dev.couchcraft.net;

import dev.couchcraft.context.Couch;
import dev.couchcraft.input.ConsolePads;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;

/** Two viewports share one resource manager. Only P1 can authorize a download. */
public final class GuestPacks {
	private GuestPacks() {}

	public static boolean matches(String requested, String active, boolean loaded, boolean removed) {
		return loaded && !removed && requested.matches("[0-9a-fA-F]{40}") && requested.equalsIgnoreCase(active);
	}

	// The 26.3 pack list and activation enum are private. Fail closed on version changes.
	private static Object field(Object target, String name) throws ReflectiveOperationException {
		var field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(target);
	}

	private static boolean loaded(Minecraft mc, String hash) {
		try {
			var manager = field(mc.getDownloadedPackSource(), "manager");
			for (Object entry : (List<?>)field(manager, "packs")) {
				if (matches(hash, String.valueOf(field(entry, "hash")),
						"ACTIVE".equals(String.valueOf(field(entry, "activationStatus"))),
						field(entry, "removalReason") != null)) return true;
			}
		} catch (ReflectiveOperationException | RuntimeException unavailable) {
			ConsolePads.note("Guest pack state unavailable");
		}
		return false;
	}

	public static void respond(Minecraft mc, Connection guest, ClientboundResourcePackPushPacket pack) {
		if (!guest.isConnected() || Couch.byConnection(guest) == null) return;
		if (loaded(mc, pack.hash())) {
			ConsolePads.note("Guest shared active pack");
			for (Action action : List.of(Action.ACCEPTED, Action.DOWNLOADED, Action.SUCCESSFULLY_LOADED))
				guest.send(new ServerboundResourcePackPacket(pack.id(), action));
		} else {
			ConsolePads.note(pack.required() ? "Guest required pack unavailable" : "Guest declined optional pack");
			guest.send(new ServerboundResourcePackPacket(pack.id(), Action.DECLINED));
			if (pack.required()) guest.disconnect(Component.literal("Required pack missing. Let P1 load the same server pack first."));
		}
	}
}
