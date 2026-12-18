package dev.couchcraft.context;

import dev.couchcraft.mixin.access.CreativeScreenAccess;
import dev.couchcraft.mixin.access.CreativeTabAccess;
import dev.couchcraft.mixin.access.CreativeTabsAccess;
import java.util.Collection;
import java.util.Set;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

/**
 * Vanilla caches one registry provider by identity. Split-screen clients have distinct
 * providers, so alternating ticks would rebuild the catalogue and search trees every tick.
 * Keep each cache key together with the actual collections built for that player. Vanilla
 * still checks registry, feature and permission changes whenever it refreshes the tabs.
 */
final class CreativeState {
    private record Tab(CreativeTabAccess access, Collection<ItemStack> items, Set<ItemStack> search) {
        static Tab capture(CreativeModeTab tab) {
            var access = (CreativeTabAccess)(Object)tab;
            return new Tab(access, tab.getDisplayItems(), access.couchcraft$searchItems());
        }

        void restore() {
            access.couchcraft$items(items);
            access.couchcraft$searchItems(search);
        }
    }

    private CreativeModeTab selected;
    private SimpleContainer grid;
    private CreativeModeTab.ItemDisplayParameters params;
    private Tab[] tabs;

    void save() {
        selected = CreativeScreenAccess.couchcraft$selected();
        grid = CreativeScreenAccess.couchcraft$grid();
        var next = CreativeTabsAccess.couchcraft$params();
        if (next == params) return;
        params = next;
        tabs = next == null ? null : CreativeModeTabs.allTabs().stream().map(Tab::capture).toArray(Tab[]::new);
    }

    void load() {
        if (grid == null) grid = new SimpleContainer(45);
        CreativeScreenAccess.couchcraft$grid(grid);
        CreativeScreenAccess.couchcraft$select(selected == null ? CreativeModeTabs.getDefaultTab() : selected);
        if (CreativeTabsAccess.couchcraft$params() == params) return;
        if (tabs != null) {
            for (Tab tab : tabs) tab.restore();
        }
        CreativeTabsAccess.couchcraft$params(params);
    }
}
