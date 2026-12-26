package com.gitst.bloodsky.campaign;

import java.util.*;
import java.util.function.BooleanSupplier;

/** Facts outlive a story cycle. Test grants only modify vanilla progress. */
public final class Legacy {
    public static final List<String> IDS=List.of(("root sky portal origin day15 day19 stone1 stone2 stone3 stone4 stone5 ritual "+
        "silhouette other grinning_one shepherd procession bestiary dream nightmare wonderland memory_fragment stopped_watch disc_lost "+
        "call false_memory silence crack collapse endings").split(" "));
    public final Set<String> facts=new LinkedHashSet<>(), revoked=new HashSet<>();
    public boolean entitled,delivered;
    public long rescueAt,returnAt,voiceAt;
    public boolean pending(){return entitled&&!delivered;}
    public void purify(){entitled=true;facts.add("ritual");}
    public boolean deliver(BooleanSupplier insert){
        if(!pending()||!insert.getAsBoolean())return false;
        return delivered=true;
    }
    public boolean speak(long now){
        if(now<voiceAt)return false;
        voiceAt=now+160;return true;
    }
    public boolean rescue(long now,boolean equipped,boolean eligible,boolean totem){
        if(!equipped||!eligible||totem||now<rescueAt)return false;
        rescueAt=now+12000;return true;
    }
    public boolean recall(long now,boolean equipped,boolean valid){
        if(!equipped||!valid||now<returnAt)return false;
        returnAt=now+6000;return true;
    }
    public static double damage(boolean equipped,boolean eligible,boolean fall){
        return !eligible||!equipped?1:fall?.25:.8;
    }
    public static int modifierChange(boolean equipped,boolean applied){
        return equipped==applied?0:equipped?1:-1;
    }
    public void recover(Story s,Story.Person v,Rhythm r,int endings,boolean assisted,boolean clock){
        if(v.intro||v.raised)facts.add("root");
        if(v.seenSites!=0)facts.add("sky");
        if(!v.preview&&v.discovered!=0)facts.add("portal");
        if(!assisted)for(int i=0;i<5&&(s.stones&(1<<i))!=0;i++)facts.add("stone"+(i+1));
        if(!clock&&s.phase>0){
            if(r.day>=15)facts.add("day15");
            if(r.day>=19)facts.add("day19");
        }
        if(endings==15)facts.add("endings");
        for(int k:new int[]{9,1,12,2})if((v.witnessed&(1<<k))!=0)facts.add(witness(k));
        if((v.witnessed&32767)==32767)facts.add("bestiary");
        if(entitled)facts.add("ritual");
    }
    public static String witness(int kind){
        return switch(kind){case 9->"silhouette";case 1->"other";case 12->"grinning_one";case 2->"shepherd";default->null;};
    }
    public void migrate(Story s,Story.Person v,Rhythm r,boolean assisted,boolean clock,int endings){
        recover(s,v,r,endings,assisted,clock);
        // Only pre-existing participants with a consistent, completed 1.5 ritual.
        if(s.cured&&s.stones==31&&s.phase>=10&&s.phase<=12&&!assisted&&!r.sealed&&
           (v.intro||v.raised||v.discovered!=0||endings!=0||v.visited))purify();
        // lastDream is written by the sleep lottery before travel, so never use it as proof.
        if(!v.dreamTrial&&!v.commandDream&&v.oldMode>=0&&v.nightmare>=0&&v.nightmare<3)
            facts.add(List.of("dream","nightmare","wonderland").get(v.nightmare));
        if(!assisted&&(v.insights&8)!=0&&v.director.log.stream().anyMatch(e->"the_call".equals(e.id())&&"ACTIVE".equals(e.result())&&!"command".equals(e.reason())))facts.add("call");
    }
}
