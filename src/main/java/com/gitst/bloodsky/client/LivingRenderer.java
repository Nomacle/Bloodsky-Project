package com.gitst.bloodsky.client;

import com.gitst.bloodsky.entity.Actor;
import com.gitst.bloodsky.campaign.Encounter.Smile;
import com.gitst.bloodsky.Content;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.object.Color;

final class LivingRenderer extends GeoEntityRenderer<Actor> {
    static final class Rig extends GeoModel<Actor> {
        final ResourceLocation geo,skin,animation;
        Rig(String n){
            geo=Content.id("geo/"+n+".geo.json");skin=Content.id("textures/living/"+n+".png");
            animation=Content.id("animations/"+n+".animation.json");
        }
        public ResourceLocation getModelResource(Actor a){return geo;}
        public ResourceLocation getAnimationResource(Actor a){return animation;}
        public ResourceLocation getTextureResource(Actor a){
            if((a.kind==1||a.kind==10)&&a.copy().isPresent()&&a.level().getPlayerByUUID(a.copy().get()) instanceof AbstractClientPlayer other)
                return other.getSkinTextureLocation();
            return skin;
        }
        public RenderType getRenderType(Actor a,ResourceLocation r){return a.kind==9||a.kind==12?RenderType.entityCutoutNoCull(r):RenderType.entityTranslucent(r);}
        public void setCustomAnimations(Actor a,long id,AnimationState<Actor> animation){
            var view=animation.getData(DataTickets.ENTITY_MODEL_DATA);
            getBone("gaze").ifPresent(head->{
                if(view==null||a.kind==5||a.kind==6&&a.motion()!=2){head.setRotY(0);head.setRotX(0);return;}
                // Vanilla already interpolates the two-degree look controller, including entry into the pose.
                float focus=(a.kind==12||a.kind==1)?0.89f:1f;
                head.setRotY(Mth.clamp(view.netHeadYaw(),-44,44)*Mth.DEG_TO_RAD*focus);
                head.setRotX(Mth.clamp(view.headPitch(),-23,23)*Mth.DEG_TO_RAD*focus);
            });
            if(a.kind==12){
                float time=a.tickCount+animation.getPartialTick()+a.getId()*13;
                if(a.motion()>Smile.WATCH){
                    boolean running=a.motion()>=Smile.RUN;
                    float tremor=com.gitst.bloodsky.Config.still.get()?.012f:running?.135f:.19f;
                    float step=a.poseTicks+animation.getPartialTick();
                    float open=running?1:Math.min(1,step/Smile.APPROACH_TICKS);
                    getBone("torso").ifPresent(b->{
                        b.setRotZ(tremor*.68f*Mth.sin(time*2.1f));
                        b.setRotX(b.getRotX()+tremor*.22f*Mth.sin(time*1.7f));
                    });
                    getBone("neck").ifPresent(b->b.setRotY(tremor*Mth.sin(time*1.51f)));
                    getBone("head").ifPresent(b->b.setRotZ(.12f*open+tremor*Mth.sin(time*2.25f)));
                    getBone("shoulder_l").ifPresent(b->b.setRotX(b.getRotX()+tremor*.65f*Mth.sin(time*1.83f)));
                    getBone("shoulder_r").ifPresent(b->b.setRotX(b.getRotX()+tremor*.65f*Mth.sin(time*2.08f)));
                    getBone("jaw").ifPresent(b->b.setRotX(open*1.03f+tremor*.28f*open*Mth.sin(time*2.4f)));
                }
            }
            if(a.kind==14)for(int i=0;i<6;i++){
                var bone=getBone("shard"+i);
                if(bone.isPresent())bone.get().setHidden(a.motion()==2&&a.poseTicks>i*6+9);
            }
        }
    }
    private net.minecraft.client.model.PlayerModel<AbstractClientPlayer> classic,slim;
    LivingRenderer(EntityRendererProvider.Context ctx,int index){
        super(ctx,new Rig(Actor.NAMES[index]));shadowRadius=.23f;
        if(index==1||index==10){
            classic=new net.minecraft.client.model.PlayerModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER),false);
            slim=new net.minecraft.client.model.PlayerModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM),true);
        }
    }
    private void portrait(AbstractClientPlayer source,float dt,PoseStack ps,MultiBufferSource buffers,int light){
        var model="slim".equals(source.getModelName())?slim:classic;
        float body=Mth.rotLerp(dt,source.yBodyRotO,source.yBodyRot);
        float head=Mth.rotLerp(dt,source.yHeadRotO,source.yHeadRot);
        model.crouching=source.isCrouching();model.riding=source.isPassenger();
        model.attackTime=source.getAttackAnim(dt);
        model.leftArmPose=model.rightArmPose=net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        if(source.isUsingItem()){
            var pose=switch(source.getUseItem().getUseAnimation()){
                case BOW->net.minecraft.client.model.HumanoidModel.ArmPose.BOW_AND_ARROW;
                case BLOCK->net.minecraft.client.model.HumanoidModel.ArmPose.BLOCK;
                default->net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
            };
            if((source.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT)==(source.getUsedItemHand()==net.minecraft.world.InteractionHand.MAIN_HAND))model.rightArmPose=pose;
            else model.leftArmPose=pose;
        }
        model.prepareMobModel(source,source.walkAnimation.position(dt),source.walkAnimation.speed(dt),dt);
        model.setupAnim(source,source.walkAnimation.position(dt),source.walkAnimation.speed(dt),source.tickCount+dt,Mth.wrapDegrees(head-body),source.getViewXRot(dt));
        model.hat.visible=source.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.HAT);
        model.jacket.visible=source.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.JACKET);
        model.leftSleeve.visible=source.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible=source.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE);
        model.leftPants.visible=source.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible=source.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_PANTS_LEG);
        ps.pushPose();
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180-body));
        float crawl=source.getSwimAmount(dt);
        if(crawl>0){ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90*crawl));ps.translate(0,-crawl,.23*crawl);}
        ps.scale(-.9375f,-.9375f,.9375f);
        ps.translate(0,-1.501,0);
        model.renderToBuffer(ps,buffers.getBuffer(RenderType.entityTranslucent(source.getSkinTextureLocation())),light,
            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,1,1,1,1);
        ps.popPose();
    }
    float opacity(Actor a,float dt){
        if(a.kind==9||a.kind==12||a.kind==1||a.kind==10)return 1;
        float f=Math.min(1,(a.tickCount+dt)/34f);
        if(a.motion()<0)f*=Math.max(0,1-(a.fadeTicks+dt)/(a.kind==10?20:40));
        return f;
    }
    public Color getRenderColor(Actor a,float dt,int light){return Color.ofRGBA(1f,1f,1f,opacity(a,dt));}
    @Override public void render(Actor a,float yaw,float dt,PoseStack ps,MultiBufferSource b,int light){
        if(classic!=null&&a.copy().isPresent()&&a.level().getPlayerByUUID(a.copy().get()) instanceof AbstractClientPlayer source){
            portrait(source,dt,ps,b,light);return;
        }
        if(a.kind==12)light=LightTexture.pack(Math.max(4,LightTexture.block(light)),LightTexture.sky(light));
        super.render(a,yaw,dt,ps,b,light);Puppet.accents(a,yaw,dt,ps,b,opacity(a,dt));
    }
}
