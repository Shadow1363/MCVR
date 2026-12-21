package dev.couchcraft.gui;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The launcher owns the preset files. Only a completed save folder crosses into Fabric. */
public final class MinigamesScreen extends Screen {
    private enum Game {
        LAVA("lava", "Lava Rises", "Gather supplies and climb above the lava."),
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
    private boolean failed;
    private boolean keep = true;
    private String outcome;

    public MinigamesScreen(Screen parent) {
        super(Component.literal("Minigames"));
        this.parent = parent;
    }

    public MinigamesScreen(Screen parent, String outcome) {
        this(parent);
        this.outcome = outcome;
    }

    private void button(String label, int y, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
            .bounds(width / 2 - 100, y, 200, 20).build());
    }

    @Override protected void init() {
        if (pending != null) return;
        int y = height / 2 - 22;
        if (choice == null) {
            for (var game : Game.values()) {
                button(game.label, y, () -> { choice = game; failed = false; outcome = null; keep = true; rebuildWidgets(); });
                y += 24;
            }
        } else {
            button("Save World: " + (keep ? "ON" : "OFF"), y, () -> {
                keep = !keep;
                rebuildWidgets();
            });
            button("Create world and play", y + 24, this::start);
        }
        button("Back", height / 2 + 58, this::onClose);
    }

    private void start() {
        if (pending != null || choice == null) return;
        String id = choice.id;
        boolean save = keep;
        pending = CompletableFuture.supplyAsync(() -> {
            try {
                return (String) Class.forName("ProsperoLauncher", false, ClassLoader.getSystemClassLoader())
                    .getMethod("createCouchGame", String.class, boolean.class).invoke(null, id, save);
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
            failed = true;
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
        g.centeredText(font, choice == null ? "Minigames" : choice.label, cx, cy - 65, 0xFFFFFFFF);
        g.centeredText(font, choice == null ? "2-4 players  /  New world" : choice.hint, cx, cy - 43, 0xFFADDDFF);
        if (pending != null) g.centeredText(font, "Creating world...", cx, cy, 0xFFFFFFFF);
        g.centeredText(font, failed ? "Could not create world. Check storage."
            : choice != null && !keep ? "This world will be deleted after the match."
            : outcome != null ? outcome : "Join with Options. P1 holds D-pad Right to start.",
            cx, cy + 36, failed ? 0xFFFF8888 : 0xFFFFFFFF);
    }
}
