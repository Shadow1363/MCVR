package dev.couchcraft.input;

import com.mojang.logging.LogUtils;
import dev.couchcraft.CouchConfig;
import dev.couchcraft.mixin.access.ChatAccess;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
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
    private boolean open, chat;
    private String draft = "";
    private double x = 90, y = 30;

    public void reset() {
        open = chat = false;
        field = null;
        draft = "";
    }

    public boolean open() { return open; }

    public static int hit(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) return -1;
        return y < 80 ? y / 20 * 10 + x / 20 : 40 + x / 50;
    }

    public static String edit(String text, int key) {
        return edit(text, key, false);
    }

    public static String edit(String text, int key, boolean chat) {
        if (key == 41) return text.isEmpty() ? text : text.substring(0, text.offsetByCodePoints(text.length(), -1));
        if (key == 42) return "";
        if (key < 0 || key > 40 || text.length() >= (chat ? 256 : 50)) return text;
        return text + (key == 40 ? ' ' : chat && KEYS.charAt(key) == '#' ? '/' : KEYS.charAt(key));
    }

    public boolean handle(Screen screen, Gamepad pad, float dt, int slot, boolean chatRequest, boolean dragging, double mouseX, double mouseY) {
        chat = screen instanceof ChatScreen;
        if (!chat && !(screen instanceof CreativeModeInventoryScreen)) {
            reset();
            return false;
        }
        var access = chat ? null : (CreativeScreenAccess)(Object)screen;
        var box = chat ? ((ChatAccess)screen).couchcraft$input() : access.couchcraft$search();
        if (box == null || !box.isVisible()) {
            reset();
            return false;
        }
        // Deliver the Search tab's mouse-up before the overlay takes ownership.
        if (dragging) return false;
        boolean entered = field != box;
        field = box;
        boolean click = pad.pressed(Gamepad.A) || CouchConfig.get().touchpadMouse && pad.pressed(Gamepad.BACK);
        if (!open) {
            if (chat && !chatRequest && !pad.pressed(Gamepad.L3)) return false;
            if (!chat && !(entered && slot > 0) && !pad.pressed(Gamepad.L3)
                    && !(click && box.isMouseOver(mouseX, mouseY))) return false;
            draft = box.getValue();
            open = true;
            pad.consumeAll();
            return true;
        }
        if (pad.pressed(Gamepad.B) || pad.pressed(Gamepad.L3)) {
            if (chat && pad.pressed(Gamepad.B)) screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 27, 0));
            open = false;
            pad.consumeAll();
            return true;
        }
        var cfg = CouchConfig.get();
        x = Math.clamp(x + (cfg.touchpadMouse ? pad.touchDX * 0.18 : 0) + PadMath.curve(pad.leftX(), cfg.stickDeadzone) * cfg.cursorSpeed * dt, 0, WIDTH - 1);
        y = Math.clamp(y + (cfg.touchpadMouse ? pad.touchDY * 0.18 : 0) + PadMath.curve(pad.leftY(), cfg.stickDeadzone) * cfg.cursorSpeed * dt, 0, HEIGHT - 1);
        int h = (pad.pressed(Gamepad.DPAD_RIGHT) ? 1 : 0) - (pad.pressed(Gamepad.DPAD_LEFT) ? 1 : 0);
        int v = (pad.pressed(Gamepad.DPAD_DOWN) ? 1 : 0) - (pad.pressed(Gamepad.DPAD_UP) ? 1 : 0);
        if (h != 0 || v != 0) {
            y = Math.floorMod((int)y / 20 + v, 5) * 20 + 10;
            int step = y < 80 ? 20 : 50;
            x = Math.floorMod((int)x / step + h, WIDTH / step) * step + step / 2;
        }
        if (chat) draft = box.getValue();
        int key = click ? hit((int)x, (int)y)
            : pad.pressed(Gamepad.X) ? 41 : pad.pressed(Gamepad.Y) ? 40
            : pad.pressed(Gamepad.RT) || pad.pressed(Gamepad.START) ? 43 : -1;
        if (key == 43) {
            if (chat) {
                if (draft.isBlank()) return true;
                screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, InputConstants.KEYCODE_RETURN, 0));
                if (Minecraft.getInstance().gui.screen() == screen) {
                    pad.consumeAll();
                    return true;
                }
            } else if (!draft.equals(box.getValue())) {
                long start = System.nanoTime();
                box.setValue(draft);
                access.couchcraft$refresh();
                LogUtils.getLogger().info("[Couchcraft] P{} search refresh {} us", slot + 1, (System.nanoTime() - start) / 1000);
            }
            open = false;
            pad.consumeAll();
        } else if (key >= 0) {
            draft = edit(draft, key, chat);
            if (chat) box.setValue(draft);
        }
        return true;
    }

    public int pointerX(int width) { return (width - WIDTH) / 2 + (int)x; }
    public int pointerY(int height) { return (height - HEIGHT) / 2 + (int)y; }

    public void draw(GuiGraphicsExtractor g, Minecraft mc, int slot) {
        int left = (g.guiWidth() - WIDTH) / 2, top = (g.guiHeight() - HEIGHT) / 2;
        var font = mc.font;
        bevel(g, left - 7, top - 34, WIDTH + 14, HEIGHT + 52, 0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555);
        g.text(font, "P" + (slot + 1) + (chat ? "   Chat" : "   Item Search"), left, top - 28, 0xFF404040, false);
        bevel(g, left, top - 17, WIDTH, 15, 0xFF101010, 0xFF555555, 0xFFFFFFFF);
        g.text(font, font.plainSubstrByWidth(draft, WIDTH - 14, true) + "_", left + 4, top - 14, 0xFFFFFFFF);
        int hover = hit((int)x, (int)y);
        for (int i = 0; i < 44; i++) {
            int w = i < 40 ? 20 : 50;
            int xx = left + (i < 40 ? i % 10 : i - 40) * w;
            int yy = top + i / 10 * 20;
            String label = i < 40 ? String.valueOf(KEYS.charAt(i)) : ACTIONS[i - 40];
            if (chat && i == 43) label = "Send";
            if (chat && label.equals("#")) label = "/";
            bevel(g, xx, yy, w - 1, 19, i == hover ? 0xFF7070A0 : 0xFF707070,
                i == hover ? 0xFFFFFFFF : 0xFFAAAAAA, 0xFF383838);
            g.centeredText(font, label, xx + w / 2, yy + 6, i == hover ? 0xFFFFFFA0 : 0xFFFFFFFF);
        }
        g.centeredText(font, chat ? "R2  Send     Circle  Cancel" : "R2  Search     Circle  Cancel", left + WIDTH / 2, top + HEIGHT + 4, 0xFF404040);
    }

    private static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, int face, int light, int dark) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, dark);
        g.fill(x + 1, y + 1, x + w - 2, y + h - 2, light);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, face);
    }
}
