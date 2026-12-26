package com.gitst.bloodsky.world;

import java.util.*;
import com.google.gson.Gson;
import com.gitst.bloodsky.campaign.*;
import com.gitst.bloodsky.Config;
import com.gitst.bloodsky.network.Link;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

public final class WorldBook extends SavedData {
    static final Gson JSON=new Gson();
    static final int[] DX={96,0,-192,0,192},DZ={0,160,0,-224,0};
    public Story story=new Story();
    public boolean adjustedClock,adjustedProgress;
    public int supplied;
    public Map<String,Legacy> history=new HashMap<>();
    public Legacy history(ServerPlayer p){return history.computeIfAbsent(p.getStringUUID(),id->new Legacy());}
    public Map<String,Integer> endings=new HashMap<>();
    public Rhythm calendar=new Rhythm();
    public Arrivals arrivals=new Arrivals();
    public int renovated,legacyGates;
    public record Site(int index,String gate,String world,long center,int day,String state){}
    public Map<Integer,Site> sites=new HashMap<>();
    public Skyline skyline=new Skyline();
    int previews,nextPlot,nextJob,prepared;
    Rhythm.Collapse collapse=new Rhythm.Collapse();
    Map<String,Story> trials=new HashMap<>();
    public Story puzzle(ServerPlayer p){
        var v=person(p);
        if(!v.preview||v.route<0||v.route>4)return story;
        var rehearsal=trials.computeIfAbsent(p.getStringUUID(),k->story.rehearsal(v.route,p.server.overworld().getGameTime()));
        rehearsal.now=p.server.overworld().getGameTime();return rehearsal;
    }
    transient BlockPos survey;
    transient int surveying=-1;
    transient long surveyAt;
    transient long[] retry=new long[5];
    transient Map<UUID,Integer> checking=new LinkedHashMap<>();
    public String campaign=UUID.randomUUID().toString();
    public Weathering scars=new Weathering();
    transient Map<Integer,Works.Job> paused=new HashMap<>();
    transient Map<UUID,Dreams.Build> rooms=new LinkedHashMap<>();
    transient int buildTurn;
    transient boolean eject;
    int sx,sz,ready;
    String leader="",palette="oak_planks";
    // Local, relative positions of recent plain building materials only.
    Map<String,Map<String,String>> facades=new HashMap<>();
    Map<String,String> replica=new HashMap<>();
    long imitateAt=-1;
    long[] gates=new long[5];
    int[] search=new int[5],rise=new int[5],lift=new int[5];
    transient Map<Long,Long> doors=new HashMap<>();
    Set<Long> harvested=new HashSet<>();
    transient Map<Integer,Plan> plans=new HashMap<>();
    transient Map<UUID,Session> sessions=new HashMap<>();
    transient Works.Job job;
    transient Map<Integer,Iterator<Map.Entry<Plan.P,String>>> audit=new HashMap<>();
    long thanks;
    public static class Session {
        public long lastPacket=-100,until,busy,nextCheck,walked,action,choiceUntil,sceneEnd,screenUntil;
        public long recallProbe,syncAt,smileCryAt; public boolean equipped; public long crossed,posture,coreUseUntil;
        public BlockPos standFrom;
        public final List<Integer> watching=new ArrayList<>();
        public boolean touching,debug;
        public final List<java.util.UUID> troupe=new ArrayList<>();
        public int visual=-1,preview=-1,awake=-1,kick,grace;
        public int choice,returning,travel=-1,dream=-1,event=-1;
        public Vec3 start;
        public BlockPos focus;
        public long region;
        public boolean near,sleep,testHonors;
    }
    public static WorldBook of(MinecraftServer server){
        return in(server.overworld());
    }
    public static WorldBook in(ServerLevel w){
        return w.getDataStorage().computeIfAbsent(tag->{
            WorldBook d=JSON.fromJson(tag.contains("timeline")?tag.getString("timeline"):new String(tag.getByteArray("timeline_utf8"), java.nio.charset.StandardCharsets.UTF_8),WorldBook.class);
            if(d.story.version<2){
                d.calendar.migrate(d.story.now,d.story.cured);
                d.story.version=2;
                for(var v:d.story.players.values()){v.nightmare=-1;v.lastDream=-1;}
                d.ready&=31; // revisit expanded dimensions, retain all physical entrances
                d.setDirty();
            }
            if(d.story.version<3){
                if(d.calendar.sealed)d.collapse.age=200; // 1.1 already ejected this world
                if(d.story.phone>=0){d.story.line.picked=d.story.phone;d.story.line.update(d.story.now);}
                d.story.version=3;d.setDirty();
            }
            if(d.story.version<4){d.story.version=4;d.arrivals.requested=d.ready&31;d.setDirty();}
            if(d.story.version<5){d.story.version=5;d.legacyGates=d.ready&31;
                for(int i=0;i<5;i++)if(d.ready(i)&&d.gates[i]!=0)d.sites.put(i,new Site(i,Plan.gateName(i),"minecraft:overworld",d.gates[i],d.calendar.day,"MIGRATED"));
                d.setDirty();}
            for(var v:d.story.players.values()){
                if(v.director==null)v.director=new EventDirector();
                v.director.recover(d.story.now,d.calendar.day);
            }
            if(d.story.version<6){
                if(d.adjustedProgress)d.supplied=d.story.stones;
                d.story.players.forEach((id,v)->d.history.computeIfAbsent(id,k->new Legacy()).migrate(
                    d.story,v,d.calendar,d.adjustedProgress,d.adjustedClock,d.endings.getOrDefault(id,0)));
                d.story.version=6;d.setDirty();
            }
            if(d.story.cured){d.calendar.restoration=100;d.prepared=d.previews=0;d.imitateAt=-1;}
            if(d.story.version>6)throw new IllegalStateException("Newer BloodSky save");
            return d;
        },()->{
            WorldBook d=new WorldBook();
            d.sx=w.getSharedSpawnPos().getX();d.sz=w.getSharedSpawnPos().getZ();
            d.story.desk=w.random.nextInt(9);
            if(w.getGameTime()<200)d.story.advance(1);
            d.setDirty();return d;
        },"bloodsky");
    }
    public CompoundTag save(CompoundTag n){n.putByteArray("timeline_utf8",JSON.toJson(this).getBytes(java.nio.charset.StandardCharsets.UTF_8));return n;}
    public Session session(ServerPlayer p){return sessions.computeIfAbsent(p.getUUID(),k->new Session());}
    public Story.Person person(ServerPlayer p){return story.person(p.getStringUUID());}
    boolean leader(ServerPlayer p){
        MinecraftServer server=p.server;
        if(!server.isDedicatedServer())return server.isSingleplayerOwner(p.getGameProfile());
        return (Config.owner.get().isBlank()?leader:Config.owner.get()).equalsIgnoreCase(p.getStringUUID());
    }
    public BlockPos center(int id){
        if(id>=5)return new BlockPos(id==10?512:0,96,0);
        if(gates[id]!=0)return BlockPos.of(gates[id]);
        int[] o=Spiral.offset(search[id]);
        return new BlockPos(sx+DX[id]+32*o[0],224,sz+DZ[id]+32*o[1]);
    }
    Plan plan(int id){return plans.computeIfAbsent(id,i->i<5?Plan.sky(i,rise[i],lift[i]):Plan.scene(i-5,palette,replica));}
    public boolean ready(int n){return (ready&(1<<n))!=0;}
    public void send(ServerPlayer p,String cue,int arg,BlockPos pos){
        var v=person(p);var state=puzzle(p);
        long[] a=new long[5];
        for(int i=0;i<5;i++)if(ready(i))a[i]=gates[i];
        Link.send(p,new Link.View(story.phase,story.stones,story.memories,story.ending,v.intro,v.raised,leader(p),
            story.highest,v.page,v.route,story.now-story.changed,a,ready,cue,arg,pos.asLong(),v.moon,state.desk,state.closed,state.signed,calendar.day,calendar.left(),
            session(p).visual<0?calendar.corruption():session(p).visual*5,
            calendar.pending,calendar.sealed,v.nightmare,v.dreamTicks,state.phone>=0,state.ready(3),
            session(p).visual<0?(story.phase==0?0:calendar.visual()):session(p).visual,v.discovered,v.observed,v.preview,state.line.rings(state.now),state.ready(0),collapse.age,
            campaign,calendar.sealed&&!p.server.isDedicatedServer()&&leader(p)?
            p.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString():"",
            v.director.report(v,p.hasPermissions(2)&&session(p).debug,story.now,arrivals.pending(ready),ready)));
    }
    public void cue(ServerPlayer p,String cue){send(p,cue,0,p.blockPosition());}
    public void sync(MinecraftServer server,String cue){
        setDirty();
        for(ServerPlayer p:server.getPlayerList().getPlayers())cue(p,cue);
    }
}
