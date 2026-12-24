package dev.couchcraft.context;

import java.util.List;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.scores.ScoreHolder;

/** A vanilla chest protocol menu. No selector item may be transferred to a player. */
final class SkyWarsMenu extends ChestMenu {
    private record Kit(String name, String icon, String summary) {}
    private static final Kit[] KITS = MinigameCatalog.resource("skywars/data/skywars/kits.json", Kit[].class);
    private final ServerPlayer owner;
    private int selected;

    private static int score(ServerPlayer p, ScoreHolder who, String name) {
        var board = p.level().getServer().getScoreboard();
        var objective = board.getObjective(name);
        if (objective == null) return 0;
        var value = board.getPlayerScoreInfo(who, objective);
        return value == null ? 0 : value.value();
    }

    private static boolean allowed(ServerPlayer p) {
        int phase = score(p, ScoreHolder.forNameOnly("period"), "internal");
        return (phase == -1 || phase == 3)
            && score(p, ScoreHolder.forNameOnly("kits"), "global") == 1;
    }

    static void tick(IntegratedServer server) {
        var board = server.getScoreboard();
        var used = board.getObjective("sw_use");
        if (used == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof SkyWarsMenu && !allowed(player)) player.closeContainer();
            if (score(player,player,"sw_use") <= 0 || !allowed(player)) continue;
            board.getOrCreatePlayerScore(player, used).set(0);
            if (player.containerMenu == player.inventoryMenu)
                player.openMenu(new SimpleMenuProvider((id, inv, p) -> new SkyWarsMenu(id, player),
                    Component.literal("SkyWars • Choose a kit")));
        }
    }

    private SkyWarsMenu(int id, ServerPlayer player) {
        super(MenuType.GENERIC_9x4, id, player.getInventory(), new SimpleContainer(36), 4);
        owner = player;
        selected = Math.clamp(score(player,player,"sw_kit") - 1, 0, KITS.length - 1);
        draw();
    }

    private void draw() {
        for (int i=0;i<KITS.length;i++) {
            var k = KITS[i];
            var stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(k.icon())));
            stack.set(DataComponents.CUSTOM_NAME,Component.literal(k.name()));
            stack.set(DataComponents.LORE,new ItemLore(List.of(Component.literal(k.summary()))));
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,i == selected);
            getContainer().setItem(i,stack);
        }
        var confirm = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("lime_dye")));
        confirm.set(DataComponents.CUSTOM_NAME,Component.literal("Confirm • "+KITS[selected].name()));
        getContainer().setItem(35,confirm);
    }

    @Override public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (player != owner || !allowed(owner)) return;
        if (input == ContainerInput.PICKUP && slot == 35) {
            var board = owner.level().getServer().getScoreboard();
            var choice = board.getObjective("sw_pick");
            if (choice != null) board.getOrCreatePlayerScore(owner,choice).set(selected+1);
            owner.closeContainer();
            return;
        }
        if (input == ContainerInput.PICKUP && slot >= 0 && slot < KITS.length) {
            selected = slot;
            draw();
        }
        broadcastFullState();
    }

    @Override public ItemStack quickMoveStack(Player player,int slot) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return owner == player && allowed(owner); }
}
