package dev.couchcraft.input;

import com.mojang.logging.LogUtils;
import dev.couchcraft.CouchConfig;
import dev.couchcraft.mixin.access.CreativeScreenAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/** A viewport-local controller keyboard. Only commit runs the vanilla search. */
public final class SearchKeyboard {
    private static final String KEYS = "1234567890qwertyuiopasdfghjkl_zxcvbnm#:-";
    private static final String[] ACTIONS = {"Space", "Delete", "Clear", "Search"};
    private static final int WIDTH = 200, HEIGHT = 100;
    private EditBox field;
    private boolean open;
    private String draft = "";
    private double x = 90, y = 30;

    public void reset() {
        open = false;
        field = null;
        draft = "";
    }

    public boolean open() { return open; }

    public static int hit(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) return -1;
        return y < 80 ? y / 20 * 10 + x / 20 : 40 + x / 50;
    }

    public static String edit(String text, int key) {
        if (key == 41) return text.isEmpty() ? text : text.substring(0, text.offsetByCodePoints(text.length(), -1));
        if (key == 42) return "";
        if (key < 0 || key > 40 || text.length() >= 50) return text;
        return text + (key == 40 ? ' ' : KEYS.charAt(key));
    }

    public boolean handle(Screen screen, Gamepad pad, float dt, int slot, boolean dragging, double mouseX, double mouseY) {
        if (!(screen instanceof CreativeModeInventoryScreen)) {
            reset();
            return false;
        }
        var access = (CreativeScreenAccess)(Object)screen;
        var box = access.couchcraft$search();
        if (box == null || !box.isVisible()) {
            reset();
            return false;
        }
        // Deliver the Search tab's mouse-up before the overlay takes ownership.
        if (dragging) return false;
        boolean entered = field != box;
        field = box;
        if (!open) {
            if (!(entered && slot > 0) && !pad.pressed(Gamepad.L3)
                    && !(pad.pressed(Gamepad.A) && box.isMouseOver(mouseX, mouseY))) return false;
            draft = box.getValue();
            open = true;
            pad.consumeAll();
            return true;
        }
        if (pad.pressed(Gamepad.B) || pad.pressed(Gamepad.L3)) {
            open = false;
            pad.consumeAll();
            return true;
        }
        var cfg = CouchConfig.get();
        x = Math.clamp(x + PadMath.curve(pad.leftX(), cfg.stickDeadzone) * cfg.cursorSpeed * dt, 0, WIDTH - 1);
        y = Math.clamp(y + PadMath.curve(pad.leftY(), cfg.stickDeadzone) * cfg.cursorSpeed * dt, 0, HEIGHT - 1);
        int h = (pad.pressed(Gamepad.DPAD_RIGHT) ? 1 : 0) - (pad.pressed(Gamepad.DPAD_LEFT) ? 1 : 0);
        int v = (pad.pressed(Gamepad.DPAD_DOWN) ? 1 : 0) - (pad.pressed(Gamepad.DPAD_UP) ? 1 : 0);
        if (h != 0 || v != 0) {
            y = Math.floorMod((int)y / 20 + v, 5) * 20 + 10;
            int step = y < 80 ? 20 : 50;
            x = Math.floorMod((int)x / step + h, WIDTH / step) * step + step / 2;
        }
        int key = pad.pressed(Gamepad.A) ? hit((int)x, (int)y)
            : pad.pressed(Gamepad.X) ? 41 : pad.pressed(Gamepad.Y) ? 40
            : pad.pressed(Gamepad.RT) || pad.pressed(Gamepad.START) ? 43 : -1;
        if (key == 43) {
            if (!draft.equals(box.getValue())) {
                long start = System.nanoTime();
                box.setValue(draft);
                access.couchcraft$refresh();
                LogUtils.getLogger().info("[Couchcraft] P{} search refresh {} us", slot + 1, (System.nanoTime() - start) / 1000);
            }
            open = false;
            pad.consumeAll();
        } else if (key >= 0) {
            draft = edit(draft, key);
        }
        return true;
    }

    public int pointerX(int width) { return (width - WIDTH) / 2 + (int)x; }
    public int pointerY(int height) { return (height - HEIGHT) / 2 + (int)y; }

    public void draw(GuiGraphicsExtractor g, Minecraft mc, int slot) {
        int left = (g.guiWidth() - WIDTH) / 2, top = (g.guiHeight() - HEIGHT) / 2;
        var font = mc.font;
        g.fill(left - 7, top - 34, left + WIDTH + 7, top + HEIGHT + 18, 0xFA081425);
        g.fill(left - 7, top - 34, left + WIDTH + 7, top - 32, 0xFF41B2FF);
        g.text(font, "P" + (slot + 1) + "   /   ITEM SEARCH", left, top - 28, 0xFF86CEFF);
        g.fill(left, top - 17, left + WIDTH, top - 2, 0xFF182F4E);
        g.text(font, font.plainSubstrByWidth(draft, WIDTH - 14, true) + "_", left + 4, top - 14, 0xFFFFFFFF);
        int hover = hit((int)x, (int)y);
        for (int i = 0; i < 44; i++) {
            int w = i < 40 ? 20 : 50;
            int xx = left + (i < 40 ? i % 10 : i - 40) * w;
            int yy = top + i / 10 * 20;
            String label = i < 40 ? String.valueOf(KEYS.charAt(i)) : ACTIONS[i - 40];
            g.fill(xx, yy, xx + w - 1, yy + 19, i == hover ? 0xFF087EE4 : i == 43 ? 0xFF135ABE : 0xFF223954);
            g.centeredText(font, label, xx + w / 2, yy + 6, 0xFFFFFFFF);
        }
        g.centeredText(font, "R2  Search     Circle  Cancel", left + WIDTH / 2, top + HEIGHT + 4, 0xFFB9DAFF);
    }
}
