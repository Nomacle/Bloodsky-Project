package com.gitst.bloodsky.client;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.entity.Actor;
import com.gitst.bloodsky.campaign.EventDirector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.material.FogType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import team.lodestar.lodestone.handlers.ScreenshakeHandler;
import team.lodestar.lodestone.registry.common.particle.LodestoneParticleRegistry;
import team.lodestar.lodestone.systems.particle.builder.WorldParticleBuilder;
import team.lodestar.lodestone.systems.particle.data.GenericParticleData;
import team.lodestar.lodestone.systems.particle.data.color.ColorParticleData;
import team.lodestar.lodestone.systems.screenshake.ScreenshakeInstance;
import java.awt.Color;

import static com.gitst.bloodsky.client.Client.*;
import static com.gitst.bloodsky.campaign.EventDirector.*;

@Mod.EventBusSubscriber(modid="bloodsky",value=Dist.CLIENT)
final class Atmosphere {
    static int directed=-1,frames,passage,budget;
    static BlockPos origin;
    static final int[] haze={0xffddb1,0x675c4b,0x668693,0xa95231,0xfcfcf9,0xffdfbb,0x33283f,0xebbbcd};
    static final int[] range={150,36,86,98,108,104,31,142};
    static final String[] distant={"wind","desk_hum","page_turn","shepherd_bell","","clock_tick","wall_mining","music_box"};
    static void begin(int id,BlockPos q){
        end();directed=id;origin=q;frames=0;
        if(id==FALSE)Audio.fx("drawer",q);
        if(id==LAST||id==MARCH)Audio.fx("wind",null);
    }
    static void end(){
        if(directed==CALL)Audio.stopRing();
        directed=-1;frames=passage=0;origin=null;
    }
    static void portal(){
        passage=38;
        float gain=(float)(Config.camera.get()*Config.visual.get());
        if(gain>0&&!Config.still.get()&&!Config.lite.get())
            ScreenshakeHandler.addScreenshake(new ScreenshakeInstance(26).setIntensity(0,.19f*gain,0));
    }
    static void dust(Vec3 q,int rgb,double rise,boolean sparkle){
        if(budget<=0||Config.visual.get()<=0||mc.player.distanceToSqr(q)>2400)return;
        budget--;
        WorldParticleBuilder.create(sparkle?LodestoneParticleRegistry.SPARKLE_PARTICLE:LodestoneParticleRegistry.WISP_PARTICLE)
            .setScaleData(GenericParticleData.create(.018f,.09f,.006f).build())
            .setTransparencyData(GenericParticleData.create(.01f,.56f*Config.visual.get().floatValue(),0f).build())
            .setColorData(ColorParticleData.create(new Color(rgb)).build()).setLifetime(32)
            .setMotion(0,rise,0).spawn(mc.level,q.x,q.y,q.z);
    }
    static void tick(){
        int quality=Config.particles.get();
        budget=Config.still.get()?0:Math.min(quality*3,Config.lite.get()?2:9);
        Audio.hush(event==0||event==24);
        if(directed>=0){
            if(++frames>=RULES.get(directed).duration()||view.sealed()||mc.player.hurtTime>0)end();
            else if(directed==CALL){
                if(frames%100==1)Audio.fx("phone_ring",origin);
                if(frames%8==0)dust(origin.getCenter(),0xffc889,.014,true);
            }else if(directed==LAST&&frames%4==0){
                var p=mc.player.position().add(new Vec3(0,5,7).yRot(frames*.53f));
                dust(p,0xb55745,-.045,false);
            }
        }
        if(view.sealed())return;
        int scene=Corrosion.scene(mc.level);var p=mc.player;var rng=mc.level.random;
        if(passage>0){
            double angle=passage*.46;
            for(int i=0;i<3;i++)dust(p.position().add(new Vec3(0,.3+i*.44,1.45).yRot((float)(angle+i*2.1))),scene<0?0xd3ede1:haze[scene],.02,true);
            passage--;
        }
        if(scene>=0&&scene!=4){
            if(routeAge%620==215&&event<0&&directed<0&&mc.screen==null)Audio.fx(distant[scene],p.blockPosition().offset(6,1,4));
            if(ticks%(scene==7?4:scene==1?24:12)==0) dust(p.position().add(rng.nextInt(17)-8,scene==3?.4:3,rng.nextInt(17)-8),
                haze[scene],scene==3?.025:-.012,scene==2||scene==7);
        }
        if(budget==0||ticks%3!=0)return;
        for(var a:mc.level.getEntitiesOfClass(Actor.class,p.getBoundingBox().inflate(32),e->e.kind==9&&e.motion()<0||e.kind==13&&e.motion()==3)){
            dust(a.position().add(rng.nextDouble()-.5,rng.nextDouble()*1.95,rng.nextDouble()-.5),a.kind==9?0xf5f4ef:0xffcd85,.025,true);
            if(budget==0)break;
        }
        if(ticks%12==0&&mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit){
            var q=hit.getBlockPos();var b=mc.level.getBlockState(q);
            if(b.getBlock() instanceof com.gitst.bloodsky.block.Prop prop&&prop.kind.endsWith("_gate")&&b.getValue(com.gitst.bloodsky.block.Prop.OPEN))
                dust(q.getCenter(),0xf0cfaa,.018,true);
        }
        if(scene<0&&Corrosion.stage>7&&ticks%6==0){
            var q=p.blockPosition().offset(rng.nextInt(13)-6,0,rng.nextInt(13)-6);
            for(int j=2;j>=-3;j--)if(mc.level.getFluidState(q.above(j)).is(net.minecraft.tags.FluidTags.WATER)&&mc.level.isEmptyBlock(q.above(j+1))){
                dust(q.above(j).getCenter().add(0,.52,0),0x793544,.009,false);break;
            }
        }
    }
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e){
        if(mc.level==null||view==null||view.sealed()||Config.visual.get()<=0)return;
        int i=Corrosion.scene(mc.level);boolean wet=e.getCamera().getFluidInCamera()==FogType.WATER;
        if(i<0&&(!wet||Corrosion.stage<=4))return;
        if(!wet&&e.getCamera().getFluidInCamera()!=FogType.NONE)return;
        float f=(float)(Config.visual.get()*(i<0?(Corrosion.stage-4)/18:.65));
        int rgb=i<0?0x331427:haze[i];
        e.setRed(Mth.lerp(f,e.getRed(),(rgb>>16&255)/255f));
        e.setGreen(Mth.lerp(f,e.getGreen(),(rgb>>8&255)/255f));
        e.setBlue(Mth.lerp(f,e.getBlue(),(rgb&255)/255f));
    }
    @SubscribeEvent public static void depth(ViewportEvent.RenderFog e){
        if(mc.level==null||view==null||view.sealed()||e.getType()!=FogType.NONE||Config.visual.get()<=0)return;
        int i=Corrosion.scene(mc.level);if(i<0)return;
        float distance=Math.min(e.getFarPlaneDistance(),range[i]);e.setFarPlaneDistance(distance);
        e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(),distance*.52f));e.setCanceled(true);
    }
    // A local projection over existing scenery. No writes to blocks or block entities.
    @SubscribeEvent public static void memory(RenderLevelStageEvent e){
        if(directed!=FALSE||origin==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES||mc.level==null||
            !mc.level.hasChunkAt(origin)||!mc.level.isEmptyBlock(origin))return;
        var stack=e.getPoseStack();var eye=e.getCamera().getPosition();var batch=mc.renderBuffers().bufferSource();
        stack.pushPose();
        try{
            var ground=mc.level.getBlockState(origin.below());
            String[] props=ground.is(net.minecraft.world.level.block.Blocks.DIRT_PATH)?new String[]{"white_chair","school_desk","old_phone"}:
                ground.is(net.minecraft.tags.BlockTags.PLANKS)?new String[]{"wall_clock","old_phone","empty_frame"}:
                !mc.level.canSeeSky(origin)?new String[]{"forgotten_wood","empty_frame","forgotten_wood","fluorescent_light"}:
                switch(Math.floorMod(origin.asLong(),3)){
                    case 0->new String[]{"white_chair","music_box","white_chair"};
                    case 1->new String[]{"memory_glass","wall_clock","memory_glass"};
                    default->new String[]{"school_desk","white_chair","school_desk"};
                };
            for(int i=0;i<props.length;i++){
                BlockPos q=i==3?origin.above():origin.offset(i-1,0,0);
                if(!mc.level.hasChunkAt(q)||!mc.level.isEmptyBlock(q))continue;
                stack.pushPose();
                stack.translate(q.getX()-eye.x,q.getY()-eye.y,q.getZ()-eye.z);
                mc.getBlockRenderer().renderSingleBlock(Content.block(props[i]).defaultBlockState(),stack,batch,
                    net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level,q),OverlayTexture.NO_OVERLAY);
                stack.popPose();
            }
            batch.endBatch();
        }finally{stack.popPose();}
    }
}
