package dev.mcvr.organize;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

public record SortSettings(List<Rule> slots, Armor armor, Bag bag, boolean merge, boolean strongest) {
    public enum Rule {
        AUTO("Auto"), KEEP("Keep"), WEAPON("Melee"), SWORD("Sword"), PICK("Pickaxe"), AXE("Axe"),
        FOOD("Food"), BLOCKS("Blocks"), BOW("Bow"), PEARL("Pearls"), THROW("Eggs / snow"), WATER("Water"),
        POTION("Potions"), SHIELD("Shield"), TOTEM("Totem"), SPEAR("Spear"), MACE("Mace"), TRIDENT("Trident");
        final String label;
        Rule(String label) { this.label = label; }
    }
    public enum Armor {
        OFF("Off"), EMPTY("Empty slots"), UPGRADE("Upgrade");
        final String label;
        Armor(String label) { this.label = label; }
    }
    public enum Bag {
        NAME("Item ID"), COUNT("Stack size"), KEEP("Keep order");
        final String label;
        Bag(String label) { this.label = label; }
    }

    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    public SortSettings {
        slots = List.copyOf(slots);
        if (slots.size()!=9 || armor==null || bag==null) throw new IllegalArgumentException("Invalid organizer settings");
    }
    public static SortSettings defaults() {
        return new SortSettings(Collections.nCopies(9,Rule.AUTO),Armor.OFF,Bag.NAME,true,true);
    }
    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("organiz-inventory.json");
    }
    private static volatile SortSettings current;
    public static SortSettings current() {
        if (current==null) current=load(file());
        return current;
    }
    public static SortSettings load(Path path) {
        if (!Files.exists(path)) return defaults();
        try {
            return Objects.requireNonNull(JSON.fromJson(Files.readString(path),SortSettings.class));
        } catch (IOException | RuntimeException invalid) {
            System.err.println("[Organiz Inventory] Unreadable settings, using defaults");
            return defaults();
        }
    }
    public void write(Path path) throws IOException {
        var dir = Files.createDirectories(path.getParent());
        var temp = Files.createTempFile(dir,"organiz-", ".tmp");
        try {
            Files.writeString(temp, JSON.toJson(this));
            Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
    void save() throws IOException {
        write(file());
        current=this;
    }
}
