package dev.couchcraft.context;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.ChatFormatting;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.Enchantments;
import static dev.couchcraft.context.BedWars.*;

final class BedShop extends ChestMenu {
    static final String[] AXES={"wooden_axe","stone_axe","iron_axe","diamond_axe"};
    static final String[] PICKS={"wooden_pickaxe","iron_pickaxe","golden_pickaxe","diamond_pickaxe"};
    record Offer(String name,String icon,int amount,Item currency,int cost,Runnable buy){}
    final Map<Integer,Offer> offers=new HashMap<>();
    int next;
    void row(int row,String title,String icon){
        next=row*9;
        var header=stack(icon,1);
        header.set(DataComponents.CUSTOM_NAME,Component.literal(title).withStyle(ChatFormatting.AQUA,ChatFormatting.BOLD));
        header.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("Choose an item to the right").withStyle(ChatFormatting.GRAY))));
        getContainer().setItem(next++,header);
    }
    final BedWars game;
    final ServerPlayer owner;
    final Entity vendor;
    final boolean upgrades;
    final Seat s;
    final Base b;
    static final Item I=Items.IRON_INGOT,G=Items.GOLD_INGOT,E=Items.EMERALD,D=Items.DIAMOND;
    BedShop(int id,BedWars game,ServerPlayer p,Entity v,boolean upgrades){
        super(MenuType.GENERIC_9x6,id,p.getInventory(),new SimpleContainer(54),6);
        this.game=game;owner=p;vendor=v;this.upgrades=upgrades;s=game.seat(p);b=s.base;
        draw();
    }
    void offer(String name,String icon,Item currency,int cost,Runnable action){
        offers.put(next++,new Offer(name,icon,1,currency,cost,action));
    }
    void give(ItemStack item){
        if(b.sharp)game.sharpen(item);
        if(!owner.getInventory().add(item)&&!item.isEmpty())game.level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(game.level,owner.getX(),owner.getY(),owner.getZ(),item));
    }
    void item(String id,int n,Item currency,int cost){
        offers.put(next++,new Offer(title(id),id,n,currency,cost,()->give(stack(id,n))));
    }
    void special(String title,String icon,Item currency,int cost){
        offer(title,icon,currency,cost,()->give(BedUtilities.token(title,icon)));
    }
    void bow(String title,Item currency,int cost,boolean punch){
        offer(title,"bow",currency,cost,()->{
            var bow=stack("bow",1);
            game.enchant(bow,Enchantments.POWER,1);
            if(punch)game.enchant(bow,Enchantments.PUNCH,1);
            give(bow);
        });
    }
    static int toolPrice(int nextTier){
        return switch(nextTier){
            case 0,1 -> 10;
            case 2 -> 3;
            case 3 -> 6;
            default -> throw new IllegalArgumentException("Invalid tool tier");
        };
    }
    void tool(boolean pick){
        int tier=pick?s.pick:s.axe;
        String[] ids=pick?PICKS:AXES;
        if(tier==3)return;
        String id=ids[tier+1];
        offer(title(id),id,tier<=0?I:G,toolPrice(tier+1),()->{
            if(pick)s.pick++;else s.axe++;
            if(tier>=0)for(int i=0;i<36;i++)if(owner.getInventory().getItem(i).getItem()==stack(ids[tier],1).getItem()){
                owner.getInventory().setItem(i,ItemStack.EMPTY);break;
            }
            give(stack(id,1));
        });
    }
    void armor(int n,String type,Item currency,int cost){
        if(s.armor<n)offer("Permanent "+title(type)+" Legs + Boots",type+"_leggings",currency,cost,()->{
            s.armor=n;game.gear(owner,false);
        });
    }
    static String title(String id){
        var words=id.split("_");
        for(int i=0;i<words.length;i++)words[i]=Character.toUpperCase(words[i].charAt(0))+words[i].substring(1);
        return String.join(" ",words);
    }
    void items(){
        row(0,"Blocks","bricks");
        item(b.color+"_wool",16,I,4);
        item("ladder",8,I,4);
        item(b.color+"_stained_glass",4,I,12);
        item(b.color+"_terracotta",24,I,16);
        item("end_stone",12,I,24);
        item("oak_planks",16,G,4);
        item("obsidian",4,E,4);

        row(1,"Combat","shield");
        item("stone_sword",1,I,10);
        item("iron_sword",1,G,7);
        item("diamond_sword",1,E,4);
        offer("Knockback Stick","stick",G,5,()->{
            var stick=stack("stick",1);game.enchant(stick,Enchantments.KNOCKBACK,1);give(stick);
        });
        next=15;
        armor(1,"chainmail",I,30);
        next=16;armor(2,"iron",G,12);
        next=17;armor(3,"diamond",E,6);

        row(2,"Tools and Bows","anvil");
        tool(true);
        next=20;tool(false);
        next=21;
        if(!s.shears)offer("Permanent Shears","shears",I,20,()->{s.shears=true;give(stack("shears",1));});
        next=23;
        item("arrow",6,G,2);item("bow",1,G,12);
        bow("Power I Bow",G,20,false);
        bow("Punch I + Power I",E,6,true);

        row(3,"Potions and Healing","brewing_stand");
        item("golden_apple",1,G,3);
        special("Magic Milk","milk_bucket",G,4);
        special("Speed II • 45s","potion",E,1);
        special("Jump V • 45s","potion",E,1);
        special("Invisibility • 30s","potion",E,2);

        row(4,"Utility","chest_minecart");
        special("Pop-Up Tower","chest",I,24);
        special("Water","water_bucket",G,3);
        item("sponge",6,G,3);
        special("Bridge Egg","egg",E,1);
        item("ender_pearl",1,E,4);

        row(5,"Explosives and Mobs","blaze_powder");
        special("Fireball","fire_charge",I,40);
        special("TNT","tnt",G,4);
        special("Bed Bug","snowball",I,30);
        special("Dream Defender","iron_golem_spawn_egg",I,120);
    }
    void refresh(){
        for(var p:game.players())if(game.live(p)&&game.seat(p).base==b)game.gear(p,false);
    }
    void team(){
        row(3,"Buy a Trap","tripwire_hook");
        if(b.intact&&b.traps.size()<3){
            int cost=1<<b.traps.size();
            for(String t:List.of("Fatigue","Alarm","Counter","Blindness"))
                offer(t+" Trap • "+b.traps.size()+"/3 queued",switch(t){
                    case "Fatigue"->"iron_pickaxe";case "Alarm"->"bell";case "Counter"->"feather";default->"ink_sac";
                },D,cost,()->b.traps.add(t));
        }
        row(4,"Trap Queue","clock");
        for(var t:b.traps){
            var icon=stack("paper",1);
            icon.set(DataComponents.CUSTOM_NAME,Component.literal((next-36)+". "+t));
            getContainer().setItem(next++,icon);
        }
        row(0,"Base","beacon");
        if(!b.heal)offer("Heal Pool","beacon",D,1,()->b.heal=true);
        row(1,"Combat","shield");
        if(b.protection<4)offer("Protection "+(b.protection+1),"iron_chestplate",D,2<<b.protection,()->{b.protection++;refresh();});
        next=11;
        if(b.miner<2)offer("Maniac Miner "+(b.miner+1),"golden_pickaxe",D,2<<b.miner,()->b.miner++);
        next=2;
        if(b.income<4)offer(new String[]{"Iron","Gold","Emerald","Molten"}[b.income]+" Forge","furnace",D,2*(b.income+1),()->b.income++);
        next=12;
        if(!b.sharp)offer("Sharpness I","iron_sword",D,4,()->{b.sharp=true;refresh();});
        next=3;
        if(game.dragons&&!b.dragon&&game.event<6)offer("Dragon Buff","dragon_egg",D,5,()->b.dragon=true);
    }
    void draw(){
        offers.clear();
        getContainer().clearContent();
        if(upgrades)team();else items();
        for(int i:offers.keySet()){
            var o=offers.get(i);
            var icon=stack(o.icon,o.amount);
            icon.set(DataComponents.CUSTOM_NAME,Component.literal(o.name));
            var price=Component.literal(o.cost+" "+(o.currency==I?"Iron":o.currency==G?"Gold":o.currency==D?"Diamonds":"Emeralds"))
                .withStyle(o.currency==I?ChatFormatting.WHITE:o.currency==G?ChatFormatting.GOLD:o.currency==D?ChatFormatting.AQUA:ChatFormatting.GREEN);
            icon.set(DataComponents.LORE,new ItemLore(List.of(price)));
            getContainer().setItem(i,icon);
        }
    }
    @Override public boolean stillValid(Player p){
        return p==owner&&game.live(p)&&vendor.isAlive()&&p.distanceToSqr(vendor)<36&&game.seat(p)==s;
    }
    @Override public void clicked(int i,int button,ContainerInput input,Player p){
        if(input!=ContainerInput.PICKUP||!stillValid(p)||!offers.containsKey(i))return;
        var old=offers.get(i);
        draw();
        if(!offers.containsKey(i)||!old.name.equals(offers.get(i).name)||old.cost!=offers.get(i).cost)return;
        var inv=p.getInventory();
        int need=old.cost;
        int total=0;
        for(int k=0;k<36;k++)if(inv.getItem(k).getItem()==old.currency)total+=inv.getItem(k).getCount();
        if(total<need){hint(owner,"Not enough resources");return;}
        for(int k=0;k<36&&need>0;k++)if(inv.getItem(k).getItem()==old.currency)need-=inv.removeItem(k,need).getCount();
        offers.get(i).buy.run();
        draw();
        broadcastChanges();
    }
    @Override public ItemStack quickMoveStack(Player p,int i){return ItemStack.EMPTY;}
}
