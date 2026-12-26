package com.gitst.bloodsky.world;

import com.gitst.bloodsky.campaign.*;
import net.minecraft.server.level.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class Passage {
    public static boolean safe(ServerLevel w,BlockPos p){
        return !w.isOutsideBuildHeight(p.above())&&w.getWorldBorder().isWithinBounds(p)&&w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP)
            &&clear(w,p)&&clear(w,p.above())&&w.getFluidState(p.below()).isEmpty()
            &&!w.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
    }
    private static boolean clear(ServerLevel w,BlockPos p){
        var b=w.getBlockState(p);
        return b.getCollisionShape(w,p).isEmpty()&&b.getFluidState().isEmpty()
            &&!b.is(net.minecraft.tags.BlockTags.FIRE)&&!b.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW)
            &&!b.is(com.gitst.bloodsky.Content.block("glitch_portal"))
            &&!(b.getBlock() instanceof com.gitst.bloodsky.block.Prop prop&&prop.kind.endsWith("_gate"));
    }
    static BlockPos landing(ServerLevel w,BlockPos p){
        int[] off=Siting.search(6,(x,z)->safe(w,p.offset(x,0,z)));
        return off==null?null:p.offset(off[0],0,off[1]);
    }
    static BlockPos surface(ServerLevel w,BlockPos p){
        if(!w.getWorldBorder().isWithinBounds(p))return null;
        BlockPos dest=landing(w,p);
        if(dest!=null)return dest;
        for(int y:new int[]{1,-1,2,-2})if((dest=landing(w,p.above(y)))!=null)return dest;
        for(int x=-6;x<=6;x+=3){
            var top=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.offset(x,0,0));
            dest=landing(w,top);if(dest!=null)return dest;
        }
        return null;
    }
    static BlockPos home(ServerPlayer p,BlockPos suggested){
        var w=p.server.overworld();var found=surface(w,suggested);
        return found==null?surface(w,w.getSharedSpawnPos()):found;
    }
    static void jump(WorldBook d,ServerPlayer p,ServerLevel w,BlockPos q,float yaw,float pitch){
        Posture.leave(p);com.gitst.bloodsky.network.Link.move(p,0,0);
        d.person(p).waitUntil=d.story.now+35;
        d.session(p).travel=-1;d.session(p).returning=0;
        p.teleportTo(w,q.getX()+.5,q.getY(),q.getZ()+.5,yaw,pitch);
        p.fallDistance=0;p.setDeltaMovement(Vec3.ZERO);p.hurtMarked=true;
        d.session(p).crossed=p.server.getTickCount()+35;
        d.cue(p,w.dimension()==Level.OVERWORLD?"portal_return":"portal_cross");d.setDirty();
    }
    static BlockPos start(WorldBook d,int i){return d.center(5+i).offset(0,1,Plan.START[i]);}
    public static void preview(WorldBook d,ServerPlayer p,int i){
        if(!p.isCreative())return;
        previewCommand(d,p,i);
    }
    static void previewCommand(WorldBook d,ServerPlayer p,int i){
        if(d.calendar.sealed||i<0||i>=5)return;
        d.previews|=1<<i;d.setDirty();request(d,p,i,true);
    }
    static void enter(WorldBook d,ServerPlayer p,int i){request(d,p,i,false);}
    static void request(WorldBook d,ServerPlayer p,int i,boolean demo){
        var t=d.session(p);
        if(p.isPassenger()){Game.say(p,"ride");return;}
        if((demo?Works.index(p.level())>=0||Dreams.inside(p):p.level().dimension()!=Level.OVERWORLD)||!demo&&(d.story.cured||!(i==5?d.story.ending==3:d.story.open(i)))){Game.say(p,"locked");return;}
        if(Works.level(p.server,i)==null){Game.say(p,"missing");return;}
        if(t.travel==i)return;
        com.gitst.bloodsky.event.Director.stop(d,p,"travel",false);
        t.travel=i;t.preview=demo?i:-1;t.until=p.server.getTickCount()+6000;
        if(!d.ready(5+i))Game.say(p,"preparing");
    }
    static void complete(WorldBook d,ServerPlayer p){
        var t=d.session(p);int i=t.travel;boolean demo=t.preview>=0;
        if(i<0)return;
        if(p.server.getTickCount()>=t.until||!demo&&p.level().dimension()!=Level.OVERWORLD||demo&&!p.isCreative()&&!p.hasPermissions(2)||
            !demo&&(d.story.cured||!(i==5?d.story.ending==3:d.story.open(i)))){
            t.travel=t.preview=-1;Game.say(p,"cancel");return;
        }
        if(!d.ready(5+i)||p.isPassenger())return;
        var w=Works.level(p.server,i);
        if(w==null){t.travel=t.preview=-1;Game.say(p,"missing");return;}
        var start=start(d,i);
        if(!Works.available(w,start,1))return;
        // A loaded landing alone does not imply its neighbouring scene chunks are ready.
        if(i==3&&(!Works.available(w,new BlockPos(-8,97,18),1)||!Works.available(w,new BlockPos(1,97,24),1)))return;
        if(i==4&&!Works.available(w,new BlockPos(0,97,2),1))return;
        BlockPos dest=landing(w,start);
        if(dest==null)dest=landing(w,start.offset(0,0,i==3?-7:7));
        var from=demo?surface(p.serverLevel(),p.blockPosition()):landing(p.serverLevel(),d.center(i==5?0:i).offset(0,1,-4));
        String world=p.level().dimension().location().toString();
        if(from==null){from=home(p,p.server.overworld().getSharedSpawnPos());world="minecraft:overworld";}
        if(dest==null||from==null){Game.say(p,"blocked");t.travel=t.preview=-1;return;}
        var v=d.person(p);v.route=i;v.preview=demo;v.exitWorld=world;v.returnPos=from.asLong();v.yaw=p.getYRot();v.pitch=p.getXRot();
        if(demo)d.trials.put(p.getStringUUID(),d.story.rehearsal(i,p.server.overworld().getGameTime()));
        else{
            if(i<5)v.discovered|=1<<i;
            if(i==0)d.story.line.ring(d.story.now);
            if(i==3&&d.story.note<0)d.story.note=d.story.now;
            if(i==4&&!v.visited){v.visited=true;Game.give(d,p,11);}
        }
        jump(d,p,w,dest,i==2?-90:i==3?180:0,0);
        if(p.level()==w&&!demo&&i<5)Honors.grant(p,"portal",false);
        if(p.level()==w)com.gitst.bloodsky.event.Director.record(d,p,com.gitst.bloodsky.campaign.EventDirector.TRANSIT,"route_"+i,p.blockPosition(),true);
        if(demo)Game.say(p,"preview");
        if(i==2)com.gitst.bloodsky.entity.Actor.appear(w,14,new Vec3(3.5,97,2.5),null);
        if(i==3){
            // Keep the Shepherd's full 1.5-block body clear of the pillars. The Administrator inspects a trail fissure.
            com.gitst.bloodsky.entity.Actor.appear(w,2,new Vec3(-7.5,97,18.5),new Vec3(-7.5,97,-12));
            com.gitst.bloodsky.entity.Actor.appear(w,8,new Vec3(1.5,97,24.5),null);
        }
        if(i==4&&!d.story.cured&&!d.story.closed)com.gitst.bloodsky.entity.Actor.mirror(p,new Vec3(.5,97,2.5));
    }
    static void cross(WorldBook d,ServerPlayer p){
        var t=d.session(p);if(t.travel>=0||p.server.getTickCount()<t.crossed||p.isPassenger())return;
        var w=p.serverLevel();int route=Works.index(w);
        if(route<0&&w.dimension()!=Level.OVERWORLD)return;
        var box=p.getBoundingBox();boolean touching=false;
        for(var q:BlockPos.betweenClosed(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))){
            var b=w.getBlockState(q);
            if(!(b.getBlock() instanceof com.gitst.bloodsky.block.Prop prop)||!(prop.kind.endsWith("_gate")||prop.kind.equals("glitch_portal")))continue;
            boolean side=b.hasProperty(com.gitst.bloodsky.block.Prop.FACE)&&b.getValue(com.gitst.bloodsky.block.Prop.FACE).getAxis()==Direction.Axis.X;
            if(!(side?Siting.crossed(box.minX,box.maxX,q.getX()):Siting.crossed(box.minZ,box.maxZ,q.getZ())))continue;
            touching=true;if(t.touching)break;
            t.touching=true;
            int id=Works.site(d,w,q);String a=Works.action(d,w,q,id);
            if("back".equals(a)){back(d,p);return;}
            if("enter".equals(a)){
                if((d.prepared&(1<<id))!=0&&p.isCreative()&&p.hasPermissions(2))preview(d,p,id);
                else if(d.story.open(id))enter(d,p,id);
                else Game.say(p,"locked");return;
            }
            if("end".equals(a)&&d.story.ending==3){enter(d,p,5);return;}
            if(p.isCreative()&&route<0&&a==null)for(int i=0;i<5;i++)if(prop.kind.equals(Plan.gateName(i))){preview(d,p,i);return;}
        }
        t.touching=touching;
    }
    static void back(WorldBook d,ServerPlayer p){
        var pending=d.session(p);pending.preview=pending.travel=-1;
        var v=d.person(p);if(Dreams.inside(p)){Dreams.wake(d,p);return;}if(Works.index(p.level())<0)return;
        if(p.isPassenger()){Game.say(p,"ride");return;}
        ServerLevel w=p.server.overworld();
        var loc=net.minecraft.resources.ResourceLocation.tryParse(v.exitWorld);
        if(loc!=null){
            var previous=p.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,loc));
            if(previous!=null)w=previous;
        }
        BlockPos q=v.returnPos==0?null:landing(w,BlockPos.of(v.returnPos));
        if(q==null)w=p.server.overworld();
        if(q==null&&v.route>=0&&d.ready(v.route%5))q=landing(w,d.center(v.route%5).offset(0,1,-3));
        if(q==null)for(int x=-12;x<=12&&q==null;x++)for(int z=-12;z<=12;z++){
            BlockPos c=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,w.getSharedSpawnPos().offset(x,0,z));
            if(safe(w,c)){q=c;break;}
        }
        if(q==null){Game.say(p,"blocked");return;}
        boolean preview=v.preview;d.trials.remove(p.getStringUUID());v.route=-1;v.preview=false;jump(d,p,w,q,v.yaw,v.pitch);if(preview)v.waitUntil=0;
    }
    static void tick(WorldBook d,ServerPlayer p){
        var t=d.session(p);
        if(t.travel>=0){complete(d,p);return;}
        if(!d.story.cured)cross(d,p);
        if(d.session(p)!=t)return;
        int i=Works.index(p.level());
        if(i<0)return;
        if(i==4&&p.getX()>256)i=5;
        if(p.getY()<89){
            BlockPos q=landing(p.serverLevel(),start(d,i));
            if(q!=null){p.stopRiding();jump(d,p,p.serverLevel(),q,0,0);}else back(d,p);
        }else if(t.returning>0){
            if(p.position().distanceToSqr(t.start)>.08){t.returning=0;Game.say(p,"cancel");}
            else if(--t.returning==0)back(d,p);
        }
    }
}
