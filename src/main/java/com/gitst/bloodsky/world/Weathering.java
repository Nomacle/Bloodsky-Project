package com.gitst.bloodsky.world;

import com.gitst.bloodsky.Content;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Weathering {
    record Change(long pos,String before,String after){}
    List<Change> changes=new ArrayList<>();
    transient ArrayDeque<ChunkPos> fresh=new ArrayDeque<>();
    transient int undo;
    boolean revert;
    @SubscribeEvent public static void load(ChunkEvent.Load e){
        if(e.isNewChunk()&&e.getLevel() instanceof ServerLevel w&&w.dimension()==Level.OVERWORLD){
            var pos=e.getChunk().getPos();
            w.getServer().execute(()->{
                var d=WorldBook.of(w.getServer());
                if(d.story.phase>0&&!d.story.cured&&d.scars.fresh.size()<128)d.scars.fresh.add(pos);
            });
        }
    }
    static String natural(BlockState s){
        if(s.is(Blocks.GRASS_BLOCK)&&s.equals(Blocks.GRASS_BLOCK.defaultBlockState()))return "grass_block";
        if(s.is(Blocks.DIRT))return "dirt";
        if(s.is(Blocks.STONE))return "stone";
        return s.isAir()?"air":null;
    }
    void put(ServerLevel w,BlockPos q,String wanted){
        if(changes.size()>=4096||w.isOutsideBuildHeight(q))return;
        String was=natural(w.getBlockState(q));if(was==null||was.equals(wanted)||!wanted.equals("air")&&!was.equals("air"))return;
        if(w.setBlock(q,Works.state(wanted),18))changes.add(new Change(q.asLong(),was,wanted));
    }
    void tick(ServerLevel w,WorldBook d){
        if(d.story.cured||d.calendar.day==1)revert=!changes.isEmpty();
        if(revert){
            for(int i=0;i<12&&!changes.isEmpty();i++){
                if(undo>=changes.size())undo=0;
                var c=changes.get(undo);var q=BlockPos.of(c.pos());
                if(!w.hasChunkAt(q)){undo++;continue;}
                if(w.getBlockState(q).equals(Works.state(c.after())))w.setBlock(q,Works.state(c.before()),18);
                changes.set(undo,changes.get(changes.size()-1));changes.remove(changes.size()-1);d.setDirty();
            }
            if(changes.isEmpty())revert=false;
            if(d.calendar.day==1||d.story.cured)return;
        }
        if(revert||d.story.cured||d.calendar.pending||d.story.now%8!=0||fresh.isEmpty()||changes.size()>=4096)return;
        var chunk=fresh.removeFirst();int day=d.calendar.day;
        if(day<3||w.random.nextInt(100)>=day*2||!w.hasChunk(chunk.x,chunk.z))return;
        int x=chunk.getMiddleBlockX(),z=chunk.getMiddleBlockZ(),h=w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)-1;
        var o=new BlockPos(x,h,z);
        if(h<54||!d.skyline.clear(d,o,-1)||w.players().stream().anyMatch(p->p.blockPosition().closerThan(o,32)))return;
        var terrain=w.getChunk(chunk.x,chunk.z);
        if(!terrain.getBlockEntities().isEmpty()||terrain.getInhabitedTime()>80||!terrain.getAllReferences().isEmpty())return;
        for(var v:d.story.players.values())if(v.base!=0&&BlockPos.of(v.base).closerThan(o,64))return;
        if(!w.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,new net.minecraft.world.phys.AABB(o).inflate(8,16,8)).isEmpty())return;
        // Reject mixed, flooded, built or occupied footprints before making any cut.
        for(int a=-6;a<=6;a++)for(int b=-4;b<=4;b++){
            var q=o.offset(a,0,b);
            for(int k=2;k<=15;k++)if(!w.isEmptyBlock(q.above(k)))return;
            if(!w.getBlockState(q.above()).canBeReplaced()||!w.getFluidState(q.above()).isEmpty()||natural(w.getBlockState(q))==null||w.isEmptyBlock(q))return;
            for(int k=1;k<=Math.min(8,day/2);k++)if(natural(w.getBlockState(q.below(k)))==null||w.isEmptyBlock(q.below(k)))return;
        }
        int form=w.random.nextInt(day>=15?6:day>=9?5:day>=5?4:3);
        if(form==0||form==1){
            for(int j=-5;j<=5;j++){
                int width=day>=12&&form==1&&Math.abs(j)<4?(day>=17?3:2):1;
                for(int a=0;a<width;a++){
                    var q=o.offset(j,0,(int)Math.round(Math.sin(j*.8+form))-width/2+a);
                    int depth=Math.min(day/2,Math.min(7,6-Math.abs(j)+w.random.nextInt(2)));
                    for(int k=0;k<depth;k++)put(w,q.below(k),"air");
                }
            }
        }else if(form==2){
            for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++){
                int k=Math.abs(a)+Math.abs(b);if(k>3)continue;
                for(int t=0;t<4-k;t++)put(w,o.offset(a,5+day/3-t,b),t==0?"withered_grass":"fractured_stone");
                if(day>=9&&k==3)put(w,o.offset(a*2,3+Math.floorMod(a-b,3),b*2),"fractured_stone");
            }
        }else if(form>=4){
            for(int a=-5;a<=5;a++){
                int archHeight=2+(int)Math.round(7*Math.cos(a*.31));
                if(form==4||Math.abs(a)>2)for(int i=0;i<2;i++)put(w,o.offset(a,archHeight+i,0),"fractured_stone");
                if(Math.abs(a)==5)put(w,o.offset(a,1,0),"fractured_stone");
                if(form==5)for(int k=0;k<6-Math.abs(a);k++)put(w,o.offset(a,-k,1),"air");
            }
        }else{
            for(int y=1;y<=8;y++)put(w,o.offset(y/4,y,0),"dark_trunk");
            for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)if(Math.abs(a)+Math.abs(b)<4)put(w,o.offset(a+2,9+Math.abs(a),b),"pale_leaves");
        }
        d.setDirty();
    }
}
