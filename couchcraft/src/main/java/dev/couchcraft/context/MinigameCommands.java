package dev.couchcraft.context;

import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.client.server.IntegratedServer;

/** Match the integrated owner even when LAN cheats or guest inheritance are enabled. */
public final class MinigameCommands {
    private MinigameCommands() {}

    private static final Pattern MASS_KILL = Pattern.compile(
        "(?i)/?(?:minecraft:)?kill\\s+(?:all|@[ae](?:\\[.*\\])?)");

    public static boolean active(IntegratedServer server) {
        return server.getFunctions() != null && MinigameCatalog.find(server) != null;
    }

    public static UUID owner(IntegratedServer server) {
        var profile = server.getSingleplayerProfile();
        return profile == null ? null : profile.id();
    }

    public static boolean host(UUID owner, UUID sender) {
        return owner != null && owner.equals(sender);
    }

    public static String denial(UUID owner, UUID sender, String command) {
        if (!host(owner, sender)) return "Only Player 1 can run commands in minigames.";
        if (MASS_KILL.matcher(command.strip()).matches())
            return "Mass kill is disabled in minigames. Target one player by name.";
        return null;
    }
}
