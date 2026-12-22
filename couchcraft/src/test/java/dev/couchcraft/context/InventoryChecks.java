package dev.couchcraft.context;

import dev.mcvr.organize.InventorySort;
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
        return 4;
    }
    static void run() throws Exception {
        var screen = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen", false, InventoryChecks.class.getClassLoader());
        assert Arrays.stream(screen.getDeclaredFields()).anyMatch(f -> f.getName().contains("organiz$button"));
        var ids = new HashSet<Integer>();
        for (int i=0;i<36;i++) {
            int id = InventorySort.slot(i);
            assert id>=9 && id<=44 && ids.add(id);
        }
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
            for(int i=0;i<4;i++) assert rank(items[i])==i;
            assert items[3].getCount()==50;
            assert Arrays.stream(items).filter(s -> s.has(DataComponents.CUSTOM_NAME)).mapToInt(ItemStack::getCount).sum()==2;
            assert Arrays.stream(items).filter(s -> s.getItem()==Items.ENDER_PEARL).mapToInt(ItemStack::getCount).sorted().boxed().toList().equals(List.of(6,16));
            assert Arrays.stream(items).mapToInt(ItemStack::getCount).sum()==Arrays.stream(snapshot).mapToInt(ItemStack::getCount).sum();
            assert InventorySort.plan(items,InventoryChecks::rank).isEmpty();
        }
        System.out.println("PASS inventory button and 500 sort plans, component isolation, full inventories and stack limits");
    }
}
