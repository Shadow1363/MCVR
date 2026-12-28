package dev.couchcraft.context;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static dev.couchcraft.context.BedWars.*;

/** Only player construction can be damaged. Vanilla terrain explosions stay disabled. */
public final class BedUtilities {
    static final int MOB_LIFETIME=120*20;
    static final int DEFENDER_HEALTH=40;
    final BedWars game;
    // Save only original terrain, never bridges or replacement blocks.
    final Map<BlockPos,BlockState> terrain=new LinkedHashMap<>();
    final ServerLevel world;
    record Guard(Mob mob,Base base,int until){}
    record Shot(String kind,Base base,UUID owner,Vec3 pos,Vec3 velocity,int life){}
    final List<Guard> guards=new ArrayList<>();
    final List<net.minecraft.world.entity.item.PrimedTnt> fuses=new ArrayList<>();
    final List<Shot> shots=new ArrayList<>();
    BedUtilities(BedWars game){this.game=game;world=Objects.requireNonNull(game.level,"BedWars world must be ready");}
    static ItemStack token(String title,String icon) {
        var item=stack("carrot_on_a_stick",1);
        if(title.equals("Fireball")||title.equals("Dream Defender")){
            // A damageable item cannot legally have a stack size greater than one.
            item.remove(DataComponents.MAX_DAMAGE);
            item.remove(DataComponents.DAMAGE);
            item.set(DataComponents.MAX_STACK_SIZE,64);
        }
        item.set(DataComponents.CUSTOM_NAME,Component.literal(title));
        item.set(DataComponents.ITEM_MODEL,Identifier.parse(icon));
        return item;
    }
    static Block wool(Base b){return BuiltInRegistries.BLOCK.getValue(Identifier.parse(b.color+"_wool"));}
    void put(BlockPos pos,Block block){
        if(game.canPlace(pos)&&world.isEmptyBlock(pos)){
            world.setBlockAndUpdate(pos,block.defaultBlockState());
            game.track(pos);
        }
    }
    void tower(BlockPos pos,Base base){
        for(int h=0;h<5;h++){
            for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
                if(i==0&&(j==0||j==1&&h<2))continue;
                put(pos.offset(i,h,j),wool(base));
            }
            var ladder=pos.above(h);
            if(!game.canPlace(ladder)||!world.isEmptyBlock(ladder))continue;
            var state=Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.SOUTH);
            if(state.canSurvive(world,ladder)){
                world.setBlockAndUpdate(ladder,state);
                game.track(ladder);
            }
        }
    }
    public static boolean use(ServerPlayer p,ItemStack item,BlockPos target){
        BedWars g=BedWars.get(p.level());
        if(g==null||!g.live(p)||item.getItem()!=Items.CARROT_ON_A_STICK)return false;
        var u=g.utilities;
        var seat=g.seat(p);
        String name=item.getHoverName().getString();
        if(target!=null&&!g.canPlace(target)&&Set.of("TNT","Water","Pop-Up Tower","Dream Defender").contains(name))return true;
        switch(name){
            case "Magic Milk" -> seat.milk=600;
            case "Speed II • 45s" -> effect(p,MobEffects.SPEED,900,1);
            case "Jump V • 45s" -> effect(p,MobEffects.JUMP_BOOST,900,4);
            case "Invisibility • 30s" -> effect(p,MobEffects.INVISIBILITY,600,0);
            case "Fireball","Bridge Egg","Bed Bug" -> u.shots.add(new Shot(name,seat.base,p.getUUID(),p.getEyePosition(),p.getLookAngle().scale(1.15),65));
            case "TNT","Water","Pop-Up Tower","Dream Defender" -> {
                if(target==null||!u.world.isEmptyBlock(target)){hint(p,"Aim at an empty building space");return true;}
                switch(name){
                    case "TNT" -> {
                        var fuse=new net.minecraft.world.entity.item.PrimedTnt(u.world,target.getX()+.5,target.getY(),target.getZ()+.5,p);
                        // Visual fuse only. Use the same protected blast policy as fireballs.
                        fuse.setFuse(64);
                        u.world.addFreshEntity(fuse);
                        u.fuses.add(fuse);
                    }
                    case "Water" -> u.put(target,Blocks.WATER);
                    case "Pop-Up Tower" -> u.tower(target,seat.base);
                    default -> u.guard(seat.base,EntityTypes.IRON_GOLEM,Vec3.atBottomCenterOf(target));
                }
            }
            default -> {return false;}
        }
        item.shrink(1);
        return true;
    }
    void guard(Base b,EntityType<? extends Mob> type,Vec3 pos){
        var mob=type.create(world,EntitySpawnReason.COMMAND);
        if(mob==null)return;
        if(type==EntityTypes.IRON_GOLEM){
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(DEFENDER_HEALTH);
            mob.setHealth(DEFENDER_HEALTH);
        }
        mob.setPos(pos);mob.setPersistenceRequired();mob.addTag("bw_guard");
        if(world.addFreshEntity(mob)){
            game.cmd("team join bw_"+b.color+" "+mob.getUUID());
            guards.add(new Guard(mob,b,game.ticks+MOB_LIFETIME));
        }
    }
    void dragon(Base base){
        for(int n=0;n<(base.dragon?2:1);n++)guard(base,EntityTypes.ENDER_DRAGON,Vec3.atCenterOf(base.spawn.above(24+10*n)));
    }
    boolean shielded(Vec3 at,BlockPos pos){
        var ray=Vec3.atCenterOf(pos).subtract(at);
        for(double t=0;t<1;t+=.09){
            var p=BlockPos.containing(at.add(ray.scale(t)));
            var block=world.getBlockState(p).getBlock();
            if(!world.getFluidState(p).isEmpty()||block==Blocks.GLASS||block instanceof StainedGlassBlock||block==Blocks.OBSIDIAN)return true;
        }
        return false;
    }
    void blast(Shot s){
        boolean tnt=s.kind.equals("TNT");
        double r=tnt?4:3;
        Vec3 at=s.pos;
        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER,at.x,at.y,at.z,1,0,0,0,0);
        for(var p:game.players())if(game.live(p)&&p.position().distanceTo(at)<r+2){
            Vec3 dir=p.position().subtract(at).normalize();
            p.setDeltaMovement(dir.x*1.25,.78,dir.z*1.25);
            p.syncVelocity=true;
            if(game.seat(p).base!=s.base||s.owner.equals(p.getUUID()))p.hurtServer(world,world.damageSources().magic(),tnt?7:4);
        }
        for(var pos:BlockPos.betweenClosed(BlockPos.containing(at).offset(-4,-4,-4),BlockPos.containing(at).offset(4,4,4))){
            if(!game.placed.contains(pos)||pos.distToCenterSqr(at)>r*r)continue;
            var block=world.getBlockState(pos).getBlock();
            if((block==Blocks.END_STONE&&!tnt)||shielded(at,pos))continue;
            world.removeBlock(pos,false);
        }
    }
    static boolean inArena(BlockPos pos){
        // Airshow's lowest terrain is Y34. Keep the observation lobby above Y101 intact.
        return pos.getY()>=34 && pos.getY()<=101 && Math.abs(pos.getX())<=100 && Math.abs(pos.getZ())<=100;
    }
    static final int TERRAIN_FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS;
    void carve(EnderDragon dragon){
        // The dragon's overall bounding box includes empty space between its wings.
        for(var part:dragon.getSubEntities()){
            for(var pos:BlockPos.betweenClosed(part.getBoundingBox().deflate(.001))){
                if(!inArena(pos)||!world.hasChunkAt(pos))continue;
                var state=world.getBlockState(pos);
                if(state.isAir()||state.hasBlockEntity()||state.getDestroySpeed(world,pos)<0)continue;
                if(!game.placed.contains(pos))terrain.putIfAbsent(pos.immutable(),state);
                world.setBlock(pos,Blocks.AIR.defaultBlockState(),TERRAIN_FLAGS);
            }
        }
    }
    boolean restore(int budget){
        var it=terrain.entrySet().iterator();
        while(budget-->0&&it.hasNext()){
            var entry=it.next();
            world.setBlock(entry.getKey(),entry.getValue(),TERRAIN_FLAGS);
            it.remove();
        }
        return terrain.isEmpty();
    }
    void tick(){
        for(var it=guards.iterator();it.hasNext();){
            var g=it.next();
            if(!g.mob.isAlive()||game.ticks>=g.until){g.mob.discard();it.remove();continue;}
            if(g.mob instanceof EnderDragon dragon)carve(dragon);
            if(game.ticks%10!=0)continue;
            var enemy=game.players().stream().filter(p->game.live(p)&&game.seat(p).base!=g.base)
                .min(Comparator.comparingDouble(p->p.distanceToSqr(g.mob))).orElse(null);
            if(g.mob instanceof EnderDragon dragon){
                if(enemy!=null&&game.ticks%80==0){
                    var manager=dragon.getPhaseManager();
                    manager.setPhase(EnderDragonPhase.CHARGING_PLAYER);
                    manager.getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(enemy.position());
                }
            }else g.mob.setTarget(enemy);
        }
        for(var it=fuses.iterator();it.hasNext();){
            var fuse=it.next();
            if(!fuse.isAlive()){it.remove();continue;}
            if(fuse.getFuse()>4)continue;
            if(fuse.getOwner() instanceof ServerPlayer owner&&game.seat(owner)!=null)
                blast(new Shot("TNT",game.seat(owner).base,owner.getUUID(),fuse.position().add(0,.4,0),Vec3.ZERO,0));
            fuse.discard();it.remove();
        }
        for(var it=shots.listIterator();it.hasNext();){
            Shot s=it.next();
            var owner=game.server.getPlayerList().getPlayer(s.owner);
            if(owner==null){it.remove();continue;}
            boolean fire=s.kind.equals("Fireball"),bridge=s.kind.equals("Bridge Egg");
            Vec3 v=fire?s.velocity:s.velocity.add(0,-.035,0);
            var hit=world.clip(new ClipContext(s.pos,s.pos.add(v),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
            boolean blocked=hit.getType()!=HitResult.Type.MISS;
            Vec3 to=blocked?hit.getLocation():s.pos.add(v);
            world.sendParticles(fire?ParticleTypes.FLAME:ParticleTypes.CLOUD,to.x,to.y,to.z,3,.08,.08,.08,0);
            if(bridge)for(int i=0;i<4;i++){
                var p=BlockPos.containing(s.pos.lerp(to,i*.25).add(0,-2.2,0));
                put(p,wool(s.base));
            }
            Shot next=new Shot(s.kind,s.base,s.owner,to,v,s.life-1);
            boolean contact=game.players().stream().anyMatch(p->game.live(p)&&game.seat(p).base!=s.base&&p.getBoundingBox().inflate(.35).intersects(new AABB(s.pos,next.pos).inflate(.1)));
            if(next.life<=0||blocked||contact||to.y<48){
                if(fire)blast(next);
                else if(!bridge)guard(s.base,EntityTypes.SILVERFISH,s.pos);
                it.remove();
            }else it.set(next);
        }
    }
    void clear(){
        guards.forEach(g->g.mob.discard());
        fuses.forEach(Entity::discard);fuses.clear();
        guards.clear();shots.clear();
    }
}
