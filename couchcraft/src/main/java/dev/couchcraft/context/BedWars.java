package dev.couchcraft.context;

import java.util.*;
import dev.couchcraft.mixin.BedDisplayAccess;
import dev.couchcraft.mixin.BedTextAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.scores.ScoreHolder;

/** One server-thread match per integrated server. All geometry comes from the pinned world. */
public final class BedWars {
    public interface Access { BedWars mcvr$beds(); }
    public static BedWars get(Level world) {
        if (!(world instanceof ServerLevel s) || !(s.getServer() instanceof Access a) || s!=s.getServer().overworld())return null;
        var match=a.mcvr$beds();
        return match!=null&&match.prepared?match:null;
    }
    static final String[] COLORS={"red","blue","cyan","lime","yellow","gray","white","pink"};
    static final String[] CHAT={"red","blue","aqua","green","yellow","dark_gray","white","light_purple"};
    static final int[] DYE={0xb02e26,0x3c44aa,0x169c9c,0x80c71f,0xfed83d,0x474f52,0xf9fffe,0xf38baa};
    static final int[] EVENTS={300,660,1020,1380,1740,2340,2940};
    static final String[] NAMES={"Diamonds II","Emeralds II","Diamonds III","Emeralds III","Bed Destruction","Sudden Death","Draw"};
    static final class Base {
        final int id;
        final String color;
        String name(){return Character.toUpperCase(color.charAt(0))+color.substring(1);}
        final BlockPos bed,spawn,forge,shop,upgrades;
        final Direction inward;
        boolean intact,heal,sharp,dragon;
        int protection,miner,income;
        final Queue<String> traps=new ArrayDeque<>();
        Base(int id,Map<String,BlockPos> points) {
            this.id=id;
            color=COLORS[id];
            bed=points.get(color+"_bed");
            spawn=points.get(color+"_spawn");
            forge=points.get(color+"_forge");
            shop=points.get(color+"_shop");
            upgrades=points.get(color+"_upgrades");
            inward=Direction.getApproximateNearest(bed.getX()-spawn.getX(),0,bed.getZ()-spawn.getZ());
        }
        boolean near(Entity p) { return spawn.distToCenterSqr(p.position())<144; }
        boolean isBed(BlockPos pos) { return bed.equals(pos)||bed.relative(inward).equals(pos); }
    }
    static final class Seat {
        Base base;
        int armor,wait,milk;
        // -1 is unpurchased. Tier zero is permanent wood.
        int pick=-1,axe=-1;
        void startingTools(boolean enabled){pick=axe=enabled?0:-1;}
        void downgradeTools(){
            if(pick>0)pick--;
            if(axe>0)axe--;
        }
        boolean shears,out;
        final Set<Base> entered=new HashSet<>();
        boolean playing(){return base!=null&&!out&&wait==0;}
    }
    final IntegratedServer server;
    final ServerLevel level;
    final Map<String,BlockPos> points=new HashMap<>();
    final Map<UUID,Seat> seats=new HashMap<>();
    final Base[] bases=new Base[8];
    final Set<BlockPos> placed=new HashSet<>();
    record Stall(Vec3 center,Direction axis) {
        // Leave room for the 0.6-wide villager inside the two adjacent lanterns.
        Vec3 constrain(Vec3 pos){
            double x=axis.getStepX()==0?.18:.68;
            double z=axis.getStepZ()==0?.18:.68;
            return new Vec3(Math.clamp(pos.x,center.x-x,center.x+x),center.y,
                Math.clamp(pos.z,center.z-z,center.z+z));
        }
    }
    final Map<UUID,Stall> shops=new HashMap<>();
    final BedUtilities utilities;
    final Map<BlockPos,Display.TextDisplay> labels=new HashMap<>();
    int phase=-1,ticks,event,pace,delay,income;
    boolean dragons,prepared;
    BedWars(IntegratedServer server,MinigameCatalog.Game game) {
        this.server=server;
        level=server.overworld();
        utilities=new BedUtilities(this);
        for(var p:game.worlds().getFirst().points()) points.put(p.id(),new BlockPos(p.x(),p.y(),p.z()));
        for(int i=0;i<8;i++) bases[i]=new Base(i,points);
    }
    List<ServerPlayer> players(){return server.getPlayerList().getPlayers();}
    Seat seat(Player p){return seats.get(p.getUUID());}
    boolean live(Player p){return phase==1 && seat(p)!=null && seat(p).playing() && p.isAlive() && !p.isSpectator();}
    void cmd(String line){server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),line);}
    void as(ServerPlayer p,String line){server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(p).withSuppressedOutput(),line);}
    void say(String s){for(var p:players()) p.sendSystemMessage(Component.literal(s));}
    static void hint(ServerPlayer p,String s){p.sendSystemMessage(Component.literal(s),true);}
    int score(String objective,ScoreHolder who) {
        var board=server.getScoreboard();
        var obj=board.getObjective(objective);
        var val=obj==null?null:board.getPlayerScoreInfo(who,obj);
        return val==null?0:val.value();
    }
    int config(String key){return score("global",ScoreHolder.forNameOnly(key));}
    void set(String key,int n){cmd("scoreboard players set "+key+" internal "+n);}
    void phase(int n){phase=n; ticks=0;set("period",n);}
    static ItemStack stack(String id,int count){return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)),count);}
    void move(ServerPlayer p,BlockPos pos,float yaw) {
        p.teleportTo(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,Set.of(),yaw,0,true);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance=0;
    }
    void clean(ServerPlayer p) {
        p.closeContainer();
        p.getInventory().clearContent();
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        as(p,"scoreboard players set @s bw_dead 0");
    }
    void lobby(ServerPlayer p) {
        clean(p);
        p.getEnderChestInventory().clearContent();
        p.setGameMode(GameType.ADVENTURE);
        move(p,points.get("lobby"),0);
        as(p,"team leave @s");
        as(p,"scoreboard players set @s bw_use 0");
        seats.put(p.getUUID(),new Seat());
        selectors(p);
    }
    static boolean ready(Collection<Seat> roster,int players) {
        if(players<2||players>16||roster.size()!=players)return false;
        Set<Base> teams=new HashSet<>();
        int[] counts=new int[8];
        for(Seat s:roster){
            if(s.base==null||s.out||++counts[s.base.id]>2)return false;
            teams.add(s.base);
        }
        return teams.size()>=2;
    }
    int count(Base b){return (int)seats.values().stream().filter(s->s.base==b&&!s.out).count();}
    void selectors(ServerPlayer p) {
        p.getInventory().clearContent();
        for(Base b:bases) {
            var wool=stack("carrot_on_a_stick",1);
            wool.set(DataComponents.ITEM_MODEL,Identifier.parse(b.color+"_wool"));
            wool.set(DataComponents.CUSTOM_NAME,Component.literal(b.name()+" • "+count(b)+"/2"));
            wool.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,seat(p).base==b);
            p.getInventory().setItem(b.id,wool);
        }
    }
    void choose(ServerPlayer p) {
        as(p,"scoreboard players set @s bw_use 0");
        int i=p.getInventory().getSelectedSlot();
        if(i>=8)return;
        Base b=bases[i];
        if(seat(p).base!=b&&count(b)>=2){hint(p,"Team full • choose another color");return;}
        seat(p).base=b;
        as(p,"team join bw_"+b.color+" @s");
        for(var q:players())if(seat(q)!=null) selectors(q);
        hint(p,"Joined "+b.name());
    }
    void bed(Base b,boolean intact) {
        boolean destroyed=b.intact&&!intact;
        b.intact=intact;
        // Change both halves before shape updates can make the other half drop.
        int flags=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS;
        for(boolean head:new boolean[]{false,true}) {
            var pos=head?b.bed:b.bed.relative(b.inward);
            var state=BuiltInRegistries.BLOCK.getValue(Identifier.parse(b.color+"_bed")).defaultBlockState();
            level.setBlock(pos,intact?state.setValue(BedBlock.FACING,b.inward.getOpposite())
                .setValue(BedBlock.PART,head?BedPart.HEAD:BedPart.FOOT):Blocks.AIR.defaultBlockState(),flags);
        }
        if(destroyed){
            var bedItem=stack(b.color+"_bed",1).getItem();
            for(var e:level.getEntitiesOfClass(ItemEntity.class,new AABB(b.bed).inflate(2)))
                if(e.getItem().getItem()==bedItem)e.discard();
            cmd("clear @a minecraft:"+b.color+"_bed");
        }
    }
    void moveVendors(){
        for(var entry:shops.entrySet()){
            if(!(level.getEntity(entry.getKey()) instanceof net.minecraft.world.entity.npc.villager.Villager v))continue;
            var stall=entry.getValue();
            Vec3 inside=stall.constrain(v.position());
            if(inside.distanceToSqr(v.position())>0.0001){
                v.setPos(inside);
                v.setDeltaMovement(Vec3.ZERO);
                v.getNavigation().stop();
            }
            // MoveControl consumes a destination in one tick. Give each vendor
            // a short walk, then leave the AI free to turn toward customers.
            int cycle=Math.floorMod(ticks+v.getId()*17,100);
            if(cycle%50<16){
                double offset=cycle<50?.48:-.48;
                var target=stall.center.add(stall.axis.getStepX()*offset,0,stall.axis.getStepZ()*offset);
                if(inside.distanceToSqr(target)>.018)
                    v.getMoveControl().setWantedPosition(target.x,target.y,target.z,.35);
            }
        }
    }
    void merchant(Base b,boolean upgrades) {
        BlockPos pos=upgrades?b.upgrades:b.shop;
        var v=EntityTypes.VILLAGER.create(level,EntitySpawnReason.COMMAND);
        if(v==null)return;
        // Center each vendor across the two lanterns, allowing for carpet on Yellow.
        double lift=level.getBlockState(pos).getCollisionShape(level,pos).isEmpty()?0:0.0625;
        v.setPos(Vec3.atBottomCenterOf(pos).add(b.inward.getStepX()*.5,lift,b.inward.getStepZ()*.5));
        v.setYRot(Direction.getApproximateNearest(b.spawn.getX()-pos.getX(),0,b.spawn.getZ()-pos.getZ()).toYRot());
        v.setHomeTo(pos,1);v.setPermanentlyInvulnerable(true);v.setPersistenceRequired();
        v.setCustomName(Component.literal(upgrades?"Team Upgrades":"Item Shop"));
        v.setCustomNameVisible(true);
        v.addTag("bw_vendor");
        if(upgrades)v.addTag("bw_upgrades");
        shops.put(v.getUUID(),new Stall(v.position(),b.inward));
        level.addFreshEntity(v);
    }
    public boolean open(ServerPlayer p,Entity vendor) {
        if(!shops.containsKey(vendor.getUUID()))return false;
        if(live(p)) {
            boolean upgrades=vendor.entityTags().contains("bw_upgrades");
            p.openMenu(new SimpleMenuProvider((id,inv,who)->new BedShop(id,this,p,vendor,upgrades),
                Component.literal(upgrades?"Team Upgrades":"Item Shop")));
        }
        return true;
    }
    void start() {
        set("#bw_start",0);
        if(!ready(seats.values(),players().size())) {
            say("Choose wool first • 2–16 players on at least two teams.");return;
        }
        pace=Math.clamp(config("pace"),1,5);
        delay=Math.clamp(config("respawn"),1,5)*20;
        income=Math.clamp(config("income"),1,2);
        dragons=config("dragons")==1;
        boolean autoTools=config("auto_tools")==1;
        for(Seat s:seats.values())s.startingTools(autoTools);
        event=0;
        phase(0);
        set("#mcvr_return",0);
        for(Base b:bases){
            bed(b,count(b)>0);
            merchant(b,false);merchant(b,true);
        }
        for(var p:players()) spawn(p);
        cmd("bossbar set bedwars:clock players @a");
        cmd("bossbar set bedwars:clock visible true");
        cmd("bossbar set bedwars:clock max 100");
        cmd("title @a reset");
        cmd("title @a title \"Defend your bed!\"");
    }
    void enchant(ItemStack item,net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key,int n){
        if(n>0)item.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key),n);
    }
    void gear(ServerPlayer p,boolean fresh) {
        Seat s=seat(p); Base b=s.base;
        String lower=new String[]{"leather","chainmail","iron","diamond"}[s.armor];
        for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)) {
            String id=switch(slot){case HEAD->"leather_helmet";case CHEST->"leather_chestplate";case LEGS->lower+"_leggings";default->lower+"_boots";};
            var item=stack(id,1);
            if(id.startsWith("leather"))item.set(DataComponents.DYED_COLOR,new DyedItemColor(DYE[b.id]));
            enchant(item,Enchantments.PROTECTION,b.protection);
            if(slot==EquipmentSlot.HEAD)enchant(item,Enchantments.AQUA_AFFINITY,1);
            p.setItemSlot(slot,item);
        }
        if(fresh){
            p.getInventory().setSelectedSlot(0);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(0));
            p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
            p.getInventory().setItem(0,stack("wooden_sword",1));
            if(s.pick>=0)p.getInventory().setItem(1,stack(BedShop.PICKS[s.pick],1));
            if(s.axe>=0)p.getInventory().setItem(2,stack(BedShop.AXES[s.axe],1));
            if(s.shears)p.getInventory().setItem(3,stack("shears",1));
        }
        if(b.sharp)for(int i=0;i<36;i++) sharpen(p.getInventory().getItem(i));
    }
    void sharpen(ItemStack stack){
        if(stack.typeHolder().is(net.minecraft.tags.ItemTags.SWORDS)||stack.typeHolder().is(net.minecraft.tags.ItemTags.AXES))enchant(stack,Enchantments.SHARPNESS,1);
    }
    void spawn(ServerPlayer p) {
        clean(p);
        var s=seat(p);
        s.wait=s.milk=0;s.entered.clear();
        move(p,s.base.spawn,s.base.inward.toYRot());
        p.setGameMode(phase==0?GameType.ADVENTURE:GameType.SURVIVAL);
        gear(p,true);
        effect(p,MobEffects.RESISTANCE,60,4);
    }
    static void effect(ServerPlayer p,Holder<MobEffect> type,int duration,int amp){p.addEffect(new MobEffectInstance(type,duration,amp));}
    static boolean inside(BlockPos pos) {
        return pos.getY()>=50&&pos.getY()<=101&&Math.abs(pos.getX())<=100&&Math.abs(pos.getZ())<=100;
    }
    public boolean canPlace(BlockPos pos) {
        if(phase!=1||!inside(pos))return false;
        for(Base b:bases) if(b.spawn.distSqr(pos)<5||b.forge.distSqr(pos)<4||b.shop.distSqr(pos)<3||b.upgrades.distSqr(pos)<3)return false;
        for(int i=0;i<4;i++)if(points.get("diamond"+i).equals(pos)||points.get("emerald"+i).equals(pos))return false;
        return true;
    }
    public void track(BlockPos pos){placed.add(pos.immutable());}
    public boolean allowBreak(ServerPlayer p,BlockPos pos) {
        if(!live(p))return false;
        for(Base b:bases)if(b.intact&&b.isBed(pos)){
            if(seat(p).base==b){hint(p,"Protect your own bed!");return false;}
            bed(b,false);
            announce(Component.empty().append(teamName(p.getScoreboardName(),seat(p).base))
                .append(" destroyed the ").append(teamName(b.name(),b)).append(" bed!"));
            return false;
        }
        return placed.contains(pos);
    }
    boolean full(BlockPos pos,Item item,int cap) {
        int n=0;
        for(var e:level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(1.6)))
            if(e.getItem().getItem()==item)n+=e.getItem().getCount();
        return n>=cap;
    }
    void drop(BlockPos pos,Item item,int cap) {
        if(full(pos,item,cap))return;
        var e=new ItemEntity(level,pos.getX()+.5,pos.getY()+.2,pos.getZ()+.5,new ItemStack(item));
        e.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(e);
    }
    static int interval(boolean diamond,int event){
        return diamond?(event>=3?15:event>=1?23:30):(event>=4?30:event>=2?45:60);
    }
    static int secondsLeft(int tick,int intervalTicks){
        return (intervalTicks-tick%intervalTicks+19)/20;
    }
    void label(BlockPos pos,Component text,double height){
        var entity=labels.get(pos);
        if(entity==null||!entity.isAlive()){
            if(!level.hasChunkAt(pos))return;
            entity=EntityTypes.TEXT_DISPLAY.create(level,EntitySpawnReason.COMMAND);
            if(entity==null)return;
            entity.setPos(Vec3.atBottomCenterOf(pos).add(0,height,0));
            entity.addTag("bw_label");
            ((BedDisplayAccess)entity).mcvr$billboard(Display.BillboardConstraints.CENTER);
            if(!level.addFreshEntity(entity))return;
            labels.put(pos,entity);
        }
        ((BedTextAccess)entity).mcvr$text(text);
    }
    int forgeRate(Base b){return switch(b.income){case 0->20;case 1->14;case 4->7;default->10;};}
    String nextDrop(BlockPos pos,Item item,int cap,int period){
        if(full(pos,item,cap))return "Full";
        if(period<10)return "<0.5s";
        if(period<=20)return ((period-ticks%period)/20.0)+"s";
        return secondsLeft(ticks,period)+"s";
    }
    void countdowns(){
        for(Base b:bases){
            int rate=forgeRate(b);
            var line=Component.literal("Iron "+nextDrop(b.forge,Items.IRON_INGOT,48,rate/income)).withStyle(ChatFormatting.WHITE)
                .append(Component.literal(" • Gold "+nextDrop(b.forge,Items.GOLD_INGOT,16,rate*6/income)).withStyle(ChatFormatting.GOLD));
            if(b.income>=3)line.append(Component.literal(" • Emerald "+nextDrop(b.forge,Items.EMERALD,2,rate*120/income)).withStyle(ChatFormatting.GREEN));
            label(b.forge,line,1.6);
        }
        for(boolean diamond:new boolean[]{true,false}){
            int tier=diamond?(event>=3?3:event>=1?2:1):(event>=4?3:event>=2?2:1);
            for(int i=0;i<4;i++){
                var pos=points.get((diamond?"diamond":"emerald")+i);
                String next=nextDrop(pos,diamond?Items.DIAMOND:Items.EMERALD,diamond?4:2,20*interval(diamond,event));
                var line=Component.literal((diamond?"Diamond ":"Emerald ")+("I".repeat(tier))+" • "+next)
                    .withStyle(diamond?ChatFormatting.AQUA:ChatFormatting.GREEN);
                label(pos,line,2.1);
            }
        }
    }
    void generate(){
        for(Base b:bases){
            int rate=forgeRate(b);
            if(ticks%Math.max(1,rate/income)==0)drop(b.forge,Items.IRON_INGOT,48);
            if(ticks%(rate*6/income)==0)drop(b.forge,Items.GOLD_INGOT,16);
            if(b.income>=3&&ticks%(rate*120/income)==0)drop(b.forge,Items.EMERALD,2);
        }
        for(int i=0;i<4;i++){
            if(ticks%(20*interval(true,event))==0)drop(points.get("diamond"+i),Items.DIAMOND,4);
            if(ticks%(20*interval(false,event))==0)drop(points.get("emerald"+i),Items.EMERALD,2);
        }
    }
    void traps(ServerPlayer p,Seat s){
        if(s.base.heal&&s.base.near(p))effect(p,MobEffects.REGENERATION,50,0);
        if(s.base.miner>0)effect(p,MobEffects.HASTE,50,s.base.miner-1);
        for(Base b:bases){
            if(!b.near(p)){s.entered.remove(b);continue;}
            if(!b.intact||s.base==b||!s.entered.add(b)||s.milk>0||b.traps.isEmpty())continue;
            String trap=b.traps.remove();
            switch(trap){
                case "Fatigue" -> effect(p,MobEffects.MINING_FATIGUE,160,0);
                case "Alarm" -> {p.removeEffect(MobEffects.INVISIBILITY);effect(p,MobEffects.GLOWING,160,0);}
                case "Blindness" -> {effect(p,MobEffects.BLINDNESS,160,0);effect(p,MobEffects.SLOWNESS,160,0);}
            }
            for(var q:players())if(live(q)&&seat(q).base==b){
                q.sendSystemMessage(Component.literal(trap+" trap triggered at your base!"));
                if(trap.equals("Counter")&&b.near(q)){
                    effect(q,MobEffects.SPEED,300,1); effect(q,MobEffects.JUMP_BOOST,300,1);
                }
            }
        }
    }
    static Component teamName(String text,Base base){
        return Component.literal(text).withStyle(ChatFormatting.valueOf(CHAT[base.id].toUpperCase(Locale.ROOT)),ChatFormatting.BOLD);
    }
    static Component deathMessage(String player,Base base,boolean eliminated,int seconds){
        return Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
            .append(Component.literal("☠").withStyle(ChatFormatting.RED)).append("] ")
            .append(teamName(player,base))
            .append(eliminated?Component.literal(" has been eliminated!").withStyle(ChatFormatting.DARK_RED)
                :Component.literal(" died. Respawning in "+seconds+"s.").withStyle(ChatFormatting.GRAY));
    }
    void announce(Component message){
        for(var viewer:players())viewer.sendSystemMessage(message);
    }
    void update(ServerPlayer p){
        var s=seat(p);
        if(!p.isAlive()||s.out)return;
        if(s.wait>0){
            if(--s.wait==0)spawn(p);
            else if(s.wait%20==0)hint(p,"Respawn in "+s.wait/20+"s");
            return;
        }
        if(p.getY()<48||score("bw_dead",p)>0){
            clean(p);
            p.setGameMode(GameType.SPECTATOR);
            move(p,points.get("lobby"),0);
            announce(deathMessage(p.getScoreboardName(),s.base,!s.base.intact,delay/20));
            if(s.base.intact){
                s.wait=delay;
                s.downgradeTools();
                hint(p,"Respawn in "+delay/20+"s");
            } else {
                s.out=true;
                cmd("execute as @a at @s run playsound minecraft:entity.lightning_bolt.thunder player @s");
            }
            return;
        }
        if(s.milk>0)s.milk--;
        if(ticks%10==0){
            p.getFoodData().setFoodLevel(20);
            traps(p,s);
        }
    }
    void finish(String message){
        say(message);
        cmd("title @a reset");
        cmd("title @a title \""+message+"\"");
        cmd("bossbar set bedwars:clock visible false");
        cmd("gamerule pvp false");
        phase(2);
        utilities.clear();
        for(var p:players())if(p.isAlive())lobby(p);
    }
    void clock(){
        int sec=ticks*pace/20;
        if(sec>=EVENTS[event]){
            say(NAMES[event]);
            if(event==4)for(Base b:bases)bed(b,false);
            if(event==5){
                cmd("title @a times 10 60 20");
                cmd(dragons?"title @a subtitle \"The dragons have arrived!\"":"title @a subtitle \"Last team standing wins!\"");
                cmd("title @a title {\"text\":\"SUDDEN DEATH\",\"color\":\"red\",\"bold\":true}");
                if(dragons)for(Base b:bases)if(count(b)>0)utilities.dragon(b);
            }
            if(++event==EVENTS.length){finish("Draw");return;}
        }
        int left=EVENTS[event]-sec;
        int total=EVENTS[event]-(event==0?0:EVENTS[event-1]);
        cmd("bossbar set bedwars:clock value "+(100*left/total));
        cmd("bossbar set bedwars:clock name \""+NAMES[event]+" • "+String.format(Locale.ROOT,"%d:%02d",left/60,left%60)+"\"");
        cmd("bossbar set bedwars:clock players @a");
    }
    void reset(){
        labels.clear();
        shops.clear();
        var stale=new ArrayList<Entity>();
        for(Entity e:level.getAllEntities())
            if(e.entityTags().contains("bw_label")||e.entityTags().contains("bw_vendor")||e.entityTags().contains("bw_guard"))stale.add(e);
        stale.forEach(Entity::discard);
        cmd("kill @e[type=item]");
        cmd("kill @e[type=arrow]");
        for(int i=0;i<8;i++){
            Base b=bases[i]=new Base(i,points);
            bed(b,true);
            for(int j=-5;j<=5;j++)for(int k=-5;k<=5;k++){
                var pos=b.spawn.offset(j,0,k);
                if(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)chest.clearContent();
            }
        }
        seats.clear();
        for(var p:players())if(p.isAlive())lobby(p);
        phase(-1);
        set("#mcvr_return",0);
        say("Use wool to join a team • P1 holds D-pad Right to start");
    }
    public void restoreBeforeSave(){
        // A normal exit can interrupt sudden death or the batched lobby reset.
        if(prepared && server.isSameThread())utilities.restore(Integer.MAX_VALUE);
    }
    void tick(){
        if(players().isEmpty())return;
        if(!prepared){
            if(level.getBlockState(points.get("lobby").below()).getBlock()!=BuiltInRegistries.BLOCK.getValue(Identifier.parse("brown_stained_glass")))return;
            // Verify a fixed feature at every base before modifying the arena.
            for(Base b:bases)if(level.getBlockState(b.spawn.below()).getBlock()!=Blocks.OAK_PLANKS){
                if(server.getTickCount()%200==0)say("BedWars requires the Airshow map. Create it from Minigames.");
                return;
            }
            for(int i=0;i<8;i++){
                cmd("team add bw_"+COLORS[i]);
                cmd("team modify bw_"+COLORS[i]+" color "+CHAT[i]);
                cmd("team modify bw_"+COLORS[i]+" friendlyFire false");
            }
            cmd("gamerule pvp false");
            cmd("gamerule show_death_messages false");
            prepared=true;
            reset();
        }
        ticks++;
        if(phase==0||phase==1)moveVendors();
        seats.keySet().removeIf(id->server.getPlayerList().getPlayer(id)==null);
        for(var p:players())if(seat(p)==null&&p.isAlive()){
            lobby(p);
            if(phase>=0){seat(p).out=true;p.setGameMode(GameType.SPECTATOR);}
        }
        if(phase==-1){
            for(var p:players())if(seat(p)!=null){
                if(score("bw_use",p)>0)choose(p);
                if(ticks%40==0&&p.containerMenu==p.inventoryMenu)selectors(p);
                if(ticks%60==0)hint(p,seat(p).base==null?"Use wool to select a team":"Team "+seat(p).base.name()+" • P1 holds D-pad Right to start");
                if(p.getY()<112)move(p,points.get("lobby"),0);
            }
            if(score("internal",ScoreHolder.forNameOnly("#bw_start"))==1)start();
        }else if(phase==0){
            if(ticks>=60){
                phase(1);
                cmd("gamerule pvp true");
                for(var p:players())if(seat(p)!=null&&seat(p).playing())spawn(p);
                clock();
                countdowns();
            }else {
                if(ticks%20==1)cmd("bossbar set bedwars:clock name \"Start in "+(3-ticks/20)+"\"");
                for(var p:players())if(seat(p)!=null&&seat(p).playing()&&seat(p).base.spawn.distToCenterSqr(p.position())>1)
                    move(p,seat(p).base.spawn,p.getYRot());
            }
        }else if(phase==1){
            for(var p:players())if(seat(p)!=null)update(p);
            var left=Arrays.stream(bases).filter(b->count(b)>0).toList();
            if(left.size()<2){finish(left.isEmpty()?"Draw":left.getFirst().name()+" wins!");return;}
            if(score("internal",ScoreHolder.forNameOnly("#mcvr_return"))==1){finish("Round ended");return;}
            generate();
            utilities.tick();
            if(ticks%20==0)clock();
            if(phase==1&&ticks%10==0)countdowns();
        }else if(phase==2){
            var it=placed.iterator();
            for(int i=0;i<160&&it.hasNext();i++){
                var pos=it.next();it.remove();
                level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            }
            if(placed.isEmpty()&&utilities.restore(240)&&ticks>70){
                phase(3);
                set("#mcvr_return",1);
            }
        }else if(phase==3&&ticks>=2){
            reset();
        }
    }
}
