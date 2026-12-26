package com.gitst.bloodsky.world;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

final class Finale {
    static void seal(WorldBook d,MinecraftServer s){
        d.eject=false;
        if(!d.collapse.begin(d.story.cured))return;
        for(var p:s.getPlayerList().getPlayers())Dreams.cancel(d,p);
        for(var p:s.getPlayerList().getPlayers())Honors.grant(p,"collapse",d.adjustedClock);
        d.sync(s,"collapse");s.overworld().getDataStorage().save();
    }
    static boolean film(WorldBook d,MinecraftServer s){
        if(!d.collapse.active())return false;
        if(d.collapse.step()){
            for(var p:s.getPlayerList().getPlayers())d.session(p).kick=35;
            d.sync(s,"eject");s.overworld().getDataStorage().save();
        }else if(d.collapse.age%40==0)d.setDirty();
        return true;
    }
    static void restart(WorldBook d,MinecraftServer server){
        var w=server.overworld();d.adjustedProgress=d.adjustedClock=false;d.supplied=0;d.calendar=new com.gitst.bloodsky.campaign.Rhythm();d.calendar.start(0,w.getDayTime());
        d.collapse=new com.gitst.bloodsky.campaign.Rhythm.Collapse();d.eject=false;
        for(var p:List.copyOf(server.getPlayerList().getPlayers())){
            Posture.leave(p);Dreams.cancel(d,p);if(Dreams.inside(p))Dreams.wake(d,p);
            if(Works.index(p.level())>=0){p.stopRiding();Passage.back(d,p);}
            Dreams.returnItems(p);
        }
        for(var q:w.getServer().getPlayerList().getPlayers())com.gitst.bloodsky.event.Director.stop(d,q,"reset",false);
        var old=d.story;d.story=new com.gitst.bloodsky.campaign.Story();d.story.advance(1);d.story.desk=w.random.nextInt(9);
        // Offline travellers keep only the data needed to restore position and mode.
        for(var entry:old.players.entrySet()){
            var v=entry.getValue();if(v.route<0&&v.oldMode<0)continue;
            var a=d.story.person(entry.getKey());a.origin=v.origin;a.exitWorld=v.exitWorld;a.pillow=v.pillow;a.bed=v.bed;a.returnPos=v.returnPos;
            a.oldMode=v.oldMode;a.sleepYaw=v.sleepYaw;a.sleepPitch=v.sleepPitch;a.yaw=v.yaw;a.pitch=v.pitch;a.route=v.route;a.dreamTicks=600;
        }
        d.arrivals=new com.gitst.bloodsky.campaign.Arrivals();d.campaign=UUID.randomUUID().toString();d.sessions.clear();d.trials.clear();d.checking.clear();
        d.doors.clear();d.previews=d.prepared=0;d.imitateAt=-1;d.thanks=0;d.skyline.nextSite=12000;
        d.scars.fresh.clear();d.scars.revert=true;d.facades.clear();d.audit.clear();d.replica.clear();d.palette="oak_planks";
        d.plans.clear();d.harvested.clear();Arrays.fill(d.retry,0);
        if(d.job!=null&&d.job.ticket!=null){
            var j=d.job;var dest=Works.level(server,j.id-5);
            if(dest!=null)dest.getChunkSource().removeRegionTicket(net.minecraft.server.level.TicketType.PORTAL,new net.minecraft.world.level.ChunkPos(j.ticket),0,j.ticket);
        }
        d.job=null;d.paused.clear();Works.release(d,w);
        for(var p:server.getPlayerList().getPlayers()){Game.restore(p,"bloodsky_book");Game.reconcile(d,p);}
        d.sync(server,"worldReset");w.getDataStorage().save();
    }
    static void tick(WorldBook d,ServerPlayer p){
        var t=d.session(p);var v=d.person(p);
        if(t.kick>0){
            if(--t.kick==0)p.connection.disconnect(Component.translatable("ui.bloodsky.shutdown"));
            return;
        }
        if(t.grace>0){t.grace--;return;}
        if(p.isSleeping())p.stopSleepInBed(true,false);
        if(!Dreams.inside(p)||!v.lost){Dreams.begin(d,p,3);return;}
        var o=Dreams.origin(v,3);
        if(p.getY()<96||!p.blockPosition().closerThan(o,22))p.teleportTo(o.getX()+.5,97,o.getZ()-5.5);
        if(v.explored()){
            d.setDirty();p.server.overworld().getDataStorage().save();
            d.cue(p,"fault");t.kick=35;
        }else if(v.blackTicks%20==0)d.setDirty();
    }
    static void reset(WorldBook d,ServerPlayer p){
        if(p.server.isDedicatedServer()||!d.leader(p)||!d.calendar.sealed)return;
        restart(d,p.server);
    }
}
