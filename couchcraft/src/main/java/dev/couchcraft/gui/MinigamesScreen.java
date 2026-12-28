package dev.couchcraft.gui;

import dev.couchcraft.context.MinigameCatalog.Game;
import static dev.couchcraft.context.MinigameCatalog.GAMES;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;

/** The launcher owns the preset files. Only a completed save folder crosses into Fabric. */
public final class MinigamesScreen extends Screen {
    private int page,worldIndex;
    private String seed = "";
    private int[] settings;
    private int perPage(){return Math.clamp((height-92)/46,1,5);}
    private final Screen parent;
    private Game choice;
    private CompletableFuture<String> pending;
    private String error;
    private boolean keep = true;
    private String outcome;

    public MinigamesScreen(Screen parent) {
        super(Component.literal("Minigames"));
        this.parent = parent;
        try {
            keep = (boolean)launcher().getMethod("saveMinigames").invoke(null);
        } catch (ReflectiveOperationException failure) {
            error = "Could not read saving preference.";
        }
    }

    public MinigamesScreen(Screen parent, String outcome) {
        this(parent);
        this.outcome = outcome;
    }

    private static Class<?> launcher() throws ClassNotFoundException {
        return Class.forName("ProsperoLauncher", false, ClassLoader.getSystemClassLoader());
    }

    private final class GameRow extends Button {
        private final Game game;
        private final Identifier icon;

        GameRow(Game game, int x, int y, int w) {
            super(x, y, w, 42, Component.literal(game.title()), button -> choose(game), DEFAULT_NARRATION);
            this.game = game;
            var path = Identifier.parse("couchcraft:textures/minigames/" + game.id() + "/pack.png");
            icon = minecraft.getResourceManager().getResource(path).isPresent() ? path : null;
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int x = getX(), y = getY(), w = getWidth();
            boolean focus = isHoveredOrFocused();
            g.fill(x, y, x + w, y + 42, focus ? 0xF018283C : 0xB0000000);
            g.outline(x, y, w, 42, focus ? 0xFFFFFFFF : 0xFF535C68);
            int left = x + 8;
            if (icon != null) {
                g.blit(RenderPipelines.GUI_TEXTURED, icon, x + 5, y + 5, 0, 0, 32, 32, 32, 32);
                left = x + 44;
            }
            g.text(font, game.title(), left, y + 6, 0xFFFFFFFF);
            g.text(font, font.plainSubstrByWidth(game.hint(), x + w - left - 6), left, y + 18, 0xFFCCCCCC);
            g.text(font, game.id().equals("bedwars") ? "2-16 players • up to 4 local" : game.id().equals("skywars") ? "2-12 players • up to 4 local" : game.id().equals("hunger") ? "2-8 players • up to 4 local" : "2-4 players", left, y + 29, 0xFF93CFFF);
        }
    }

    private Identifier preview() {
        if (choice == null) return null;
        var world = choice.worlds().get(worldIndex);
        var path = Identifier.parse("couchcraft:textures/minigames/" + choice.id() + "/previews/" + world.id() + ".png");
        return minecraft.getResourceManager().getResource(path).isPresent() ? path : null;
    }

    private void choose(Game game) {
        choice = game;
        seed = "";
        settings = game.defaults();
        worldIndex=0;
        error=null;
        outcome = null;
        rebuildWidgets();
    }

    private String saveLabel() {
        return "Save worlds: " + (keep ? "On" : "Off");
    }

    private void toggleSaving(Button button) {
        try {
            launcher().getMethod("saveMinigames", boolean.class).invoke(null, !keep);
            keep = !keep;
            button.setMessage(Component.literal(saveLabel()));
            outcome = null;
            error = null;
        } catch (ReflectiveOperationException failure) {
            error = "Could not change saving. Check storage.";
        }
    }

