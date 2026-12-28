package dev.couchcraft.context;

import dev.mcvr.organize.InventorySort;
import dev.mcvr.organize.SortSettings;
import static dev.mcvr.organize.SortSettings.*;
import java.nio.file.Files;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

final class InventoryChecks {
    static int rank(ItemStack s) {
        if (s.getItem()==Items.IRON_SWORD) return 0;
        if (s.getItem()==Items.IRON_PICKAXE) return 1;
        if (s.getItem()==Items.IRON_AXE) return 2;
        if (s.has(DataComponents.FOOD)) return 3;
        if (s.getItem()==Items.STONE) return 4;
        if (s.getItem()==Items.BOW) return 5;
        return 6;
    }
    static void run() throws Exception {
        var screen = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen", false, InventoryChecks.class.getClassLoader());
        assert Arrays.stream(screen.getDeclaredFields()).anyMatch(f -> f.getName().contains("organiz$button"));
        var ids = new HashSet<Integer>();
        for (int i=0;i<36;i++) {
            int id = InventorySort.slot(i);
            assert id>=9 && id<=44 && ids.add(id);
        }
        var sample = new ItemStack[36];
        Arrays.fill(sample, ItemStack.EMPTY);
        sample[0]=new ItemStack(Items.BOW);
        sample[1]=new ItemStack(Items.BOW);
        sample[10]=new ItemStack(Items.STONE,32);
        sample[11]=new ItemStack(Items.WOODEN_SWORD);
        sample[12]=new ItemStack(Items.DIAMOND_SWORD);
        java.util.function.ToIntFunction<ItemStack> kinds=s -> s.getItem()==Items.WOODEN_SWORD || s.getItem()==Items.DIAMOND_SWORD ? 0 : rank(s);
        for(var move:InventorySort.plan(sample,kinds)) move.apply(sample);
        assert sample[0].getItem()==Items.DIAMOND_SWORD && sample[1].getItem()==Items.STONE;
        assert sample[2].getItem()==Items.BOW && sample[9].getItem()==Items.WOODEN_SWORD && sample[10].getItem()==Items.BOW;
        assert InventorySort.plan(sample,kinds).isEmpty();
        System.out.println("PASS strongest sword, blocks and spare bow in backpack");
        var rules=List.of(Rule.BLOCKS,Rule.BOW,Rule.SWORD,Rule.KEEP,Rule.AUTO,Rule.FOOD,Rule.AUTO,Rule.AUTO,Rule.AUTO);
        var custom=new SortSettings(rules,Armor.UPGRADE,Bag.NAME,false,true);
        var settingsFile=Files.createTempDirectory("organiz-test").resolve("config/settings.json");
        assert SortSettings.load(settingsFile).equals(SortSettings.defaults());
        custom.write(settingsFile);
        assert SortSettings.load(settingsFile).equals(custom);
        Files.writeString(settingsFile,"{invalid");
        assert SortSettings.load(settingsFile).equals(SortSettings.defaults());
        var loadout=new ItemStack[40];
        Arrays.fill(loadout,ItemStack.EMPTY);
        loadout[3]=new ItemStack(Items.STONE,44);
        loadout[10]=new ItemStack(Items.STONE,16);
        loadout[11]=new ItemStack(Items.STONE,8);
        loadout[12]=new ItemStack(Items.BOW);
        loadout[13]=new ItemStack(Items.IRON_SWORD);
        loadout[14]=new ItemStack(Items.DIAMOND_HELMET);
        loadout[15]=new ItemStack(Items.DIAMOND_CHESTPLATE);
        loadout[16]=new ItemStack(Items.DIAMOND_BOOTS);
        loadout[36]=new ItemStack(Items.LEATHER_HELMET);
        loadout[37]=new ItemStack(Items.ELYTRA);
        var emptyOnly=Arrays.stream(loadout).map(ItemStack::copy).toArray(ItemStack[]::new);
        for(var move:InventorySort.plan(emptyOnly,kinds,new SortSettings(rules,Armor.EMPTY,Bag.KEEP,true,true))) move.apply(emptyOnly);
        assert emptyOnly[36].getItem()==Items.LEATHER_HELMET && emptyOnly[39].getItem()==Items.DIAMOND_BOOTS;
        assert emptyOnly[3].getCount()==44 && emptyOnly[0].getCount()==24;
        for(var move:InventorySort.plan(loadout,kinds,custom)) {
            assert move.from()!=3 && move.to()!=3;
            move.apply(loadout);
        }
        assert loadout[0].getCount()==16 && loadout[1].getItem()==Items.BOW && loadout[2].getItem()==Items.IRON_SWORD;
        assert loadout[3].getCount()==44 && loadout[5].isEmpty();
        assert loadout[36].getItem()==Items.DIAMOND_HELMET && loadout[37].getItem()==Items.ELYTRA;
        assert loadout[39].getItem()==Items.DIAMOND_BOOTS;
        assert Arrays.stream(loadout).anyMatch(it->it.getItem()==Items.LEATHER_HELMET);
        assert InventorySort.plan(loadout,kinds,custom).isEmpty();
        var full=new ItemStack[40];
        Arrays.fill(full,ItemStack.EMPTY);
        for(int i=0;i<36;i++) full[i]=new ItemStack(Items.STONE,64);
        full[32]=new ItemStack(Items.DIAMOND_LEGGINGS);
        full[38]=new ItemStack(Items.IRON_LEGGINGS);
        for(var move:InventorySort.plan(full,kinds,custom)) move.apply(full);
        assert full[38].getItem()==Items.DIAMOND_LEGGINGS;
        assert Arrays.stream(full).filter(it->it.getItem()==Items.IRON_LEGGINGS).count()==1;
        assert Arrays.stream(full).filter(it->it.getItem()==Items.STONE).mapToInt(ItemStack::getCount).sum()==35*64;
        System.out.println("PASS saved organizer settings, hotbar locks, armor upgrades, elytra and empty slots");
        var random = new Random(100);
        for (int test=0;test<500;test++) {
            var items = new ItemStack[36];
            Arrays.fill(items, ItemStack.EMPTY);
            for(int i=0;i<test%29;i++) items[i]=new ItemStack(Items.STONE,1+random.nextInt(64));
            items[28]=new ItemStack(Items.IRON_PICKAXE);
            items[29]=new ItemStack(Items.IRON_AXE);
            items[30]=new ItemStack(Items.IRON_SWORD);
            items[31]=new ItemStack(Items.BREAD,30);
            items[32]=new ItemStack(Items.BREAD,20);
            items[33]=new ItemStack(Items.ENDER_PEARL,13);
            items[34]=new ItemStack(Items.ENDER_PEARL,9);
            items[35]=new ItemStack(Items.STONE,2);
            items[35].set(DataComponents.CUSTOM_NAME,Component.literal("Named"));
            Collections.shuffle(Arrays.asList(items), random);
            var snapshot=Arrays.stream(items).map(ItemStack::copy).toArray(ItemStack[]::new);
            var plan=InventorySort.plan(items,InventoryChecks::rank);
            for(int i=0;i<36;i++) assert ItemStack.matches(snapshot[i],items[i]);
            for(var move:plan) move.apply(items);
            assert Set.of(rank(items[0]),rank(items[2])).equals(Set.of(0,2));
            assert rank(items[1])==1 && rank(items[3])==3;
            assert items[3].getCount()==50;
            assert Arrays.stream(items).filter(s -> s.has(DataComponents.CUSTOM_NAME)).mapToInt(ItemStack::getCount).sum()==2;
            assert Arrays.stream(items).filter(s -> s.getItem()==Items.ENDER_PEARL).mapToInt(ItemStack::getCount).sorted().boxed().toList().equals(List.of(6,16));
            assert Arrays.stream(items).mapToInt(ItemStack::getCount).sum()==Arrays.stream(snapshot).mapToInt(ItemStack::getCount).sum();
            assert InventorySort.plan(items,InventoryChecks::rank).isEmpty();
        }
        System.out.println("PASS inventory button and 500 sort plans, component isolation, full inventories and stack limits");
    }
}
