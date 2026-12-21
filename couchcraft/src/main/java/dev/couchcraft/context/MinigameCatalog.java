package dev.couchcraft.context;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.ScoreHolder;

/** Only the catalog shipped with the mod can select functions and scoreboard keys. */
public final class MinigameCatalog {
    private static final Gson JSON = new Gson();
    public record Point(String kind, String id, String dimension, int x, int y, int z) {}
    public record World(String id, String title, List<Point> points) {}
    public record Option(String key, String objective, String label, List<Integer> values, List<String> labels) {}
    public record Game(String id, String title, String hint, String detect, int trigger,
                       List<Option> settings, Map<String,int[]> presets, List<World> worlds) {
        public boolean valid(int[] config) {
            if (config == null || config.length != settings.size()) return false;
            for (int n=0; n<config.length; n++)
                if (!settings.get(n).values.contains(config[n])) return false;
            return true;
        }
        public int[] defaults() { return presets.values().iterator().next().clone(); }
        public int[] scores(IntegratedServer server) {
            var board = server.getScoreboard();
            var result = defaults();
            for (int n=0; n<settings.size(); n++) {
                Option option = settings.get(n);
                var obj = board.getObjective(option.objective);
                if (obj == null) continue;
                var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly(option.key), obj);
                if (score != null && option.values.contains(score.value())) result[n] = score.value();
            }
            return result;
        }
        public boolean apply(IntegratedServer server, int[] values) {
            if (!valid(values) || find(server)!=this || !inLobby(server)) return false;
            var board = server.getScoreboard();
            for (Option o : settings) if (board.getObjective(o.objective)==null) return false;
            for (int n=0; n<values.length; n++) {
                var option = settings.get(n);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly(option.key),
                    board.getObjective(option.objective)).set(values[n]);
            }
            return true;
        }
        public int[] read(Path file) {
            try {
                if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) && Files.size(file)<4096) {
                    var values = JSON.fromJson(Files.readString(file), int[].class);
                    if (valid(values)) return values;
                }
            } catch (IOException | RuntimeException bad) { /* An old preset can outlive a schema change. */ }
            return null;
        }
        public void save(Path file, int[] values) throws IOException {
            if (!valid(values)) throw new IOException("Unsupported setting");
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(),"minigame-", ".tmp");
            try {
                Files.writeString(temp, JSON.toJson(values));
                Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
            } finally { Files.deleteIfExists(temp); }
        }
    }
    private static <T> T resource(String name, Class<T> type) {
        try (var in = MinigameCatalog.class.getResourceAsStream("/mcvr-minigames/"+name)) {
            if (in==null) throw new IOException(name);
            return JSON.fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),type);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    public static final List<Game> GAMES = Arrays.stream(resource("catalog.json",String[].class))
        .map(id -> resource(id+"/game.json",Game.class)).toList();
    public static Game find(IntegratedServer server) {
        Game found = null;
        for (Game game : GAMES) if (server.getFunctions().get(Identifier.parse(game.detect)).isPresent()) {
            if (found!=null) return null;
            found = game;
        }
        return found;
    }
    public static boolean inLobby(IntegratedServer server) {
        var board=server.getScoreboard();
        var obj=board.getObjective("internal");
        if (obj==null) return false;
        var period=board.getPlayerScoreInfo(ScoreHolder.forNameOnly("period"),obj);
        return period!=null && period.value()==-1;
    }
    public record Lobby(Game game,int[] values) {}
    public interface Access { Lobby mcvr$lobby(); boolean mcvr$manhunt(); }
}
