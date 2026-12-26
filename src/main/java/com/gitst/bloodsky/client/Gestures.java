package com.gitst.bloodsky.client;

import com.gitst.bloodsky.Config;
import com.gitst.bloodsky.network.Link;
import com.gitst.bloodsky.world.Posture;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.util.Mth;
import java.util.WeakHashMap;
import static com.gitst.bloodsky.client.Client.mc;

/** Player Animator layer. A layer never retains its player, camera, world or inventory. */
final class Gestures implements IAnimation {
    static final WeakHashMap<AbstractClientPlayer,Gestures> layers=new WeakHashMap<>();
    static final int CRAWL=1,SIT=2,RISE=3,PHONE=4,READ=5,STONE=6,WAKE=7,RITUAL=8,REACH=9;
    int cue,left,duration,pose,age;
    float step,amount,blend,oldStep,partial;
    boolean seated;
    static Gestures layer(AbstractClientPlayer player){
        return layers.computeIfAbsent(player,p->{
            var g=new Gestures();PlayerAnimationAccess.getPlayerAnimLayer(p).addAnimLayer(1800,g);return g;
        });
    }
    static void accept(Link.Motion m){
        if(mc.level==null||!(mc.level.getEntity(m.id()) instanceof AbstractClientPlayer player)||!player.getUUID().equals(m.uuid()))return;
        var g=layer(player);
        if(m.gesture()==0){g.cue=g.left=g.pose=0;g.blend=0;return;}
        if(g.left>0&&g.cue==RITUAL&&m.gesture()!=WAKE)return;
        g.cue=m.gesture();g.duration=g.left=m.duration();
    }
    static void update(){
        for(var p:mc.level.players()){
            if(p.distanceToSqr(mc.player)>80*80)continue;
            var g=layer(p);
            boolean seat=p.getVehicle() instanceof ArmorStand a&&a.isMarker()&&a.isInvisible();
            if(g.seated&&!seat&&g.left==0){g.cue=RISE;g.left=g.duration=15;}
            g.seated=seat;
            boolean conflict=!p.isAlive()||p.isSleeping()||p.isFallFlying()||p.isInWaterOrBubble()||p.isInLava()||p.isSpectator()||
                !Posture.crawling(p)&&(p.hurtTime>0||p.isUsingItem()||p.isPassenger()&&!seat||p.swinging&&g.left<g.duration-6);
            if(conflict){g.pose=g.left=g.cue=0;g.blend=0;continue;}
            boolean crawl=Posture.crawling(p);
            int next=crawl?CRAWL:seat?SIT:g.left>0?g.cue:p==mc.player&&mc.screen instanceof Journal?READ:0;
            if(g.left>0)g.left--;
            if(g.pose!=next&&next!=0){g.pose=next;g.age=0;g.blend=0;}
            g.age++;g.blend=Mth.approach(g.blend,next>0?1:0,.18f);
            if(g.blend<=0)g.pose=0;
            g.amount=Mth.lerp(.32f,g.amount,Math.min(1,p.walkAnimation.speed()*3.5f));
            g.oldStep=g.step;g.step+=crawl?Math.min(.61f,(float)Math.hypot(p.getX()-p.xo,p.getZ()-p.zo)*4.9f):.24f*g.amount;
        }
    }
    public boolean isActive(){return pose!=0&&blend>0;}
    public void setupAnim(float delta){partial=delta;}
    public Vec3f get3DTransform(String part,TransformType type,float dt,Vec3f current){
        if(!isActive()||type!=TransformType.ROTATION)return current;
        boolean arm=part.equals("rightArm")||part.equals("leftArm");
        boolean leg=part.equals("rightLeg")||part.equals("leftLeg");
        boolean chest=part.equals("torso");
        if(!arm&&!leg&&!chest)return current;
        int s=part.startsWith("left")?1:-1;
        float x=0,y=0,z=0;
        float phase=Mth.lerp(dt,oldStep,step),wave=s*Mth.sin(phase)*amount;
        float t=Mth.clamp((age+partial)/Math.max(1,duration),0,1);
        float arc=Mth.sin(t*Mth.PI);
        switch(pose){
            case CRAWL -> {
                if(arm){x=-3.04f+.075f*wave;y=s*(.12f+.05f*amount);z=s*(.48f+.36f*wave);}
                if(leg){x=-.085f-.06f*wave;y=.07f*s;z=s*(.12f-.16f*wave);}
                if(chest){x=.015f*wave;y=.06f*wave;}
            }
            case SIT -> {
                if(leg){x=-1.39f;y=.16f*s;z=.035f*s;}
                if(arm){x=-.74f;y=-.15f*s;}
                if(chest)x=.07f;
            }
            case RISE -> {if(leg)x=-.68f*(1-t);else x=chest?.28f*arc:-.41f*arc;}
            case PHONE -> {if(!arm||s>0)return current;x=-2.25f;y=.25f;z=-.27f;}
            case READ -> {if(!arm)return current;x=-1.10f;y=-s*.27f;z=s*.08f;}
            case STONE -> {if(!arm)return current;x=s<0?-1.38f:-.84f;y=-s*.31f;}
            case WAKE -> {if(arm){x=-1.92f*arc;z=s*.48f*arc;}else if(chest)x=.18f*arc;else return current;}
            case RITUAL -> {if(!arm)return current;x=-1.08f-arc*.92f;z=.38f*s*arc;y=-.12f*s;}
            case REACH -> {if(!arm||s>0)return current;x=-1.28f*arc;}
            default -> {return current;}
        }
        float f=blend*(Config.still.get()&&pose>2?.4f:1f);
        return new Vec3f(Mth.lerp(f,current.getX(),x),Mth.lerp(f,current.getY(),y),Mth.lerp(f,current.getZ(),z));
    }
}
