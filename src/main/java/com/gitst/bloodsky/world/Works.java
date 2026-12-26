package com.gitst.bloodsky.world;

import java.util.*;
import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.block.Prop;
import com.gitst.bloodsky.campaign.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Works {
    static final int BUDGET=128;
    static final class Job {
        int id;
        Map.Entry<Plan.P,String> pending;
        BlockPos ticket;
        int age;
        Iterator<Map.Entry<Plan.P,String>> queue;
        Job(int id,Plan plan,boolean upgrade){
            this.id=id;
            var entries=new ArrayList<>((upgrade?plan.additions:plan.cells).entrySet());
            entries.sort(Comparator.comparingInt(e->(e.getKey().x()>>4)*100+(e.getKey().z()>>4)));
            queue=entries.iterator();
        }
    }
    public static int index(Level level){
        var loc=level.dimension().location();
        return loc.getNamespace().equals("bloodsky")?Arrays.asList(Story.WORLDS).indexOf(loc.getPath()):-1;
    }
    public static ServerLevel level(MinecraftServer server,int id){
        return server.getLevel(ResourceKey.create(Registries.DIMENSION,Content.id(Story.WORLDS[Math.min(id,4)])));
    }
    static BlockState state(String n){
        if(n.endsWith("_gate")||n.equals("glitch_portal"))return Content.block(n).defaultBlockState().setValue(Prop.OPEN,true);
        if(n.equals("oak_lower")||n.equals("oak_upper"))return Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF,n.equals("oak_upper")?DoubleBlockHalf.UPPER:DoubleBlockHalf.LOWER);
        if(n.equals("lever_wall"))return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE,AttachFace.WALL).setValue(LeverBlock.FACING,Direction.NORTH);
        if(n.equals("west_ladder"))return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.WEST);
        if(n.equals("full"))return Content.block("cloud_step").defaultBlockState().setValue(Prop.OPEN,true);
        if(n.equals("bed")||n.equals("head"))return Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH).setValue(BedBlock.PART,n.equals("bed")?BedPart.FOOT:BedPart.HEAD);
        if(Content.blocks.containsKey(n))return Content.block(n).defaultBlockState();
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("minecraft",n)).defaultBlockState();
    }
    static int height(ServerLevel w,int x,int z){return w.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);}
    static boolean available(ServerLevel w,BlockPos q,int radius){
        var chunk=new ChunkPos(q);
        if(w.getChunkSource().getChunkNow(chunk.x,chunk.z)!=null)return true;
        w.getChunkSource().addRegionTicket(TicketType.PORTAL,chunk,radius,q);
        return false;
    }
    static void release(WorldBook d,ServerLevel w){
        if(d.survey!=null)w.getChunkSource().removeRegionTicket(TicketType.PORTAL,new ChunkPos(d.survey),2,d.survey);
        d.survey=null;d.surveying=-1;
    }
    static boolean survey(ServerLevel w,WorldBook d,int i){
        long now=w.getGameTime();
        if(d.retry[i]>now||d.surveying>=0&&d.surveying!=i)return false;
        var c=d.center(i);
        if(d.survey==null){
            d.survey=c;d.surveying=i;d.surveyAt=now;
            w.getChunkSource().addRegionTicket(TicketType.PORTAL,new ChunkPos(d.survey),2,d.survey);
        }
        if(now-d.surveyAt>180){
            if(!d.ready(i)&&d.gates[i]==0){d.search[i]++;d.setDirty();}
            release(d,w);d.retry[i]=now+20;return false;
        }
        for(int x=(c.getX()-12)>>4;x<=(c.getX()+12)>>4;x++)
            for(int z=(c.getZ()-10)>>4;z<=(c.getZ()+10)>>4;z++)
                if(w.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    public static boolean validated(WorldBook d,ServerLevel w,int id){
        if(id<0||id>=5||w.dimension()!=Level.OVERWORLD||!d.ready(id)||d.gates[id]==0)return false;
        var o=d.center(id);var plan=d.plan(id);int count=0;
        for(var e:plan.actions.entrySet()){
            var q=at(o,e.getKey());
            if(!w.hasChunkAt(q)||!w.getBlockState(q).is(state(plan.cells.get(e.getKey())).getBlock()))return false;
            if(e.getValue().equals("enter"))count++;
        }
        for(var p:List.of(o,o.offset(0,0,-4),o.offset(1,0,-3))){
            if(!w.hasChunkAt(p)||w.isEmptyBlock(p))return false;
        }
        return count>0;
    }
    static void retrySite(ServerLevel w,WorldBook d,int i){
        release(d,w);d.search[i]++;d.retry[i]=w.getGameTime()+10;d.setDirty();
    }
    /** One preflighted island at a time. No partially populated destination job can starve an entrance. */
    static void construct(ServerLevel w,WorldBook d,int i){
        if(!survey(w,d,i))return;
        BlockPos o=d.center(i);int x=o.getX(),z=o.getZ();boolean resume=d.gates[i]!=0;
        if(!resume){
            int high=w.getMinBuildHeight();
            for(int a=-12;a<=12;a++)for(int b=-10;b<=10;b++)high=Math.max(high,height(w,x+a,z+b));
            int top=Arrivals.altitude(high,w.getMaxBuildHeight(),i);
            if(top<0||!d.skyline.clear(d,o,i+10)||!w.getWorldBorder().isWithinBounds(o.offset(-12,0,-10))||
                !w.getWorldBorder().isWithinBounds(o.offset(12,0,10))){retrySite(w,d,i);return;}
            o=new BlockPos(x,top,z);
        }
        var plan=d.plan(i);var edits=new LinkedHashMap<BlockPos,BlockState>();
        for(var e:plan.cells.entrySet()){
            var q=at(o,e.getKey());var b=state(e.getValue());
            if(!w.hasChunkAt(q)){release(d,w);return;}
            if(w.isOutsideBuildHeight(q)){if(resume)d.gates[i]=0;retrySite(w,d,i);return;}
            var old=w.getBlockState(q);
            if(old.isAir())edits.put(q,b);
            else if(!resume||!old.is(b.getBlock())){
                if(resume){
                    // 1.3 could save in the middle of a build. Preserve the old hull and restore only missing interaction cells.
                    if(!plan.actions.containsKey(e.getKey()))continue;
                    // Avoid abandoning an existing entrance or replacing a player's block.
                    boolean gate=false;
                    for(var cell:plan.actions.entrySet())if(cell.getValue().equals("enter")&&w.getBlockState(at(o,cell.getKey())).is(Content.block(Plan.gateName(i)))){gate=true;break;}
                    if(!gate){d.gates[i]=0;retrySite(w,d,i);return;}
                    release(d,w);d.retry[i]=w.getGameTime()+100;return;
                }
                retrySite(w,d,i);return;
            }
        }
        var changed=new ArrayList<BlockPos>();
        for(var e:edits.entrySet()){
            if(!w.setBlock(e.getKey(),e.getValue(),18)){
                for(var q:changed)if(w.getBlockState(q).equals(edits.get(q)))w.setBlock(q,Blocks.AIR.defaultBlockState(),18);
                retrySite(w,d,i);return;
            }
            changed.add(e.getKey());
        }
        d.gates[i]=o.asLong();d.ready|=1<<i;
        if(!validated(d,w,i)){
            d.ready&=~(1<<i);release(d,w);d.retry[i]=w.getGameTime()+20;d.setDirty();return;
        }
        d.sites.put(i,new WorldBook.Site(i,Plan.gateName(i),w.dimension().location().toString(),o.asLong(),d.calendar.day,"READY"));
        release(d,w);d.sync(w.getServer(),"sync");
    }
    static void entrances(MinecraftServer s,WorldBook d){
        if(s.getTickCount()%3!=0)return;
        var w=s.overworld();
        int mask=(d.prepared|d.arrivals.required(d.calendar.day,24000-d.calendar.elapsed%24000))&~d.ready&31;
        if(d.story.phase==0)mask=d.prepared&~d.ready&31;
        for(int i=0;i<5;i++)if((mask&(1<<i))!=0&&w.getGameTime()>=d.retry[i]){
            if(d.surveying>=0&&d.surveying!=i)continue;
            construct(w,d,i);return;
        }
    }
    public static BlockPos at(BlockPos o,Plan.P p){return o.offset(p.x(),p.y(),p.z());}
    public static Plan.P local(BlockPos o,BlockPos p){return new Plan.P(p.getX()-o.getX(),p.getY()-o.getY(),p.getZ()-o.getZ());}
    static boolean wanted(WorldBook d,int i){
        if(i<5)return d.ready(i)||((d.prepared|d.arrivals.required(d.calendar.day,24000-d.calendar.elapsed%24000))&(1<<i))!=0;
        if(i<=9&&(d.previews&(1<<(i-5)))!=0)return true;
        if(d.story.phase<3||d.story.cured)return false;
        return i==10?d.story.ending==3||d.story.ending==4:d.story.phase>=Math.max(3,i-1);
    }
    // Sample only loaded cells of finished plans. Rebuild air, never overwrite occupied locations.
    static void repair(MinecraftServer s,WorldBook d){
        int id=(int)(d.story.now%11);
        if(!d.ready(id))return;
        ServerLevel w=id<5?s.overworld():level(s,id-5);
        if(w==null||w.players().isEmpty())return;
        var plan=d.plan(id);
        var it=d.audit.computeIfAbsent(id,i->plan.cells.entrySet().iterator());
        BlockPos o=d.center(id);
        for(int n=0;n<32&&it.hasNext();n++){
            var e=it.next();BlockPos q=at(o,e.getKey());
            if(id>=5&&!essential(plan,e.getKey(),id))continue;
            if(id<5&&(d.legacyGates&(1<<id))!=0&&!plan.actions.containsKey(e.getKey())&&e.getKey().y()!=0)continue;
            if(!w.hasChunkAt(q)||id==5&&d.harvested.contains(q.asLong()))continue;
            if(w.isEmptyBlock(q)||id<5&&"enter".equals(plan.actions.get(e.getKey()))&&w.getBlockState(q).is(Content.block("glitch_portal")))w.setBlock(q,state(e.getValue()),18);
            else if(id<5&&plan.actions.containsKey(e.getKey())&&!w.getBlockState(q).is(state(e.getValue()).getBlock())){
                d.audit.remove(id);return;
            }
        }
        if(!it.hasNext())d.audit.remove(id);
    }
    static boolean essential(Plan plan,Plan.P q,int id){
        if(plan.actions.containsKey(q))return true;
        if(q.y()!=0)return false;
        if(Math.abs(q.x())<=2&&Math.abs(q.z()-Plan.START[id-5])<=4)return true;
        if(id==7&&Math.abs(q.z())<=1&&q.x()>=0&&q.x()<=82)return true;
        for(var a:plan.actions.keySet())if(a.x()==q.x()&&a.z()==q.z())return true;
        return false;
    }
    public static void tick(MinecraftServer s,WorldBook d){
        if(d.survey!=null&&s.overworld().getGameTime()-d.surveyAt>265)release(d,s.overworld());
        if(d.story.phase>0&&!d.story.cured&&d.arrivals.poll(d.calendar.day,()->s.overworld().random.nextBoolean()))d.setDirty();
        if(!d.story.cured)entrances(s,d);
        if(d.story.phase<3&&d.previews==0&&d.prepared==0&&d.arrivals.pending(d.ready)==0)return;
        if(d.job==null&&s.getTickCount()%10==0){
            for(int n=0;n<=10;n++){
                int i=(d.nextJob+n)%11;
                if(i<5||!wanted(d,i)||d.ready(i)&&(i==10||(d.renovated&(1<<i))!=0))continue;
                if(level(s,i-5)==null)continue;
                d.nextJob=(i+1)%11;d.job=d.paused.remove(i);if(d.job==null)d.job=new Job(i,d.plan(i),d.ready(i));break;
            }
        }
        Job j=d.job;if(j==null){if(!d.story.cured)repair(s,d);return;}
        int id=j.id;
        ServerLevel w=level(s,id-5);
        if(w==null){d.job=null;return;}
        BlockPos o=d.center(id);
        for(int k=0;k<BUDGET&&(j.pending!=null||j.queue.hasNext());k++){
            var e=j.pending==null?j.queue.next():j.pending;
            BlockPos q=at(o,e.getKey());
            if(j.ticket!=null&&!new ChunkPos(q).equals(new ChunkPos(j.ticket))){
                w.getChunkSource().removeRegionTicket(net.minecraft.server.level.TicketType.PORTAL,new ChunkPos(j.ticket),0,j.ticket);
                j.ticket=null;j.age=0;
            }
            if(w.getChunkSource().getChunkNow(q.getX()>>4,q.getZ()>>4)==null){
                
                j.pending=e;
                if(j.ticket==null){
                    j.ticket=q;
                    w.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL,new ChunkPos(q),0,q);
                }else if(++j.age>80){
                    w.getChunkSource().removeRegionTicket(net.minecraft.server.level.TicketType.PORTAL,new ChunkPos(q),0,q);
                    j.ticket=null;j.age=0;d.paused.put(id,j);d.job=null;
                }
                return;
            }
            j.pending=null;
            if(id==5&&d.harvested.contains(q.asLong()))continue;
            BlockState a=w.getBlockState(q),b=state(e.getValue());
            if(a.isAir())w.setBlock(q,b,18);
        }
        if(j.pending==null&&!j.queue.hasNext()){
            if(j.ticket!=null)w.getChunkSource().removeRegionTicket(net.minecraft.server.level.TicketType.PORTAL,new ChunkPos(j.ticket),0,j.ticket);
            
            d.renovated|=1<<id;d.ready|=1<<id;d.job=null;d.sync(s,"sync");
        }
    }
    public static int site(WorldBook d,Level w,BlockPos q){
        int i=index(w);
        if(i>=0)return i==4&&q.getX()>256?10:i+5;
        if(w.dimension()==Level.OVERWORLD)for(i=0;i<5;i++)if(d.gates[i]!=0){
            BlockPos p=d.center(i);
            if(Math.abs(q.getX()-p.getX())<=28&&Math.abs(q.getZ()-p.getZ())<=13&&q.getY()>=p.getY()-d.rise[i]-d.lift[i])return i;
        }
        return -1;
    }
    static String action(WorldBook d,ServerLevel level,BlockPos q,int id){
        if(id<0||!d.ready(id))return null;
        var plan=d.plan(id);var local=local(d.center(id),q);
        String a=plan.actions.get(local);
        return a!=null&&level.getBlockState(q).is(state(plan.cells.get(local)).getBlock())?a:null;
    }
}
