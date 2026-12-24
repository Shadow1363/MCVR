package dev.mcvr.organize;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Plan on copies in hotbar-first order. Never write to a live inventory. */
public final class InventorySort {
    private static final int SIZE = 36;
    private final InventoryMenu menu;
    private final ItemStack[] expected = new ItemStack[SIZE];
    private final Deque<Move> pending;

    public record Move(int from, int to, int merge) {
        public void apply(ItemStack[] slots) {
            var a = slots[from];
            if (merge == 0) {
                slots[from] = slots[to];
                slots[to] = a;
            } else {
                slots[to].grow(merge);
                a.shrink(merge);
                if (a.isEmpty()) slots[from] = ItemStack.EMPTY;
            }
        }
    }

    public static int slot(int i) {
        return i < 9 ? InventoryMenu.USE_ROW_SLOT_START + i : InventoryMenu.INV_SLOT_START + i - 9;
    }

    private static int priority(ItemStack stack) {
        if (stack.typeHolder().is(ItemTags.SWORDS)) return 0;
        if (stack.typeHolder().is(ItemTags.PICKAXES)) return 1;
        if (stack.typeHolder().is(ItemTags.AXES)) return 2;
        if (stack.has(DataComponents.FOOD)) return 3;
        if (stack.getItem() instanceof BlockItem block && block.getBlock().defaultBlockState().isSolid()
            && stack.getMaxStackSize() == 64) return 4;
        if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem) return 5;
        return 6;
    }

    private static double strength(ItemStack stack, int kind) {
        if (kind == 3 || kind == 4) return stack.getCount();
        double score = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            .compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND);
        for (var enchant : stack.getEnchantments().entrySet()) {
            int level = enchant.getIntValue();
            if (enchant.getKey().is(Enchantments.SHARPNESS)) score += 0.5 * (level + 1);
            if (enchant.getKey().is(Enchantments.POWER)) score += 0.25 * (level + 1);
            if (kind == 1 && enchant.getKey().is(Enchantments.EFFICIENCY)) score += level;
        }
        return score;
    }

    public static Deque<Move> plan(ItemStack[] stacks) {
        return plan(stacks, InventorySort::priority);
    }

    public static Deque<Move> plan(ItemStack[] stacks, java.util.function.ToIntFunction<ItemStack> rank) {
        if (stacks.length != SIZE) throw new IllegalArgumentException();
        var work = Arrays.stream(stacks).map(ItemStack::copy).toArray(ItemStack[]::new);
        var moves = new ArrayDeque<Move>();
        for (int i = 0; i < SIZE; i++) {
            var target = work[i];
            if (target.isEmpty() || !target.isStackable()) continue;
            for (int j = i + 1; j < SIZE && target.getCount() < target.getMaxStackSize(); j++) {
                if (!ItemStack.isSameItemSameComponents(target, work[j])) continue;
                int count = Math.min(work[j].getCount(), target.getMaxStackSize() - target.getCount());
                var move = new Move(j, i, count);
                move.apply(work);
                moves.add(move);
            }
        }
        // Select one of each useful kind, then keep spares behind the hotbar if space permits.
        var order = new ArrayList<ItemStack>();
        for (var item : work) if (!item.isEmpty()) order.add(item);
        var priority = new ArrayList<ItemStack>();
        for (int kind = 0; kind < 6; kind++) {
            final int k = kind;
            var best = order.stream().filter(s -> rank.applyAsInt(s) == k)
                .max(Comparator.comparingDouble((ItemStack s) -> strength(s,k))
                    .thenComparingInt(s -> s.getMaxDamage() - s.getDamageValue()));
            if (best.isPresent()) {
                priority.add(best.get());
                order.remove(best.get());
            }
        }
        for (int i = 1; i < priority.size(); i++) {
            int first = rank.applyAsInt(priority.getFirst());
            int kind = rank.applyAsInt(priority.get(i));
            if (kind == 2 && (first != 0 || strength(priority.get(i), kind) > strength(priority.getFirst(), first)))
                Collections.swap(priority, 0, i);
            if (kind == 5 && first != 0 && first != 2)
                priority.addFirst(priority.remove(i));
        }
        order.sort(Comparator.comparingInt((ItemStack s) -> {
            int kind = rank.applyAsInt(s);
            return kind == 5 ? 2 : kind <= 2 ? 1 : 0;
        }).thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
          .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
        for (int index=0; index<order.size(); index++) {
            var item = order.get(index);
            int kind = rank.applyAsInt(item);
            if (kind <= 2 || kind == 5) {
                int gap = Math.min(9 - priority.size(), SIZE - priority.size() - (order.size() - index));
                while (gap-- > 0) priority.add(ItemStack.EMPTY);
            }
            priority.add(item);
        }
        for (int i = 0; i < priority.size(); i++) {
            var wanted = priority.get(i);
            int j = i;
            while (!ItemStack.matches(work[j], wanted)) j++;
            if (i == j) continue;
            var move = new Move(j, i, 0);
            move.apply(work);
            moves.add(move);
        }
        return moves;
    }

    public InventorySort(InventoryMenu menu) {
        this.menu = menu;
        for (int i = 0; i < SIZE; i++) expected[i] = menu.getSlot(slot(i)).getItem().copy();
        pending = plan(expected);
    }

    private boolean valid(Minecraft mc) {
        if (mc.gameMode == null || mc.player == null || mc.player.containerMenu != menu ||
            mc.player.inventoryMenu != menu || !menu.getCarried().isEmpty() || mc.player.isSpectator()) return false;
        for (int i = 0; i < SIZE; i++) {
            var slot = menu.getSlot(slot(i));
            if (!ItemStack.matches(slot.getItem(), expected[i]) || !slot.mayPickup(mc.player)) return false;
        }
        return true;
    }

    private void click(Minecraft mc, int index, int button, ContainerInput input) {
        mc.gameMode.handleContainerInput(menu.containerId, slot(index), button, input, mc.player);
    }

    /** Complete each movement in one tick. Stop on manual changes or server corrections. */
    public boolean advance(Minecraft mc) {
        for (int n = 0; n < 2 && !pending.isEmpty(); n++) {
            if (!valid(mc)) return false;
            var move = pending.removeFirst();
            int a = move.from(), b = move.to();
            if (move.merge() > 0) {
                click(mc, a, 0, ContainerInput.PICKUP);
                if (!ItemStack.matches(menu.getCarried(), expected[a])) return false;
                click(mc, b, 0, ContainerInput.PICKUP);
                if (!menu.getCarried().isEmpty()) click(mc, a, 0, ContainerInput.PICKUP);
            } else if (b < 9) {
                click(mc, a, b, ContainerInput.SWAP);
            } else {
                // Both slots are in the backpack. A reversible hotbar swap avoids
                // activating bundles or other custom cursor-click behavior.
                click(mc, a, 8, ContainerInput.SWAP);
                click(mc, b, 8, ContainerInput.SWAP);
                click(mc, a, 8, ContainerInput.SWAP);
            }
            move.apply(expected);
        }
        return !pending.isEmpty();
    }
}
