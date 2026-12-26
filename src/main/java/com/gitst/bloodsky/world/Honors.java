package com.gitst.bloodsky.world;

import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.campaign.Legacy;
import java.util.*;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.level.ServerPlayer;

/** Server only. Native progress stores the awards, SavedData stores history across cycles. */
public final class Honors {
    private Honors(){}
    public static boolean eligible(ServerPlayer p,boolean command){
        var d=WorldBook.of(p.server);
        var v=d.person(p);
        return !p.isSpectator()&&!v.preview&&!v.dreamTrial&&
            (!(command||v.commandDream)||p.hasPermissions(2)&&d.session(p).testHonors);
    }
    public static void grant(ServerPlayer p,String id,boolean command){
        if(!eligible(p,command))return;
        var d=WorldBook.of(p.server);var h=d.history(p);
        if(!command&&!d.person(p).commandDream&&h.facts.add(id))d.setDirty();
        if(!h.revoked.contains(id))change(p,id,true);
    }
    static Advancement find(ServerPlayer p,String id){
        return p.server.getAdvancements().getAdvancement(Content.id("story/"+id));
    }
    static boolean change(ServerPlayer p,String id,boolean grant){
        var a=find(p,id);
        if(a==null||!a.getCriteria().containsKey("seen"))return false;
        var nativeProgress=p.getAdvancements();
        if(nativeProgress.getOrStartProgress(a).isDone()==grant)return false;
        return grant?nativeProgress.award(a,"seen"):nativeProgress.revoke(a,"seen");
    }
    static int repair(WorldBook d,ServerPlayer p,boolean explicit){
        var h=d.history(p);
        h.recover(d.story,d.person(p),d.calendar,d.endings.getOrDefault(p.getStringUUID(),0),d.adjustedProgress,d.adjustedClock);
        for(int i=1;i<=d.story.count();i++)if((d.supplied&(1<<(i-1)))==0)h.facts.add("stone"+i);
        if(Game.has(p,"bloodsky_book")&&d.story.phase>0)h.facts.add("root");
        if(explicit)h.revoked.clear();
        int count=0;
        for(String id:Legacy.IDS)if(h.facts.contains(id)&&!h.revoked.contains(id)&&change(p,id,true))count++;
        d.setDirty();p.getAdvancements().flushDirty(p);
        return count;
    }
    static void days(WorldBook d,ServerPlayer p){
        if(d.calendar.day>=15)grant(p,"day15",d.adjustedClock);
        if(d.calendar.day>=19)grant(p,"day19",d.adjustedClock);
    }
    static void stones(WorldBook d,ServerPlayer p){
        for(int i=1;i<=d.story.count();i++)grant(p,"stone"+i,(d.supplied&(1<<(i-1)))!=0);
    }
    static void finalChoice(WorldBook d,ServerPlayer p,int n){
        if(!eligible(p,d.adjustedProgress&&!d.history(p).entitled))return;
        int mask=d.endings.merge(p.getStringUUID(),1<<(n-1),(a,b)->a|b);
        if(mask==15)grant(p,"endings",false);
        d.setDirty();
    }
    public static void encounter(ServerPlayer p,int kind,boolean command){
        if(!eligible(p,command))return;
        var d=WorldBook.of(p.server);var v=d.person(p);
        if((v.witnessed&(1<<kind))!=0)return;
        v.witnessed|=1<<kind;d.setDirty();
        String id=Legacy.witness(kind);
        if(id!=null)grant(p,id,false);
        if((v.witnessed&32767)==32767)grant(p,"bestiary",false);
    }
}
