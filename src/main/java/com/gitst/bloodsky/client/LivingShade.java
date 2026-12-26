package com.gitst.bloodsky.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import static com.gitst.bloodsky.client.Client.*;

/** Darken the sampled local texture on this draw only, including wool and profession layers. */
@Mod.EventBusSubscriber(modid="bloodsky",value=Dist.CLIENT)
public final class LivingShade {
    static boolean inside;
    static void receive(com.gitst.bloodsky.network.Link.Tint packet){
        if(mc.level==null)return;
        var e=mc.level.getEntity(packet.id());
        if(e!=null&&e.getUUID().equals(packet.uuid()))e.getPersistentData().putBoolean("BloodSkyDark",packet.dark());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void before(RenderLivingEvent.Pre<?,?> event){
        LivingEntity mob=event.getEntity();
        if(inside||view==null||view.phase()>=10||view.phase()==0||mc.level==null||mc.level.dimension()!=net.minecraft.world.level.Level.OVERWORLD||
            mob.hasCustomName()||!mob.getPersistentData().getBoolean("BloodSkyDark"))return;
        LivingEntityRenderer renderer=event.getRenderer();inside=true;
        try{
            renderer.render(mob,mob.getYRot(),event.getPartialTick(),event.getPoseStack(),
                type->new Ink(event.getMultiBufferSource().getBuffer(type)),event.getPackedLight());
            event.setCanceled(true);
        }finally{inside=false;}
    }
    record Ink(VertexConsumer out) implements VertexConsumer {
        public VertexConsumer vertex(double x,double y,double z){out.vertex(x,y,z);return this;}
        public VertexConsumer color(int r,int g,int b,int a){out.color(r/13,g/13,b/10,a);return this;}
        public VertexConsumer uv(float u,float v){out.uv(u,v);return this;}
        public VertexConsumer overlayCoords(int u,int v){out.overlayCoords(u,v);return this;}
        public VertexConsumer uv2(int u,int v){out.uv2(u,v);return this;}
        public VertexConsumer normal(float x,float y,float z){out.normal(x,y,z);return this;}
        public void endVertex(){out.endVertex();}
        public void defaultColor(int r,int g,int b,int a){out.defaultColor(r/13,g/13,b/10,a);}
        public void unsetDefaultColor(){out.unsetDefaultColor();}
    }
}