    @Override protected void init() {
        if (pending != null) return;
        int w = Math.min(width - 20, 306), x = (width - w) / 2, cy = height / 2;
        if (choice == null) {
            int count=perPage(),pages=(GAMES.size()+count-1)/count;
            page=Math.min(page,pages-1);
            int y=cy-count*23-12;
            for(int i=page*count;i<Math.min(GAMES.size(),(page+1)*count);i++){
                addRenderableWidget(new GameRow(GAMES.get(i), x, y, w));y+=46;
            }
            int bottom=cy+count*23+18;
            addRenderableWidget(Button.builder(Component.literal(saveLabel()),this::toggleSaving)
                .bounds(x,bottom,w-112,20).build());
            addRenderableWidget(Button.builder(Component.literal("Back"),b->onClose())
                .bounds(x+w-108,bottom,108,20).build());
            if(pages>1) addRenderableWidget(Button.builder(Component.literal("Next "+(page+1)+"/"+pages),b->{
                page=(page+1)%pages;rebuildWidgets();
            }).bounds(x+w-90,cy-count*23-36,90,20).build());
        } else {
            var world=choice.worlds().get(worldIndex);
            boolean generated = world.id().equals("generated");
            int mapWidth = generated ? (w-4)/2 : w;
            int previewOffset = preview() == null ? 0 : 14;
            if (generated) {
                String label = seed.isBlank() ? "Seed: Random" : "Seed: " + seed;
                addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(label,w-mapWidth-15)),
                    b -> minecraft.gui.setScreen(NameEntryScreen.seed(this,seed,value -> {
                        seed=value.trim();
                        minecraft.gui.setScreen(this);
                    }))).bounds(x+mapWidth+4,cy-28,w-mapWidth-4,20).build());
            }
            var maps=addRenderableWidget(Button.builder(Component.literal((choice.worlds().size()>1 ? "Map "+(worldIndex+1)+"/"+choice.worlds().size()+"   " : "Map: ")+world.title()),b->{
                worldIndex=(worldIndex+1)%choice.worlds().size();rebuildWidgets();
            }).bounds(x,cy-28+previewOffset,mapWidth,20).build());
            maps.active=choice.worlds().size()>1;
            addRenderableWidget(Button.builder(Component.literal("Minigame settings"),b->{
                minecraft.gui.setScreen(new MinigameSettingsScreen(this,choice,settings,v->{
                    settings=v;minecraft.gui.setScreen(this);
                }));
            }).bounds(x,cy+12+previewOffset,w,20).build());
            addRenderableWidget(Button.builder(Component.literal("Create world and play"), b -> start())
                .bounds(x,cy+36+previewOffset,w,20).build());
            addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(x,cy+60+previewOffset,w,20).build());
        }
    }

    private void start() {
        if (pending != null || choice == null) return;
        String id=choice.id(),map=choice.worlds().get(worldIndex).id();
        int[] config=settings.clone();
        String worldSeed=map.equals("generated") ? seed : "";
        error = null;
        pending = CompletableFuture.supplyAsync(() -> {
            try {
                return (String)launcher().getMethod("createCouchGame",String.class,String.class,int[].class,String.class).invoke(null,id,map,config,worldSeed);
            } catch (ReflectiveOperationException e) {
                throw new CompletionException(e);
            }
        });
        rebuildWidgets();
    }

    @Override public void tick() {
        if (pending == null || !pending.isDone()) return;
        var task = pending;
        pending = null;
        String folder;
        try {
            folder = task.join();
        } catch (CompletionException e) {
            System.err.println("[Couchcraft] Minigame creation failed: " + e.getCause());
            choice = null;
            error = "Could not create world. Check storage.";
            rebuildWidgets();
            return;
        }
        rebuildWidgets();
        minecraft.createWorldOpenFlows().openWorld(folder, () -> minecraft.gui.setScreen(parent));
    }

    @Override public void onClose() {
        if (pending != null) return;
        if (choice == null) minecraft.gui.setScreen(parent);
        else { choice = null; rebuildWidgets(); }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        super.extractRenderState(g, x, y, delta);
        int cx = width / 2, cy = height / 2;
        if (choice == null) {
            g.centeredText(font, "Minigames", cx, cy - perPage()*23-31, 0xFFFFFFFF);
            String note = keep ? "All new matches are kept in Singleplayer."
                : "All new worlds are deleted after the match.";
            g.centeredText(font, note, cx, cy + perPage()*23-6, keep ? 0xFFCCCCCC : 0xFFFFCC77);
            String status = error != null ? error : outcome;
            if (status != null) g.centeredText(font, status, cx, cy + perPage()*23+5,
                error != null ? 0xFFFF8888 : 0xFFADDDFF);
        } else {
            var image = preview();
            if (image != null) {
                int left = cx - Math.min(306, width - 20)/2;
                int info = left + 136;
                g.blit(RenderPipelines.GUI_TEXTURED, image, left, cy-91, 0, 0, 128, 72, 128, 72);
                g.outline(left,cy-91,128,72,0xFFA5B3CB);
                g.text(font, choice.title(),info,cy-86,0xFFFFFFFF);
                g.text(font, choice.id().equals("bedwars") ? "2-16 players • 4 local" : choice.id().equals("skywars") ? "2-12 players • 4 local" : "2-8 players • 4 local",info,cy-70,0xFFADDDFF);
                g.text(font, "Join with Options",info,cy-54,0xFFCCCCCC);
                g.text(font, "Hold D-pad Right to start",info,cy-38,0xFFCCCCCC);
            } else {
            g.centeredText(font, choice.title(), cx, cy - 83, 0xFFFFFFFF);
            g.centeredText(font, "Join with Options. P1 holds D-pad Right to start.", cx, cy - 64, 0xFFADDDFF);
            g.centeredText(font, keep ? "This world will be saved." : "This world will be deleted after the match.",
                cx, cy - 48, keep ? 0xFFCCCCCC : 0xFFFFCC77);
            }
            var world = choice.worlds().get(worldIndex);
            String summary=world.points().isEmpty()?choice.hint():world.points().stream()
                .collect(java.util.stream.Collectors.groupingBy(p->p.kind(),java.util.TreeMap::new,java.util.stream.Collectors.counting()))
                .entrySet().stream().map(e->e.getKey()+" × "+e.getValue()).collect(java.util.stream.Collectors.joining("   "));
            if (choice.id().equals("bedwars")) { summary="Use wool to join a team • 2 per color"; } else if (choice.id().equals("skywars")) { summary="Use the Kit Selector before starting."; } else if (choice.id().equals("hunger")) {
                var counts=world.points().stream().collect(java.util.stream.Collectors.groupingBy(p->p.kind(), java.util.stream.Collectors.counting()));
                summary="Lapis "+counts.getOrDefault("lapis",0L)+"    Iron "+counts.getOrDefault("iron",0L)+"    Gold "+counts.getOrDefault("gold",0L);
            }
            g.centeredText(font,font.plainSubstrByWidth(summary,width-18),cx,cy+(image==null?-3:11),0xFFCCCCCC);
            if (pending != null) g.centeredText(font, "Creating world...", cx, cy + 33, 0xFFFFFFFF);
        }
    }
}
