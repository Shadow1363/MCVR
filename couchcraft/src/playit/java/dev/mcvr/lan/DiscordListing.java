package dev.mcvr.lan;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.net.ssl.HttpsURLConnection;

/** One independent capability per world. Never send account or Playit credentials. */
final class DiscordListing implements AutoCloseable {
    private final String key = UUID.randomUUID().toString() + UUID.randomUUID();
    private final String name;
    private final String world;
    private final URI endpoint;
    private boolean attempted;

    DiscordListing(String origin, String name, String world) {
        URI url = URI.create(origin);
        if (!"https".equals(url.getScheme()) || url.getHost() == null || url.getUserInfo() != null ||
                url.getQuery() != null || url.getFragment() != null || !url.getPath().matches("/?"))
            throw new IllegalArgumentException("Invalid Discord service origin");
        this.endpoint = url.resolve("/v1/world");
        this.name = name;
        this.world = world;
    }

    static DiscordListing create(String name, String world) {
        String origin = System.getenv("MCVR_DISCORD_URL");
        if (origin == null || origin.isBlank()) {
            try (var config = DiscordListing.class.getResourceAsStream("/mcvr-discord-url.txt")) {
                if (config == null) throw new IllegalStateException("Missing Discord origin");
                origin = new String(config.readNBytes(512), StandardCharsets.UTF_8).strip();
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read Discord origin", e);
            }
        }
        return new DiscordListing(origin, name, world);
    }

    byte[] payload(String address, int maxPlayers) {
        JsonObject fields = new JsonObject();
        fields.addProperty("name", name);
        fields.addProperty("world", world.substring(0, world.offsetByCodePoints(0, Math.min(80, world.codePointCount(0, world.length())))));
        fields.addProperty("address", address);
        if (maxPlayers > 0) fields.addProperty("limit", maxPlayers);
        return fields.toString().getBytes(StandardCharsets.UTF_8);
    }

    boolean refresh(String address, int maxPlayers) {
        attempted = true;
        return request(payload(address, maxPlayers));
    }

    private boolean request(byte[] data) {
        try {
            var connection = (HttpsURLConnection) endpoint.toURL().openConnection();
            try {
                connection.setInstanceFollowRedirects(false);
                connection.setUseCaches(false);
                connection.setConnectTimeout(4000);
                connection.setReadTimeout(4000);
                connection.setRequestMethod(data == null ? "DELETE" : "PUT");
                connection.setRequestProperty("Authorization", "Bearer " + key);
                if (data != null) {
                    connection.setRequestProperty("Content-Type", "application/json");
                    connection.setFixedLengthStreamingMode(data.length);
                    connection.setDoOutput(true);
                    try (var out = connection.getOutputStream()) { out.write(data); }
                }
                return connection.getResponseCode() == 204;
            } finally {
                connection.disconnect();
            }
        } catch (IOException | RuntimeException unavailable) {
            return false;
        }
    }

    public void close() {
        if (attempted) request(null);
    }
}
