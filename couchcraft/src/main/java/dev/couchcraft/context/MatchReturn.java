package dev.couchcraft.context;

import dev.couchcraft.gui.MinigamesScreen;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.scores.ScoreHolder;

/** One instance per integrated server. Only an observed active-to-finished transition can close it. */
public final class MatchReturn {
    private volatile boolean manhunt;
    public boolean manhunt(){return manhunt;}
    private volatile MinigameCatalog.Lobby lobby;
    public MinigameCatalog.Lobby lobby(){return lobby;}
    private static final ScoreHolder PERIOD = ScoreHolder.forNameOnly("period");
    private static final ScoreHolder FINISH = ScoreHolder.forNameOnly("#mcvr_return");
    private boolean playing, sent;
    private long deadline;

    boolean advance(int phase, boolean victory, long now) {
        if (sent) return false;
        if (phase != 3 || !victory) {
            playing = phase >= 0 && phase <= 2;
            deadline = 0;
            return false;
        }
        if (!playing) return false;
        if (deadline == 0) deadline = now + 5000;
        if (now < deadline) return false;
        sent = true;
        return true;
    }

    public BedWars bedwars;
    public void check(IntegratedServer server) {
        if (sent || !Boolean.getBoolean("mcvr.minigames")) return;
        var board = server.getScoreboard();
        var obj = board.getObjective("internal");
        if (obj == null) { manhunt=false;lobby=null;return; }
        var game=MinigameCatalog.find(server);
        boolean active=game!=null && "manhunt".equals(game.id());
        if(active && !manhunt) System.out.println("[Couchcraft] Manhunt client render distance limited to 8 chunks");
        manhunt=active;
        if(game==null){lobby=null;return;}
        if ("bedwars".equals(game.id())) {
            if (bedwars==null) bedwars=new BedWars(server,game);
            bedwars.tick();
        } else bedwars=null;
        if ("skywars".equals(game.id())) SkyWarsMenu.tick(server);
        if(MinigameCatalog.inLobby(server)){
            if(lobby==null || server.getTickCount()%10==0)
                lobby=new MinigameCatalog.Lobby(game,game.scores(server));
        }else lobby=null;
        var phase = board.getPlayerScoreInfo(PERIOD, obj);
        var finish = board.getPlayerScoreInfo(FINISH, obj);
        if (phase == null || !advance(phase.value(), finish != null && finish.value() == 1,
                System.nanoTime() / 1_000_000)) return;
        var path = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.getSingleplayerServer() != server || !server.isRunning() || mc.level == null) return;
            mc.disconnectWithSavingScreen();
            var waiting = mc.gui.screen();
            var storage = mc.getLevelSource();
            CompletableFuture.supplyAsync(() -> {
                try {
                    if (server.isShutdown() && removeTemporary(storage, path)) return "Match finished. Temporary world removed.";
                    return "Match finished. World kept in Singleplayer.";
                } catch (Exception error) {
                    System.err.println("[Couchcraft] Round cleanup failed: " + error);
                    return "Cleanup failed. Check Singleplayer.";
                }
            }).thenAccept(message -> mc.execute(() -> {
                if (mc.level == null && mc.gui.screen() == waiting)
                    mc.gui.setScreen(new MinigamesScreen(new TitleScreen(), message));
            }));
        });
    }

    private static String token(Path path) throws IOException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) != 36) return "";
        String value = Files.readString(path);
        return value.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}") ? value : "";
    }

    static boolean removeTemporary(LevelStorageSource storage, Path path) throws IOException, net.minecraft.world.level.validation.ContentValidationException {
        String id = path.getFileName().toString();
        if (!id.matches("MCVR-[0-9a-f-]{36}") || Files.isSymbolicLink(path)
                || !storage.getLevelPath(id).toAbsolutePath().normalize().equals(path)) return false;
        Path marker = path.resolve(".mcvr-round");
        Path permit = path.getParent().getParent().resolve(".temporary-" + id);
        String expected = token(permit);
        if (expected.isEmpty() || !expected.equals(token(marker))) return false;
        try (var access = storage.validateAndCreateAccess(id)) {
            if (!expected.equals(token(marker)) || !expected.equals(token(permit))) return false;
            access.deleteLevel();
        }
        Files.deleteIfExists(permit);
        return true;
    }
}
