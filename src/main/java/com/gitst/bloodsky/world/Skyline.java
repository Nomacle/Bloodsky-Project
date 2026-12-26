package com.gitst.bloodsky.world;

import com.gitst.bloodsky.campaign.*;
import com.gitst.bloodsky.entity.Actor;
import net.minecraft.server.level.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Small, fixed sky fragments. Only loaded columns are considered. */
public final class Skyline {
    public long[] sites=new long[6];
    public int[] attempts=new int[6];
    public int complete;
    static final List<Plan> shapes=java.util.stream.IntStream.range(0,9).mapToObj(Plan::omen).toList();
    static class Site {long pos;int type,cursor;Site(long p,int n){pos=p;type=n;}}
    List<Site> fixed=new ArrayList<>();
    transient int round,building;
    long nextSite=100;
    boolean clear(WorldBook d,BlockPos p,int except){
        for(long site:sites)if(site!=0&&distance(p,BlockPos.of(site))<26)return false;
        for(Site site:fixed)if(distance(p,BlockPos.of(site.pos))<(except<0?22:36))return false;
        for(int i=0;i<5;i++)if(i!=except-10&&distance(p,d.center(i))<44)return false;
        return true;
    }
    double distance(BlockPos a,BlockPos b){return Math.hypot(a.getX()-b.getX(),a.getZ()-b.getZ());}
    void propose(ServerLevel w,WorldBook d,BlockPos ref){
        if(fixed.size()>=512)return;
        var known=new ArrayList<Siting.Point>();
        for(long n:sites)if(n!=0){var q=BlockPos.of(n);known.add(new Siting.Point(q.getX(),q.getZ()));}
        for(var s:fixed){var q=BlockPos.of(s.pos);known.add(new Siting.Point(q.getX(),q.getZ()));}
        int day=d.calendar.day;
        int type=day<2?0:w.random.nextInt(Math.min(9,day+1));
        for(int n=0;n<5;n++){
            double a=w.random.nextDouble()*Math.PI*2;
            int r=known.isEmpty()?65:64+w.random.nextInt(46);
            int x=ref.getX()+(int)(Math.cos(a)*r),z=ref.getZ()+(int)(Math.sin(a)*r);
            if(!Siting.allowed(known,x,z,day))continue;
            var o=new BlockPos(x,160,z);
            if(!w.hasChunksAt(o.offset(-9,0,-9),o.offset(9,0,9))||!clear(d,o,-1))continue;
            int h=ref.getY()+28+w.random.nextInt(22);
            for(int u=-9;u<=9;u+=3)for(int v=-9;v<=9;v+=3)h=Math.max(h,Works.height(w,x+u,z+v)+23);
            if(h+22>=w.getMaxBuildHeight())continue;
            o=new BlockPos(x,h,z);
            boolean air=true;
            for(var cell:shapes.get(type).cells.keySet())if(!w.isEmptyBlock(Works.at(o,cell))){air=false;break;}
            if(air){fixed.add(new Site(o.asLong(),type));d.setDirty();return;}
        }
    }
    void tick(ServerLevel w,WorldBook d){
        if(d.story.cured||w.players().isEmpty()||d.story.now%5!=0)return;
        if(d.story.now>=nextSite){
            int size=fixed.size();propose(w,d,w.players().get(Math.floorMod(round++,w.players().size())).blockPosition());
            nextSite=d.story.now+(size==fixed.size()?2400:9000+w.random.nextInt(6000));d.setDirty();
        }
        for(int a=0;a<Math.min(32,fixed.size());a++){
            var site=fixed.get(Math.floorMod(building++,fixed.size()));if(site.cursor<0)continue;
            var o=BlockPos.of(site.pos);
            if(!w.hasChunksAt(o.offset(-9,0,-9),o.offset(9,0,9)))continue;
            int n=0,budget=36;
            for(var cell:shapes.get(site.type).cells.entrySet()){
                if(n++<site.cursor)continue;
                var q=Works.at(o,cell.getKey());
                if(w.isEmptyBlock(q))w.setBlock(q,Works.state(cell.getValue()),18);
                site.cursor++;if(--budget==0){d.setDirty();return;}
            }
            site.cursor=-1;
            for(var p:w.players())if(p.blockPosition().closerThan(o,116))d.send(p,"omen",site.type,o);
            d.setDirty();return;
        }
    }
}
