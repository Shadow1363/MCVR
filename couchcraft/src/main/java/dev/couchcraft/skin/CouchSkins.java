package dev.couchcraft.skin;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.couchcraft.CouchConfig;
import dev.couchcraft.context.Couch;
import dev.couchcraft.mixin.access.SkinInvoker;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Local appearance only. Never change the game profile, player UUID or server identity. */
public final class CouchSkins {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ExecutorService IO = Executors.newFixedThreadPool(2,
        Thread.ofPlatform().daemon(true).name("MCVR-skins-", 0).factory());
    private static final Map<UUID, Entry> ACTIVE = new HashMap<>();

    private static final class Entry {
        final String name;
        final Identifier texture;
        PlayerSkin skin;
        Entry(GameProfile profile) {
            name = profile.name();
            texture = Identifier.fromNamespaceAndPath("couchcraft", "skins/" + profile.id());
        }
    }

    public static @Nullable PlayerSkin lookup(GameProfile profile) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread() || !mc.hasSingleplayerServer()) return null;
        Entry old = ACTIVE.get(profile.id());
        if (old != null && old.name.equals(profile.name())) return old.skin;
        boolean guest = profile.id().equals(Couch.guestId(profile.name()));
        if (!guest && !profile.id().equals(mc.getUser().getProfileId())) return null;
        forget(profile.id());
        Entry entry = new Entry(profile);
        ACTIVE.put(profile.id(), entry);
        boolean online = guest && CouchConfig.get().publicSkinLookup;
        IO.execute(() -> load(mc, profile.id(), entry, online));
        return null;
    }

    public static void forget(UUID id) {
        Entry entry = ACTIVE.remove(id);
        if (entry != null && entry.skin != null) Minecraft.getInstance().getTextureManager().release(entry.texture);
    }

    public static void reset() {
        for (UUID id : List.copyOf(ACTIVE.keySet())) forget(id);
    }

    private static void load(Minecraft mc, UUID id, Entry entry, boolean online) {
        try {
            Path dir = mc.gameDirectory.toPath().resolve("cachedImages/skins");
            Files.createDirectories(dir);
            Path local = SkinFiles.local(dir, entry.name);
            Path cache = dir.resolve(".mcvr").resolve(entry.name.toLowerCase(Locale.ROOT) + ".png");
            if (fromDisk(mc, id, entry, local, "local")) return;
            boolean cached = fromDisk(mc, id, entry, cache, "cached");
            if (!online || (cached && System.currentTimeMillis() - Files.getLastModifiedTime(cache).toMillis() < 86400000L)) return;
            var services = mc.services();
            // The integrated server also caches offline UUIDs by name. Resolve the
            // cosmetic through the public profile repository, independent of that cache.
            var resolved = services.profileRepository().findProfileByName(entry.name)
                .flatMap(match -> services.profileResolver().fetchById(match.id())).orElse(null);
            if (resolved == null || !resolved.name().equalsIgnoreCase(entry.name)) {
                LOG.info("[Couchcraft] No public skin profile for {}", entry.name);
                return;
            }
            var texture = services.sessionService().getTextures(resolved).skin();
            if (texture == null) {
                LOG.info("[Couchcraft] No custom public texture for {}", entry.name);
                return;
            }
            String url = texture.getUrl();
            if (!url.matches("https?://textures[.]minecraft[.]net/texture/[a-fA-F0-9]{32,64}")) return;
            var connection = (HttpURLConnection)URI.create(url.replace("http:", "https:")).toURL().openConnection(mc.getProxy());
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            try {
                if (connection.getResponseCode() != 200) return;
                try (var in = connection.getInputStream()) {
                    byte[] data = SkinFiles.read(in);
                    install(mc, id, entry, data, "public");
                    SkinFiles.save(cache, data);
                }
            } finally {
                connection.disconnect();
            }
        } catch (Exception failure) {
            LOG.warn("[Couchcraft] Skin lookup failed for {} ({})", entry.name, failure.getClass().getSimpleName());
        }
    }

    private static boolean fromDisk(Minecraft mc, UUID id, Entry entry, Path path, String source) {
        if (!Files.isRegularFile(path)) return false;
        try (var in = Files.newInputStream(path)) {
            install(mc, id, entry, SkinFiles.read(in), source);
            return true;
        } catch (Exception invalid) {
            LOG.warn("[Couchcraft] Ignoring invalid {} skin for {}", source, entry.name);
            return false;
        }
    }

    private static void install(Minecraft mc, UUID id, Entry entry, byte[] data, String source) throws IOException {
        NativeImage raw = NativeImage.read(data);
        // OfflineSkins ImageUtils.judgeSkinType checks the transparent outer arm pixel.
        boolean slim = raw.getHeight() == 64 && (raw.getPixel(55, 20) >>> 24) == 0;
        NativeImage image = SkinInvoker.normalize(raw, entry.name);
        mc.execute(() -> {
            if (ACTIVE.get(id) != entry || !mc.hasSingleplayerServer()) {
                image.close();
                return;
            }
            var asset = new ClientAsset.DownloadedTexture(entry.texture, "");
            mc.getTextureManager().register(entry.texture, new DynamicTexture(() -> "Couch skin", image));
            entry.skin = PlayerSkin.insecure(asset, null, null, slim ? PlayerModelType.SLIM : PlayerModelType.WIDE);
            LOG.info("[Couchcraft] Applied {} skin to {}", source, entry.name);
        });
    }
}
