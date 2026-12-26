package com.gitst.bloodsky.event;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.world.*;
import com.gitst.bloodsky.campaign.Story;
import static com.gitst.bloodsky.campaign.EventDirector.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import com.gitst.bloodsky.entity.Actor;
import net.minecraft.server.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Director {
    @SubscribeEvent public static void projectile(ProjectileImpactEvent e){
        if(e.getEntity().level() instanceof ServerLevel w)Actor.noise(w,e.getRayTraceResult().getLocation(),2);
    }
    @SubscribeEvent public static void hit(BlockEvent.BreakEvent e){
        if(e.getLevel() instanceof ServerLevel w)Actor.noise(w,e.getPos().getCenter(),1);
    }
    @SubscribeEvent public static void door(PlayerInteractEvent.RightClickBlock e){
        if(e.getLevel() instanceof ServerLevel w&&Works.index(w)==1&&w.getBlockState(e.getPos()).is(Content.block("forgotten_wood")))
            Actor.noise(w,e.getPos().getCenter().add(-1,0,0),3);
    }
    @SubscribeEvent public static void sleep(PlayerWakeUpEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.level().dimension()!=Level.OVERWORLD||p.getSleepTimer()<90)return;
        var d=WorldBook.of(p.server);var s=d.story;var v=d.person(p);var t=d.session(p);
        if(s.phase==0)return;
        v.base=p.blockPosition().asLong();Game.habit(d,p,4);v.lastWake=s.now;
        if(t.dream>=0&&!s.cured){
            v.bed=p.getSleepingPos().orElse(p.blockPosition()).asLong();t.awake=t.dream;t.dream=-1;
        }
    }
    static String world(ServerPlayer p){return p.level().dimension().location().toString();}
    static void note(WorldBook d,ServerPlayer p,int i,String reason,BlockPos pos){
        d.person(p).director.note(i,d.calendar.day,p.level().getDayTime(),world(p),"SEEN",reason,pos.asLong());d.setDirty();
    }
    public static void record(WorldBook d,ServerPlayer p,int i,String reason,BlockPos pos,boolean priority){
        if(priority){
            stop(d,p,"priority",false);
            var schedule=d.person(p).director;
            schedule.quiet=Math.max(schedule.quiet,d.story.now+900);schedule.tension=Math.max(0,schedule.tension-22);
        }
        note(d,p,i,reason,pos);
    }
    public static boolean stop(WorldBook d,ServerPlayer p,String why,boolean failed){
        var t=d.session(p);var a=d.person(p).director;
        if(a.active<0&&a.queue.isEmpty()&&t.event<0)return false;
        var prior=net.minecraft.resources.ResourceLocation.tryParse(a.dimension);
        var w=prior==null?p.serverLevel():p.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,prior));
        if(w!=null)for(var id:t.troupe)if(w.getEntity(id) instanceof Actor entity&&(entity.kind!=12&&entity.kind!=9||why.equals("command")||why.equals("reset")||why.equals("resolved")))entity.depart();
        t.troupe.clear();t.watching.clear();
        if(a.active==CALL&&w!=null&&w==p.level()&&w.hasChunkAt(BlockPos.of(a.pos)))refreshPhone(p,BlockPos.of(a.pos),false);
        a.finish(d.story.now,d.calendar.day,p.level().getDayTime(),why,failed);
        t.event=-1;t.sceneEnd=0;d.setDirty();
        if(!why.equals("logout"))d.cue(p,"cancelEvent");
        return true;
    }
    static void refreshPhone(ServerPlayer p,BlockPos q,boolean open){
        var b=p.level().getBlockState(q);
        if(b.is(Content.block("old_phone")))p.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(q,
            open?b.setValue(com.gitst.bloodsky.block.Prop.OPEN,true):b));
    }
    public static boolean answer(WorldBook d,ServerPlayer p,BlockPos q){
        var a=d.person(p).director;
        if(a.active!=CALL||q.asLong()!=a.pos||!world(p).equals(a.dimension)||p.distanceToSqr(q.getCenter())>25||!p.level().getBlockState(q).is(Content.block("old_phone")))return false;
        if(a.until<=d.story.now)return false;
        Honors.grant(p,"call","command".equals(a.cause));stop(d,p,"answered",false);d.person(p).insights|=8;
        com.gitst.bloodsky.network.Link.move(p,4,44);
        d.send(p,"answerEcho",0,q);d.setDirty();return true;
    }
    static BlockPos nearPhone(ServerPlayer p){
        var w=p.serverLevel();var q=p.blockPosition();
        for(var test:BlockPos.betweenClosed(q.offset(-9,-3,-9),q.offset(9,3,9))){
            if(!w.hasChunkAt(test)||!w.getBlockState(test).is(Content.block("old_phone")))continue;
            if(Works.index(w)==0&&test.equals(new BlockPos(-3,98,48)))continue;
            return test.immutable();
        }
        return null;
    }
    static BlockPos memory(ServerPlayer p,Story.Person v,boolean forced){
        var w=p.serverLevel();var q=p.blockPosition();
        boolean village=w.isVillage(q),underground=!w.canSeeSky(q)&&q.getY()<w.getSeaLevel();
        if(!forced&&!village&&!underground&&(v.familiarSpot==0||!q.closerThan(BlockPos.of(v.familiarSpot),48)))return null;
        for(int n=0;n<24;n++){
            double angle=n*2.4;var test=q.offset((int)(Math.cos(angle)*(5+n%6)),0,(int)(Math.sin(angle)*(5+n%6)));
            if(!w.hasChunkAt(test))continue;
            for(int y=2;y>=-3;y--){
                var at=test.above(y);var floor=w.getBlockState(at.below());
                if((floor.is(Blocks.GRASS_BLOCK)||floor.is(Blocks.DIRT_PATH)||floor.is(Blocks.STONE)||floor.is(Blocks.GRAVEL)||floor.is(Blocks.COBBLESTONE)||
                    floor.is(Blocks.MOSSY_COBBLESTONE)||floor.is(Blocks.DEEPSLATE)||floor.is(Blocks.STONE_BRICKS)||floor.is(BlockTags.PLANKS))&&
                    w.isEmptyBlock(at)&&w.isEmptyBlock(at.above())&&!w.getBlockState(at.below()).hasBlockEntity()&&
                    w.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(),at.getCenter(),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p)).getType()==net.minecraft.world.phys.HitResult.Type.MISS)return at;
            }
        }
        return null;
    }
    static boolean subjects(ServerPlayer p,int i,List<Integer> ids){
        var mobs=p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(16,6,16),
            m->!(m instanceof Actor)&&!m.hasCustomName()&&!m.isVehicle()&&!m.isPassenger()&&!m.isLeashed()&&m.isAlive()&&!m.isNoAi()&&
                !m.isBaby()&&m.getTarget()==null&&m.hurtTime==0&&
                (i==VILLAGE?m instanceof Villager v&&!v.isTrading()&&!v.isSleeping():m instanceof net.minecraft.world.entity.animal.Animal&&!(m instanceof net.minecraft.world.entity.TamableAnimal)));
        for(int k=0;k<Math.min(i==VILLAGE?5:3,mobs.size());k++)ids.add(mobs.get(k).getId());
        return !ids.isEmpty();
    }
    static void hold(ServerPlayer p,WorldBook.Session t){
        var w=p.serverLevel();
        t.watching.removeIf(id->{
            if(!(w.getEntity(id) instanceof Mob m)||m.distanceToSqr(p)>576||m.hurtTime>0||m.getTarget()!=null||
                !m.isAlive()||m.isLeashed()||m instanceof Villager v&&(v.isTrading()||v.isSleeping()))return true;
            m.getNavigation().stop();m.setZza(0);m.setXxa(0);
            if(t.event==VILLAGE){m.setXRot(net.minecraft.util.Mth.approachDegrees(m.getXRot(),-58-id%13,3));m.setYHeadRot(m.yBodyRot);}
            return false;
        });
    }
    static int shadows(WorldBook d,ServerPlayer p,int wanted,boolean march,boolean command,boolean tracked){
        var w=p.serverLevel();int day=d.calendar.day;long left=d.calendar.left();
        var all=w.getEntitiesOfClass(Actor.class,p.getBoundingBox().inflate(64),e->e.kind==9);
        int near=(int)all.stream().filter(e->e.distanceToSqr(p)<24*24).count();
        int players=(int)w.players().stream().filter(o->!o.isSpectator()&&o.distanceToSqr(p)<4096).count();
        int count=Math.min(wanted,command?Math.max(0,20-all.size()):room(day,left,near,all.size(),players));
        int done=0;float dir=w.random.nextFloat()*6.283f;
        for(int k=0;k<count;k++){
            Actor a=Actor.pale(p,march,dir,k);if(a==null)break;
            a.manual=command;if(tracked)d.session(p).troupe.add(a.getUUID());done++;
        }
        return done;
    }
    public static int manualGroup(WorldBook d,ServerPlayer p,int n){return shadows(d,p,n,n>1,true,false);}
    static boolean execute(WorldBook d,ServerPlayer p,int i,boolean forced){
        var a=d.person(p).director;var t=d.session(p);var w=p.serverLevel();var s=d.story;
        BlockPos q=BlockPos.of(a.pos);
        if(i==CALL){
            q=nearPhone(p);if(q==null)return false;refreshPhone(p,q,true);
        }else if(i==FALSE){
            q=memory(p,d.person(p),forced);if(q==null)return false;
        }else if(i==STILL||i==VILLAGE){
            if(!subjects(p,i,t.watching))return false;
        }else if(i==1){
            var spot=Actor.spot(p,7,12,false);if(spot==null)return false;q=BlockPos.containing(spot);
        }else if(i==WALK){
            var a1=Actor.walker(p);if(a1==null)return false;a1.manual=forced;t.troupe.add(a1.getUUID());q=a1.blockPosition();
        }else if(i==MARCH||i==LAST||i==PALE){
            int n=i==PALE?(d.calendar.day<10?1:2):i==LAST?(d.calendar.left()<=3600?16:8):3+w.random.nextInt(3);
            if(shadows(d,p,n,i!=PALE,forced,true)==0&&i!=LAST)return false;
        }else if(i==VISITOR){
            int day=d.calendar.day;
            var choices=new ArrayList<Integer>();choices.add(0);
            if(day>=3)choices.add(4);
            if(day>=4&&s.phase>=3)choices.add(2);
            if(day>=5){choices.add(10);choices.add(11);if(day>=10)choices.add(14);}
            if(day>=6){choices.add(7);choices.add(1);}
            if(day>=7){choices.add(11);if(!w.isDay()){choices.add(11);choices.add(11);}}
            if(day>=12)choices.add(12);
            if(day>15)choices.add(14);
            int kind=w.dimension()==Level.OVERWORLD?choices.get(w.random.nextInt(choices.size())):11;
            if(kind==11&&day<5&&!forced)return false;
            Actor visitor=Actor.find(p,kind,kind==11?9:kind==12?12:15,kind==11?17:kind==12?19:29,false);
            if(visitor==null)return false;
            visitor.manual=forced;t.troupe.add(visitor.getUUID());q=visitor.blockPosition();
        }else if(i==19){
            Actor shepherd=Actor.near(p,2,d.center(0).getCenter());
            if(shepherd!=null){shepherd.manual=forced;t.troupe.add(shepherd.getUUID());}
        }
        if(i<29){var v=d.person(p);v.observed|=1<<i;v.repeat[i]=s.now+RULES.get(i).cooldown();if(i==25)v.moon=Math.min(3,v.moon+1);}
        a.pos=q.asLong();a.started(s.now,d.calendar.day,w.getDayTime());
        t.event=i;t.sceneEnd=a.until;
        if(i==0||i==24)Honors.grant(p,"silence",forced);
        
        if(i!=PALE&&i!=VISITOR)a.quiet=Math.max(a.quiet,s.now+20L*Config.cooldown.get()/(d.calendar.day==19?4:1));
        d.send(p,i<29?"event":"directed",i,q);d.setDirty();return true;
    }
    public static boolean stage(WorldBook d,ServerPlayer p,int i,BlockPos q){
        if(i<0||i>=ARRIVAL||d.calendar.sealed||d.calendar.pending||d.story.phase==0||d.person(p).nightmare>=0||d.session(p).travel>=0||p.isSleeping())return false;
        if((RULES.get(i).worlds()&(1<<dimension(p)))==0)return false;
        stop(d,p,"replaced",false);
        return start(d,p,i,q,"command");
    }
    static int dimension(ServerPlayer p){return p.level().dimension()==Level.OVERWORLD?0:Works.index(p.level())<0?7:Works.index(p.level())+1;}
    static boolean start(WorldBook d,ServerPlayer p,int i,BlockPos q,String why){
        var a=d.person(p).director;
        if(!a.offer(i,d.story.now,q.asLong(),why))return false;
        a.dimension=world(p);
        if("context".equals(why)){d.setDirty();return true;}
        return launch(d,p);
    }
    static boolean launch(WorldBook d,ServerPlayer p){
        var a=d.person(p).director;
        if(!a.begin(d.story.now,world(p)))return false;
        int i=a.active;String why=a.cause;
        try{
            if(execute(d,p,i,"command".equals(why)))return true;
        }catch(RuntimeException e){com.mojang.logging.LogUtils.getLogger().warn("BloodSky event {}",RULES.get(i).id(),e);}
        stop(d,p,"no_target",true);return false;
    }
    public static void perceive(WorldBook d,ServerPlayer p){
        var v=d.person(p);var w=p.serverLevel();int old=v.encounters;
        for(var a:w.getEntitiesOfClass(Actor.class,p.getBoundingBox().inflate(42),e->e.kind>=0&&(v.witnessed&(1<<e.kind))==0))
            if((a.distanceToSqr(p)<36||p.getLookAngle().dot(a.getEyePosition().subtract(p.getEyePosition()).normalize())>.45)&&p.hasLineOfSight(a)){
                v.encounters|=1<<a.kind;Honors.encounter(p,a.kind,a.manual);
            }
        var run=v.director;
        if(run.active==MARCH||run.active==LAST){
            long seen=d.session(p).troupe.stream().map(w::getEntity).filter(e->e instanceof Actor actor&&actor.kind==9&&p.hasLineOfSight(e)&&p.getLookAngle().dot(e.position().subtract(p.position()).normalize())>.25).count();
            if(seen>=2)Honors.grant(p,"procession","command".equals(run.cause));
        }
        if(w.dimension()==Level.OVERWORLD){
            for(int i=0;i<5;i++)if(d.ready(i)&&p.blockPosition().closerThan(d.center(i),18)){
                Honors.grant(p,"sky",false);
                if((v.seenSites&(1<<i))!=0)continue;
                v.seenSites|=1<<i;note(d,p,ARRIVAL,"portal_"+i,d.center(i));d.cue(p,"sync");
            }
            if(v.familiarSpot==0||!p.blockPosition().closerThan(BlockPos.of(v.familiarSpot),96)&&d.story.now%600==0)v.familiarSpot=p.blockPosition().asLong();
        }
        if(old!=v.encounters){d.setDirty();d.cue(p,"sync");}
    }
    public static void tick(WorldBook d,ServerPlayer p){
        var s=d.story;var v=d.person(p);var t=d.session(p);var w=p.serverLevel();var a=v.director;
        boolean busy=p.hurtTime>0||t.travel>=0||t.returning>0||t.dream>=0||s.cured||d.calendar.sealed||!p.isAlive();
        if(a.active>=0){
            if(s.now>=a.until||busy||!a.dimension.equals(world(p)))stop(d,p,busy?"interrupted":"elapsed",false);
            else if(a.active==STILL||a.active==VILLAGE){hold(p,t);if(t.watching.isEmpty())stop(d,p,"released",false);}
            else if(a.active==CALL&&(!w.hasChunkAt(BlockPos.of(a.pos))||!w.getBlockState(BlockPos.of(a.pos)).is(Content.block("old_phone"))))stop(d,p,"lost_phone",true);
        }
        if(a.active<0&&!a.queue.isEmpty()){
            var pending=a.queue.get(0);
            if(busy||v.preview||p.isSleeping()||s.now<t.screenUntil||!a.dimension.equals(world(p))||
                !p.blockPosition().closerThan(BlockPos.of(pending.pos()),14)||s.now>pending.expires()){
                stop(d,p,"interrupted",true);
            }else if(s.now>=pending.expires()-86)launch(d,p);
        }
        if(s.now%20!=0)return;
        if(!v.preview){
            perceive(d,p);
            if(a.active==FALSE&&p.getLookAngle().dot(BlockPos.of(a.pos).getCenter().subtract(p.getEyePosition()).normalize())>.67)
                Honors.grant(p,"false_memory","command".equals(a.cause));
            if(d.calendar.visual()>=5&&w.dimension()==Level.OVERWORLD&&w.canSeeSky(p.blockPosition())&&t.visual<0&&
                com.gitst.bloodsky.campaign.Blight.seesCrack(d.calendar.visual(),p.getLookAngle().x,p.getLookAngle().y,p.getLookAngle().z))
                Honors.grant(p,"crack",d.adjustedClock);
        }
        if(v.base!=0&&w.dimension()==Level.OVERWORLD){
            boolean inside=p.blockPosition().closerThan(BlockPos.of(v.base),10);
            if(inside&&!t.near)Game.habit(d,p,8);t.near=inside;
        }
        if(p.isSprinting()&&(Works.index(w)!=1||Actor.wing(p.position())))Actor.noise(w,p.position(),0);
        Random rng=new Random(w.random.nextLong());
        if(p.isSleeping()&&!t.sleep&&t.returning==0&&t.travel<0&&!s.cured&&w.dimension()==Level.OVERWORLD){
            stop(d,p,"bed",false);t.sleep=true;t.dream=Anchor.equipped(p)?-1:s.dream(v,w.getDayTime()/24000,Config.dreams.get(),rng);
            if(!Anchor.equipped(p)&&t.dream<0&&s.phase>=2&&s.now>=v.repeat[14]&&rng.nextDouble()<s.chance(v,Config.intensity.get(),false))start(d,p,14,p.blockPosition(),"sleep");
        }
        if(!p.isSleeping()&&t.sleep){t.sleep=false;if(v.nightmare<0)t.dream=-1;}
        if(t.focus!=null&&!p.blockPosition().equals(t.focus))t.walked=s.now;
        t.focus=p.blockPosition();
        int zone=dimension(p);long now=s.now;int today=d.calendar.day;
        int near=w.getEntitiesOfClass(Actor.class,p.getBoundingBox().inflate(24)).size();
        boolean anchor=w.players().stream().anyMatch(o->p.distanceToSqr(o)<=256&&o.getOffhandItem().is(Content.item("anchor")));
        double intensity=Config.intensity.get()*(anchor?.5:1);
        var context=new Context(now,today,d.calendar.left(),d.calendar.corruption(),s.phase,s.count(),Integer.bitCount(v.discovered),zone,near,
            Works.site(d,w,p.blockPosition())>=0,!w.isDay(),p.isCreative(),busy||zone>5,intensity);
        a.update(context);
        // Ambient silhouettes have a separate clock and never replace the main event.
        if(zone==0&&!busy&&!v.preview&&s.phase>=2&&!p.isSleeping()&&!p.isSpectator()&&intensity>0&&
           !Anchor.equipped(p)&&a.attempt(now,today,context.left(),Config.shadowDelay.get(),rng)){
            int group=today==19&&context.left()<=3600?rng.nextInt(2,5):1;
            if(rng.nextDouble()<intensity&&shadows(d,p,group,false,false,false)>0){
                a.counts.merge("silhouette",1,Integer::sum);
                note(d,p,PALE,"pressure",p.blockPosition());
            }
        }
        if(Anchor.equipped(p)||v.preview||busy||!v.intro||s.phase<2||now<v.rest||p.isSleeping()||a.active>=0||!a.queue.isEmpty()||now<a.quiet||zone>5||
            p.getLastHurtByMob()!=null&&p.tickCount-p.getLastHurtByMobTimestamp()<160||t.screenUntil>now||intensity<=0)return;
        long region=((long)(p.getBlockX()>>6)<<32)^(p.getBlockZ()>>6);
        if(w.players().stream().anyMatch(o->o!=p&&(d.session(o).event>=0||!d.person(o).director.queue.isEmpty())&&(d.session(o).region==region||o.distanceToSqr(p)<1024)))return;
        t.region=region;a.region=region;
        if(now>=a.visitors&&a.eligible(VISITOR,context)){
            a.visitors=now+(today>=15?680:1400)+rng.nextInt(today>=10?640:1400);
            if(rng.nextDouble()<intensity*Math.min(.85,.18+today*.036)&&start(d,p,VISITOR,p.blockPosition(),"visitor"))return;
        }
        if(now<a.probe||now<a.quiet)return;
        a.probe=now+(today==19?160:Math.max(250,700-today*23));
        BlockPos q=p.blockPosition();int dim=Works.index(w);boolean outdoor=w.canSeeSky(q),day=w.isDay();
        Map<Integer,BlockPos> found=new HashMap<>();
        for(BlockPos pos:BlockPos.betweenClosed(q.offset(-5,-2,-5),q.offset(5,4,5))){
            if(!w.hasChunkAt(pos))continue;
            var b=w.getBlockState(pos);
            if(b.is(BlockTags.DOORS))found.put(2,pos.immutable());
            if(b.is(Blocks.SUNFLOWER))found.put(5,pos.immutable());
            if(b.is(BlockTags.BEDS))found.put(20,pos.immutable());
            if(b.is(Content.block("picture")))found.put(21,pos.immutable());
            if(b.is(Content.block("fluorescent_light")))found.put(12,pos.immutable());
            if(b.is(Content.block("glitch_portal"))||b.is(Content.block("interior_gate")))found.put(11,pos.immutable());
            if(pos.getY()==q.getY()+1&&b.isSolid())found.put(8,pos.immutable());
        }
        long h=w.getDayTime()%24000;
        int i=a.select(context,rng,n->switch(n){
            case 0,23 -> outdoor;
            case 1 -> s.now-t.walked<200;
            case 2,5,8,11,12,20,21 -> found.containsKey(n);
            case 3 -> !outdoor;
            case 4,25 -> outdoor&&!day;
            case 6,19 -> dim<0&&(w.getBiome(q).is(Biomes.PLAINS)||d.calendar.day>=5);
            case 7 -> s.now-t.action<300;
            case 9 -> dim<0;
            case 10 -> w.isRainingAt(q);
            case 13 -> !w.isVillage(q);
            case 15 -> outdoor&&day;
            case 16 -> dim==2&&q.getX()>55;
            case 17 -> outdoor&&(h>23000||h<1000);
            case 18 -> dim==0||dim==3;
            case 22 -> outdoor&&Math.abs(h-18000)<1200;
            case 24 -> p.getHealth()>12;
            case 26 -> s.now-v.lastWake<1500;
            case 27 -> (w.isThundering()||d.calendar.day>=11)&&outdoor;
            case WALK,MARCH,LAST -> outdoor;
            case VILLAGE -> w.isVillage(q)&&subjects(p,VILLAGE,new ArrayList<>());
            case CALL -> nearPhone(p)!=null;
            case FALSE -> memory(p,v,false)!=null;
            case STILL -> subjects(p,STILL,new ArrayList<>());
            default -> false;
        });
        if(i>=0)start(d,p,i,found.getOrDefault(i,q),"context");
    }
}
