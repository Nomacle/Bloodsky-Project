package com.gitst.bloodsky.world;

import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.campaign.*;
import com.gitst.bloodsky.entity.Actor;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Dreams {
    public static final String[] NAMES={"dream","nightmare","wonderland"};
    static final List<Plan> rooms=java.util.stream.IntStream.range(0,4).mapToObj(Plan::dream).toList();
    static boolean inside(ServerPlayer p){
        var id=p.level().dimension().location();
        return id.getNamespace().equals("bloodsky")&&Arrays.asList(NAMES).contains(id.getPath());
    }
    static BlockPos origin(Story.Person v,int i){return new BlockPos((v.plot%512)*512+8,96,(v.plot/512)*512+(i==3?264:128));}
    static final class Build {
        final int kind;
        boolean key,trial,command;
        int duration=600;
        final ServerLevel level;
        final BlockPos origin;
        final List<Map.Entry<Plan.P,String>> cells;
        int index,wait;
        BlockPos ticket;
        Build(int i,ServerLevel w,BlockPos o){
            kind=i;level=w;origin=o;
            cells=new ArrayList<>(rooms.get(i).cells.entrySet());
            cells.sort(Comparator.comparingLong(e->new ChunkPos(Works.at(o,e.getKey())).toLong()));
        }
        void release(){
            if(ticket!=null)level.getChunkSource().removeRegionTicket(TicketType.PORTAL,new ChunkPos(ticket),0,ticket);
            ticket=null;wait=0;
        }
        boolean step(){
            for(int n=0;n<96&&index<cells.size();n++){
                var cell=cells.get(index);var pos=Works.at(origin,cell.getKey());
                if(ticket!=null&&!new ChunkPos(ticket).equals(new ChunkPos(pos)))release();
                if(level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null){
                    if(ticket==null){
                        ticket=pos;level.getChunkSource().addRegionTicket(TicketType.PORTAL,new ChunkPos(pos),0,pos);
                    }
                    wait++;return false;
                }
                var b=Works.state(cell.getValue());
                if(level.isEmptyBlock(pos))level.setBlock(pos,b,18);
                index++;
            }
            return index==cells.size();
        }
    }
    static void cancel(WorldBook d,ServerPlayer p){
        var job=d.rooms.remove(p.getUUID());if(job!=null)job.release();
    }
    static void begin(WorldBook d,ServerPlayer p,int i){
        if(i<0||i>3||d.rooms.containsKey(p.getUUID())||p.isSleeping()||p.isPassenger()&&i!=3)return;
        if(i!=3&&inside(p))return;
        var w=p.server.getLevel(ResourceKey.create(Registries.DIMENSION,Content.id(NAMES[i==3?1:i])));
        if(w==null){Game.say(p,"missing");return;}
        var v=d.person(p);
        if(v.plot<0)v.plot=d.nextPlot++;
        if(!inside(p)&&!v.lost){
            v.origin=p.level().dimension().location().toString();
            var q=Passage.surface(p.serverLevel(),p.blockPosition());
            v.pillow=(q==null?p.blockPosition():q).asLong();
            v.sleepYaw=p.getYRot();v.sleepPitch=p.getXRot();
        }
        com.gitst.bloodsky.event.Director.stop(d,p,"sleep",false);
        var t=d.session(p);t.event=t.dream=t.preview=t.travel=-1;t.sceneEnd=0;
        d.rooms.put(p.getUUID(),new Build(i,w,origin(v,i)));d.setDirty();Game.say(p,"wait");
    }
    static void prepare(MinecraftServer server,WorldBook d){
        if(d.rooms.isEmpty())return;
        UUID id=new ArrayList<>(d.rooms.keySet()).get(Math.floorMod(d.buildTurn++,d.rooms.size()));
        var p=server.getPlayerList().getPlayer(id);var b=d.rooms.get(id);
        if(p==null||!p.isAlive()||b.wait>300||b.kind!=3&&(!p.level().dimension().location().toString().equals(d.person(p).origin)||d.calendar.sealed)){
            b.release();d.rooms.remove(id);if(p!=null)Game.say(p,"cancel");return;
        }
        if(!b.step())return;
        var v=d.person(p);var o=b.origin;
        BlockPos preferred=o.offset(0,1,-6);
        if(!Works.available(b.level,preferred,1)||b.kind!=3&&!Works.available(b.level,o.offset(0,1,2),1)){b.wait++;return;}
        BlockPos dest=Passage.landing(b.level,preferred);
        if(dest==null)dest=Passage.landing(b.level,o.offset(0,1,5));
        cancel(d,p);
        if(dest==null){Game.say(p,"blocked");return;}
        if(b.key){
            var hand=p.getMainHandItem();
            if(!hand.is(Content.item("dream_key"))){Game.say(p,"keyGone");return;}
            hand.shrink(1);
        }
        v.duration=b.duration;v.commandDream=b.command;v.dreamTrial=b.trial;v.extension=0;
        p.stopRiding();p.closeContainer();p.stopUsingItem();
        if(v.oldMode<0)v.oldMode=p.gameMode.getGameModeForPlayer().getId();
        p.setGameMode(GameType.ADVENTURE);
        v.nightmare=b.kind;v.dreamTicks=0;v.lost=b.kind==3;
        Passage.jump(d,p,b.level,dest,0,0);
        if(b.kind<3){
            if(!b.trial)Honors.grant(p,NAMES[b.kind],b.command);
            com.gitst.bloodsky.event.Director.record(d,p,com.gitst.bloodsky.campaign.EventDirector.DREAM,NAMES[b.kind],dest,true);
            if(b.kind==0)Actor.appear(b.level,6,Vec3.atBottomCenterOf(o.offset(1,1,3)),null);
            if(b.kind==1){
                int count=b.level.getEntitiesOfClass(Actor.class,new net.minecraft.world.phys.AABB(o).inflate(32),a->a.kind==12).size();
                for(int[] xz:new int[][]{{2,11},{-3,4},{3,15},{-2,13}}){
                    if(count>=2)break;
                    var q=o.offset(xz[0],1,xz[1]);
                    if(b.level.hasChunkAt(q)&&Passage.safe(b.level,q)&&Actor.appear(b.level,12,Vec3.atBottomCenterOf(q),null)!=null)count++;
                }
            }
            if(b.kind==2)Actor.appear(b.level,13,Vec3.atBottomCenterOf(o.offset(0,1,2)),null);
            d.send(p,"dream",b.kind,dest);
        }else d.cue(p,"dark");
        d.setDirty();
    }
    static void restoreMode(Story.Person v,ServerPlayer p){
        if(v.oldMode>=0){p.setGameMode(GameType.byId(v.oldMode));v.oldMode=-1;}
    }
    static void wake(WorldBook d,ServerPlayer p){
        cancel(d,p);
        var v=d.person(p);if(d.calendar.sealed)return;
        if(!inside(p)&&v.oldMode<0)return;
        var loc=net.minecraft.resources.ResourceLocation.tryParse(v.origin);
        ServerLevel w=loc==null?null:p.server.getLevel(ResourceKey.create(Registries.DIMENSION,loc));
        BlockPos q=null;
        if(w!=null){
            if(v.bed!=0&&w.getBlockState(BlockPos.of(v.bed)).is(net.minecraft.tags.BlockTags.BEDS))q=Passage.landing(w,BlockPos.of(v.bed));
            if(q==null)q=Passage.surface(w,BlockPos.of(v.pillow));
        }
        if(q==null){w=p.server.overworld();q=Passage.surface(w,w.getSharedSpawnPos());}
        if(q==null){Game.say(p,"blocked");return;}
        v.extension=0;v.dreamTrial=v.commandDream=false;v.duration=600;v.bed=0;v.nightmare=-1;v.lost=false;v.blackTicks=v.dreamTicks=0;v.rest=d.story.now+2400;
        Passage.jump(d,p,w,q,v.sleepYaw,v.sleepPitch);restoreMode(v,p);returnItems(p);com.gitst.bloodsky.network.Link.move(p,7,38);d.cue(p,"dream_wake");d.setDirty();
    }
    static boolean tick(WorldBook d,ServerPlayer p){
        var v=d.person(p);var t=d.session(p);
        if(!d.story.cured&&t.awake>=0&&!p.isSleeping()){
            int k=t.awake;t.awake=-1;begin(d,p,k);
        }
        if(d.rooms.containsKey(p.getUUID()))return true;
        if(!inside(p)){
            if(v.oldMode>=0){restoreMode(v,p);v.dreamTrial=v.commandDream=false;v.duration=600;v.bed=0;v.nightmare=-1;v.lost=false;}
            return false;
        }
        if(v.nightmare<0||v.nightmare>=3||(!v.dreamTrial&&!v.stayInDream()||v.dreamTicks>=12100)||p.getY()<93||
            !p.blockPosition().closerThan(origin(v,v.nightmare),38))wake(d,p);
        else if(!v.dreamTrial&&v.dreamTicks%20==0){
            com.gitst.bloodsky.event.Director.perceive(d,p);
            if(v.dreamTicks%40==0)d.cue(p,"sync");
        }
        return true;
    }
    // An item thrown from the cursor may not have a free slot to return to.
    static void returnItems(ServerPlayer p){
        var data=p.getPersistentData();
        if(!data.contains("BloodSkyHeld")||locked(p))return;
        var waiting=data.getList("BloodSkyHeld",10);data.remove("BloodSkyHeld");
        for(int i=0;i<waiting.size();i++)p.getInventory().placeItemBackInInventory(net.minecraft.world.item.ItemStack.of(waiting.getCompound(i)));
    }
    static boolean locked(ServerPlayer p){return inside(p)||WorldBook.of(p.server).calendar.sealed;}
    public static final String[] GIFTS={"memory_fragment","oneiric_petal","stopped_watch","forgotten_photo","dream_key","disc_lost"};
    static void keyed(WorldBook d,ServerPlayer p){
        if(d.story.cured||d.story.phase==0||d.calendar.sealed||d.calendar.pending||p.level()!=p.server.overworld()||d.rooms.containsKey(p.getUUID())||d.session(p).travel>=0)return;
        begin(d,p,2);var job=d.rooms.get(p.getUUID());if(job!=null)job.key=true;
    }
    static void trial(WorldBook d,ServerPlayer p,int kind){
        if(d.rooms.containsKey(p.getUUID()))return;
        begin(d,p,kind);var job=d.rooms.get(p.getUUID());if(job!=null){job.trial=true;job.duration=12000;}
    }
    static void reward(WorldBook d,ServerPlayer p,BlockPos pos,int index){
        var v=d.person(p);
        if(v.dreamTrial){Game.say(p,"dreamTrial");return;}
        if((v.relics&(1<<index))!=0){Game.say(p,"dreamEmpty");return;}
        var gift=new net.minecraft.world.item.ItemStack(Content.item(GIFTS[index]));
        if(index==0)gift.getOrCreateTag().putBoolean("Dream",true);
        if(!p.getInventory().add(gift)){Game.say(p,"full");return;}
        v.claimDream(index);
        if(index==0||index==2||index==5)Honors.grant(p,GIFTS[index],v.commandDream);
        v.insights|=1<<v.nightmare;
        if(v.dreamTicks>v.duration-100)v.extension=100;
        d.setDirty();d.send(p,"dreamGift",index,pos);
        com.gitst.bloodsky.network.Link.move(p,9,16);
        Game.say(p,"gift"+index);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void use(PlayerInteractEvent e){
        if(!e.isCancelable()||!(e.getEntity() instanceof ServerPlayer p)||!locked(p))return;
        if(e instanceof PlayerInteractEvent.RightClickBlock click&&inside(p)&&p.distanceToSqr(click.getPos().getCenter())<=25){
            var d=WorldBook.of(p.server);var v=d.person(p);int i=v.nightmare;var pos=click.getPos();
            if(i>=0&&i<3&&!d.calendar.sealed){
                var rel=Works.local(origin(v,i),pos);var plan=rooms.get(i);String block=plan.cells.get(rel);
                var current=p.level().getBlockState(pos);
                if(block!=null&&current.is(Works.state(block).getBlock())){
                    if(block.equals("oak_lower")||block.equals("oak_upper")||block.equals("lever_wall"))return;
                    if(e.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND){
                        String action=plan.actions.get(rel);
                        if(action!=null&&action.startsWith("gift"))reward(d,p,pos,action.charAt(4)-'0');
                        else if(block.equals("white_chair"))Posture.sit(p,pos);
                        else if(block.equals("old_phone")||block.equals("picture")||block.equals("school_desk")||block.equals("wall_clock")){
                            if(v.dreamTicks>v.duration-70)v.extension=Math.max(v.extension,80);
                            d.send(p,"dreamObject",i,pos);Game.say(p,"sleepObject"+i);
                        }
                    }
                    e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                }
            }
        }
        e.setCanceled(true);
    }
    @SubscribeEvent public static void attack(AttackEntityEvent e){if(e.getEntity() instanceof ServerPlayer p&&locked(p))e.setCanceled(true);}
    @SubscribeEvent public static void mine(BlockEvent.BreakEvent e){if(e.getPlayer() instanceof ServerPlayer p&&locked(p))e.setCanceled(true);}
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent e){if(e.getEntity() instanceof ServerPlayer p&&locked(p))e.setCanceled(true);}
    @SubscribeEvent public static void pickup(EntityItemPickupEvent e){if(e.getEntity() instanceof ServerPlayer p&&locked(p))e.setCanceled(true);}
    @SubscribeEvent public static void drop(ItemTossEvent e){
        if(e.getPlayer() instanceof ServerPlayer p&&locked(p)){
            e.setCanceled(true);
            var stack=e.getEntity().getItem();
            p.getInventory().add(stack);
            if(!stack.isEmpty()){
                var data=p.getPersistentData();var waiting=data.getList("BloodSkyHeld",10);
                waiting.add(stack.save(new net.minecraft.nbt.CompoundTag()));data.put("BloodSkyHeld",waiting);
            }
        }
    }
    @SubscribeEvent public static void damage(LivingAttackEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&locked(p)){
            e.setCanceled(true);if(e.getAmount()>=p.getHealth())WorldBook.of(p.server).person(p).dreamTicks=12100;
        }
    }
    @SubscribeEvent public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&locked(p)){e.setCanceled(true);p.setHealth(1);WorldBook.of(p.server).person(p).dreamTicks=12100;}
    }
}
