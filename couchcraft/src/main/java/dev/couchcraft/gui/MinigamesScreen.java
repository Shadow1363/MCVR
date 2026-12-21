package dev.couchcraft.gui;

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
    private enum Game {
        LAVA("lava", "Lava Rises", "Gather supplies and outrun the lava."),
        INFECTION("infection", "Infection", "Survive the infected or join the hunt.");
        final String id, label, hint;
        Game(String id, String label, String hint) {
            this.id = id;
            this.label = label;
            this.hint = hint;
        }
    }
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
            super(x, y, w, 42, Component.literal(game.label), button -> choose(game), DEFAULT_NARRATION);
            this.game = game;
            var path = Identifier.parse("couchcraft:textures/minigames/" + game.id + "/pack.png");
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
            g.text(font, game.label, left, y + 6, 0xFFFFFFFF);
            g.text(font, font.plainSubstrByWidth(game.hint, x + w - left - 6), left, y + 18, 0xFFCCCCCC);
            g.text(font, "2-4 players", left, y + 29, 0xFF93CFFF);
        }
    }

    private void choose(Game game) {
        choice = game;
        outcome = null;
        rebuildWidgets();
    }

    private String saveLabel() {
        return "Save Worlds: " + (keep ? "ON" : "OFF");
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
            int y = cy - 70;
            for (var game : Game.values()) {
                addRenderableWidget(new GameRow(game, x, y, w));
                y += 46;
            }
            addRenderableWidget(Button.builder(Component.literal(saveLabel()), this::toggleSaving)
                .bounds(x, cy + 58, w - 108, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(x + w - 102, cy + 58, 102, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Create world and play"), b -> start())
                .bounds(width / 2 - 100, cy + 10, 200, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(width / 2 - 100, cy + 36, 200, 20).build());
        }
    }

    private void start() {
        if (pending != null || choice == null) return;
        String id = choice.id;
        error = null;
        pending = CompletableFuture.supplyAsync(() -> {
            try {
                return (String)launcher().getMethod("createCouchGame", String.class).invoke(null, id);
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
            g.centeredText(font, "Minigames", cx, cy - 92, 0xFFFFFFFF);
            String note = keep ? "All new matches are kept in Singleplayer."
                : "All new worlds are deleted after the match.";
            g.centeredText(font, note, cx, cy + 26, keep ? 0xFFCCCCCC : 0xFFFFCC77);
            String status = error != null ? error : outcome;
            if (status != null) g.centeredText(font, status, cx, cy + 41,
                error != null ? 0xFFFF8888 : 0xFFADDDFF);
        } else {
            g.centeredText(font, choice.label, cx, cy - 56, 0xFFFFFFFF);
            g.centeredText(font, "Join with Options. P1 holds D-pad Right to start.", cx, cy - 33, 0xFFADDDFF);
            g.centeredText(font, keep ? "This world will be saved." : "This world will be deleted after the match.",
                cx, cy - 14, keep ? 0xFFCCCCCC : 0xFFFFCC77);
            if (pending != null) g.centeredText(font, "Creating world...", cx, cy + 18, 0xFFFFFFFF);
        }
    }
}
