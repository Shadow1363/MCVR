package dev.couchcraft.context;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import static dev.couchcraft.context.BedWars.*;

final class BedChecks {
    private static void check(boolean b){if(!b)throw new AssertionError("Airshow check failed");}
    static void run(){
        var game=MinigameCatalog.GAMES.stream().filter(g->g.id().equals("bedwars")).findFirst().orElseThrow();
        check(game.trigger()==105 && game.presets().values().stream().allMatch(game::valid));
        check(game.settings().get(4).key().equals("auto_tools")&&game.defaults()[4]==0);
        var tools=new Seat();
        tools.startingTools(false);
        tools.downgradeTools();
        check(tools.pick==-1&&tools.axe==-1);
        tools.pick=0;
        tools.downgradeTools();
        check(tools.pick==0&&tools.axe==-1);
        tools.startingTools(true);
        check(tools.pick==0&&tools.axe==0);
        tools.pick=3;tools.axe=1;
        tools.downgradeTools();
        check(tools.pick==2&&tools.axe==0);
        check(BedShop.toolPrice(0)==10&&BedShop.toolPrice(1)==10&&BedShop.toolPrice(2)==3&&BedShop.toolPrice(3)==6);
        var pts=new HashMap<String,BlockPos>();
        for(var p:game.worlds().getFirst().points())pts.put(p.id(),new BlockPos(p.x(),p.y(),p.z()));
        var roster=new ArrayList<Seat>();
        for(int i=0;i<8;i++){
            var base=new Base(i,pts);
            check(base.upgrades.equals(base.spawn.relative(base.inward.getClockWise(),5).relative(base.inward.getOpposite())));
            check(base.shop.equals(base.spawn.relative(base.inward.getCounterClockWise(),5).relative(base.inward.getOpposite())));
            for(var kind:List.of("_terracotta","_stained_glass"))check(stack(base.color+kind,1).getItem()!=Items.AIR);
            var death=deathMessage("Player1",base,false,5);
            check(death.getString().contains("Respawning in 5s"));
            check(deathMessage("Player1",base,true,0).getString().contains("Player1 has been eliminated!"));
            check(teamName("Player1",base).getStyle().getColor()!=null);
            check(Character.isUpperCase(base.name().charAt(0)));
            var center=net.minecraft.world.phys.Vec3.atBottomCenterOf(base.shop);
            var stall=new Stall(center,base.inward);
            var inside=center.add(.1,0,.1);
            check(stall.constrain(inside).equals(inside));
            var edge=stall.constrain(center.add(8,2,8)).subtract(center);
            check(edge.y==0 && Math.abs(Math.max(edge.x,edge.z)-.68)<.001 && Math.abs(Math.min(edge.x,edge.z)-.18)<.001);
            check(stack(base.color+"_bed",1).getItem()!=Items.AIR);
            check(base.isBed(base.bed.relative(base.inward)) && !base.isBed(base.spawn));
            check(stack(base.color+"_wool",16).getItem()!=Items.AIR);
            for(int n=0;n<2;n++){
                var s=new Seat();s.base=base;roster.add(s);
                check(ready(roster,roster.size())==(roster.size()>2));
            }
        }
        check(ready(List.of(roster.get(0),roster.get(2)),2));
        check(!ready(List.of(roster.get(0),roster.get(1),roster.get(1),roster.get(2)),4));
        check(!ready(roster,17));
        check(!ready(List.of(new Seat(),roster.get(0)),2));
        check(inside(new BlockPos(0,50,0))&&inside(new BlockPos(0,101,0)));
        check(!inside(new BlockPos(0,49,0))&&!inside(new BlockPos(0,102,0)));
        check(Arrays.equals(EVENTS,new int[]{300,660,1020,1380,1740,2340,2940}));
        check(interval(true,0)==30&&interval(true,1)==23&&interval(true,3)==15);
        check(interval(false,1)==60&&interval(false,2)==45&&interval(false,4)==30);
        check(secondsLeft(0,600)==30&&secondsLeft(580,600)==1&&secondsLeft(600,600)==30);
        check(dev.couchcraft.mixin.BedDisplayAccess.class.isAssignableFrom(net.minecraft.world.entity.Display.class));
        check(dev.couchcraft.mixin.BedTextAccess.class.isAssignableFrom(net.minecraft.world.entity.Display.TextDisplay.class));
        for(var entry:Map.of("Fireball","fire_charge","Dream Defender","iron_golem_spawn_egg").entrySet()){
            var token=BedUtilities.token(entry.getKey(),entry.getValue());
            check(token.isStackable()&&!token.isDamageableItem());
            check(net.minecraft.world.item.ItemStack.isSameItemSameComponents(token,BedUtilities.token(entry.getKey(),entry.getValue())));
            token.setCount(64);
            check(net.minecraft.world.item.ItemStack.validateStrict(token).isSuccess());
            token.shrink(1);
            check(token.getCount()==63);
        }
        check(!BedUtilities.token("TNT","tnt").isStackable());
        check(Arrays.stream(net.minecraft.client.server.IntegratedServer.class.getDeclaredMethods())
            .anyMatch(m->m.getName().contains("mcvr$restoreAirshow")));
        check(BedUtilities.MOB_LIFETIME==2400&&BedUtilities.DEFENDER_HEALTH==40);
        check(!BedUtilities.inArena(pts.get("lobby"))&&BedUtilities.inArena(new BlockPos(0,34,0)));
        check(BedUtilities.inArena(new BlockPos(0,101,0))&&!BedUtilities.inArena(new BlockPos(0,102,0)));
        System.out.println("PASS BedWars tool progression and colored death notices");
        System.out.println("PASS BedWars stack validation, mob limits and dragon bounds");
        check(BedUtilities.token("TNT","tnt").getHoverName().getString().equals("TNT"));
        for(var entry:Map.of(
            net.minecraft.world.inventory.CraftingMenu.class,"mcvr$noCraft",
            net.minecraft.server.level.ServerPlayerGameMode.class,"mcvr$protect",
            net.minecraft.world.item.BlockItem.class,"mcvr$limit",
            net.minecraft.world.level.material.FlowingFluid.class,"mcvr$flow",
            net.minecraft.world.entity.npc.villager.Villager.class,"mcvr$trade",
            net.minecraft.client.server.IntegratedServer.class,"mcvr$capacity").entrySet())
            check(Arrays.stream(entry.getKey().getDeclaredMethods()).anyMatch(m->m.getName().contains(entry.getValue())));
        System.out.println("PASS BedWars teams, build bounds, schedule, Airshow map and server mixins");
    }
}
