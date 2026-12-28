package dev.mcvr.organize;

import java.util.*;
import java.util.function.ToIntFunction;
import static dev.mcvr.organize.SortSettings.*;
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
    private final ItemStack[] expected = new ItemStack[SIZE + 4];
    private final int scratch;
    private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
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
        if (i >= SIZE) return InventoryMenu.ARMOR_SLOT_START + i - SIZE;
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
        if (stack.typeHolder().is(ItemTags.SPEARS) || stack.getItem()==Items.TRIDENT || stack.getItem()==Items.MACE) return 7;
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

    private static boolean locked(SortSettings prefs, int index) {
        return index < 9 && prefs.slots().get(index) == Rule.KEEP;
    }

    private static boolean accepts(Rule rule, ItemStack s, int kind) {
        Item item=s.getItem();
        return switch (rule) {
            case WEAPON -> kind==0 || kind==2 || kind==7;
            case SWORD -> kind==0;
            case PICK -> kind==1;
            case AXE -> kind==2;
            case FOOD -> kind==3;
            case BLOCKS -> kind==4;
            case BOW -> kind==5;
            case PEARL -> item==Items.ENDER_PEARL;
            case THROW -> item==Items.SNOWBALL || item==Items.EGG;
            case POTION -> item instanceof PotionItem;
            case WATER -> item==Items.WATER_BUCKET;
            case SHIELD -> item==Items.SHIELD;
            case TOTEM -> item==Items.TOTEM_OF_UNDYING;
            case SPEAR -> s.typeHolder().is(ItemTags.SPEARS);
            case TRIDENT -> item==Items.TRIDENT;
            case MACE -> item==Items.MACE;
            default -> false;
        };
    }

    // A strict upgrade only. Special headwear and gliders are never replaced.
    private static double armorScore(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) return 0;
        var wearable = stack.get(DataComponents.EQUIPPABLE);
        if (wearable==null || wearable.slot()!=slot || !wearable.swappable() ||
                stack.has(DataComponents.GLIDER) || stack.getCount()!=1) return -1;
        var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double defense = modifiers.compute(Attributes.ARMOR,0,slot);
        if (defense<=0) return -1;
        double score = defense + modifiers.compute(Attributes.ARMOR_TOUGHNESS,0,slot)*0.25;
        for (var e : stack.getEnchantments().entrySet()) {
            if (e.getKey().is(net.minecraft.tags.EnchantmentTags.CURSE)
                    || e.getKey().is(Enchantments.BINDING_CURSE) || e.getKey().is(Enchantments.VANISHING_CURSE)) return -1;
            if (e.getKey().is(Enchantments.PROTECTION)) score += e.getIntValue()*0.75;
        }
        return score;
    }

    private static void equip(ItemStack[] work, SortSettings prefs, Deque<Move> moves) {
        if (prefs.armor()==Armor.OFF || work.length==SIZE) return;
        for (int i=0; i<ARMOR.length; i++) {
            var current=work[SIZE+i];
            if (!current.isEmpty() && prefs.armor()==Armor.EMPTY) continue;
            double best=armorScore(current, ARMOR[i]);
            if (best<0) continue;
            int from=-1;
            for (int j=0; j<SIZE; j++) {
                if (locked(prefs,j)) continue;
                double score=armorScore(work[j], ARMOR[i]);
                if (score>best) { best=score; from=j; }
            }
            if (from>=0) {
                var move=new Move(from,SIZE+i,0);
                move.apply(work);
                moves.add(move);
            }
        }
    }

    public static Deque<Move> plan(ItemStack[] stacks, ToIntFunction<ItemStack> rank) {
        return plan(stacks,rank,SortSettings.defaults());
    }

    public static Deque<Move> plan(ItemStack[] stacks, ToIntFunction<ItemStack> rank, SortSettings prefs) {
        if (stacks.length!=SIZE && stacks.length!=SIZE+4) throw new IllegalArgumentException();
        var work = Arrays.stream(stacks).map(ItemStack::copy).toArray(ItemStack[]::new);
        var moves = new ArrayDeque<Move>();
        equip(work,prefs,moves);
        if (prefs.merge()) for (int i=0; i<SIZE; i++) {
            var target=work[i];
            if (locked(prefs,i) || target.isEmpty() || !target.isStackable()) continue;
            for (int j=i+1; j<SIZE && target.getCount()<target.getMaxStackSize(); j++) {
                if (locked(prefs,j) || !ItemStack.isSameItemSameComponents(target,work[j])) continue;
                int count=Math.min(work[j].getCount(),target.getMaxStackSize()-target.getCount());
                var move=new Move(j,i,count);
                move.apply(work);
                moves.add(move);
            }
        }
        var pool=new ArrayList<ItemStack>();
        var target=new ItemStack[SIZE];
        var taken=new HashSet<Integer>();
        for (int i=0; i<SIZE; i++) {
            if (locked(prefs,i)) target[i]=work[i];
            else if (!work[i].isEmpty()) pool.add(work[i]);
        }
        for (int i=0; i<9; i++) {
            Rule rule=prefs.slots().get(i);
            if (rule==Rule.KEEP || rule==Rule.AUTO) continue;
            var item=choose(pool,rank,prefs,rule,Set.of());
            if (item!=null) {
                target[i]=item;
                taken.add(rank.applyAsInt(item));
            }
        }
        // Manual slots always win, even if an earlier slot is automatic.
        var auto=new ArrayList<ItemStack>();
        int automatic=Collections.frequency(prefs.slots(),Rule.AUTO);
        for (Rule rule : List.of(Rule.SWORD,Rule.PICK,Rule.AXE,Rule.FOOD,Rule.BLOCKS,Rule.BOW,Rule.MACE,Rule.TRIDENT,Rule.SPEAR)) {
            if (auto.size()>=automatic) break;
            var item=choose(pool,rank,prefs,rule,taken);
            if (item!=null) {
                taken.add(rank.applyAsInt(item));
                auto.add(item);
            }
        }
        int weapon=-1;
        for (int i=0;i<auto.size();i++) {
            var item=auto.get(i);
            int kind=rank.applyAsInt(item);
            if (accepts(Rule.WEAPON,item,kind) && (weapon<0 || (prefs.strongest() &&
                    strength(item,kind)>strength(auto.get(weapon),rank.applyAsInt(auto.get(weapon)))))) weapon=i;
        }
        if (weapon>0) Collections.swap(auto,0,weapon);
        if (weapon<0) for (int i=0;i<auto.size();i++) if (rank.applyAsInt(auto.get(i))==5) {
            auto.addFirst(auto.remove(i)); break;
        }
        for (int i=0; i<9 && !auto.isEmpty(); i++) if (prefs.slots().get(i)==Rule.AUTO) target[i]=auto.removeFirst();
        if (prefs.bag()!=Bag.KEEP) {
            Comparator<ItemStack> id=Comparator.comparing(a -> BuiltInRegistries.ITEM.getKey(a.getItem()).toString());
            Comparator<ItemStack> size=Comparator.comparingInt(ItemStack::getCount).reversed();
            Comparator<ItemStack> secondary=prefs.bag()==Bag.COUNT ? size.thenComparing(id) : id.thenComparing(size);
            pool.sort(Comparator.comparingInt((ItemStack s) -> rank.applyAsInt(s)==5 ? 1 : 0).thenComparing(secondary));
        }
        // Keep spare gear in the bag, allowing overflow only when every bag slot is needed.
        for (int i=0;i<9;i++) if (prefs.slots().get(i)==Rule.AUTO && target[i]==null) {
            for (int j=0;j<pool.size();j++) {
                int k=rank.applyAsInt(pool.get(j));
                if (k>=3 && k<=6 && k!=5) { target[i]=pool.remove(j); break; }
            }
        }
        for (int i=0;i<9 && pool.size()>27;i++)
            if (target[i]==null) target[i]=pool.removeFirst();
        for (int i=9;i<SIZE && !pool.isEmpty();i++) target[i]=pool.removeFirst();
        for (int i=0; i<SIZE; i++) {
            if (locked(prefs,i)) continue;
            var wanted=target[i]==null ? ItemStack.EMPTY : target[i];
            int j=i;
            while (j<SIZE && (locked(prefs,j) || !ItemStack.matches(work[j],wanted))) j++;
            if (j==SIZE) throw new IllegalStateException("Unmatched organizer stack");
            if (i==j) continue;
            var move=new Move(j,i,0);
            move.apply(work);
            moves.add(move);
        }
        return moves;
    }

    private static ItemStack choose(List<ItemStack> pool, ToIntFunction<ItemStack> rank, SortSettings prefs, Rule rule, Set<Integer> excluded) {
        int best=-1;
        double highest=Double.NEGATIVE_INFINITY;
        for (int i=0;i<pool.size();i++) {
            var item=pool.get(i);
            int kind=rank.applyAsInt(item);
            if (excluded.contains(kind) || !accepts(rule,item,kind)) continue;
            double score=item.isStackable()?item.getCount():strength(item,kind);
            if (best<0 || score>highest || (score==highest && item.getMaxDamage()-item.getDamageValue() >
                    pool.get(best).getMaxDamage()-pool.get(best).getDamageValue())) {
                best=i; highest=score;
            }
            if (!prefs.strongest()) break;
        }
        return best<0 ? null : pool.remove(best);
    }

    public InventorySort(InventoryMenu menu) {
        this.menu=menu;
        var prefs=SortSettings.current();
        int free=8;
        while (free>0 && locked(prefs,free)) free--;
        scratch=free;
        for (int i=0;i<expected.length;i++) expected[i]=menu.getSlot(slot(i)).getItem().copy();
        pending=plan(expected,InventorySort::priority,prefs);
    }

    private boolean valid(Minecraft mc) {
        if (mc.gameMode == null || mc.player == null || mc.player.containerMenu != menu ||
            mc.player.inventoryMenu != menu || !menu.getCarried().isEmpty() || mc.player.isSpectator()) return false;
        for (int i = 0; i < expected.length; i++) {
            var slot = menu.getSlot(slot(i));
            if (!ItemStack.matches(slot.getItem(), expected[i]) || (i < SIZE && !slot.mayPickup(mc.player))) return false;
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
            if (b>=SIZE) {
                var armor=menu.getSlot(slot(b));
                if (!armor.mayPickup(mc.player) || !armor.mayPlace(expected[a])) return false;
            }
            if (move.merge() > 0) {
                click(mc, a, 0, ContainerInput.PICKUP);
                if (!ItemStack.matches(menu.getCarried(), expected[a])) return false;
                click(mc, b, 0, ContainerInput.PICKUP);
                if (!menu.getCarried().isEmpty()) click(mc, a, 0, ContainerInput.PICKUP);
            } else if (a < 9 && b>=SIZE) {
                click(mc,b,a,ContainerInput.SWAP);
            } else if (b < 9) {
                click(mc, a, b, ContainerInput.SWAP);
            } else {
                // A reversible hotbar swap handles backpack and armor moves without
                // activating bundles or other custom cursor-click behavior.
                click(mc, a, scratch, ContainerInput.SWAP);
                click(mc, b, scratch, ContainerInput.SWAP);
                click(mc, a, scratch, ContainerInput.SWAP);
            }
            move.apply(expected);
        }
        return !pending.isEmpty();
    }
}
