package com.gitst.bloodsky.entity;

import software.bernie.geckolib.core.animation.*;
import com.gitst.bloodsky.campaign.Encounter.Smile;
import software.bernie.geckolib.core.object.PlayState;
import java.util.concurrent.ConcurrentHashMap;

public final class LivingMotion {
    static final ConcurrentHashMap<String,RawAnimation> clips=new ConcurrentHashMap<>();
    static PlayState reach(AnimationState<Actor> s){
        if(s.getAnimatable().motion()!=Smile.REACH)return PlayState.STOP;
        return s.setAndContinue(clips.computeIfAbsent("grasp",k->RawAnimation.begin().thenPlayAndHold(k)));
    }
    static PlayState animate(AnimationState<Actor> s){
        var a=s.getAnimatable();int i=a.kind,m=a.motion();
        double speed=Math.hypot(a.getX()-a.xo,a.getZ()-a.zo);
        boolean moving=speed>.009&&a.onGround();
        String gesture=switch(i){
            case 0 -> m==1?"retreat":"";
            case 1 -> m==1?"gesture":m==2?"crouch":"";
            case 2 -> m==2?"listen":"";
            case 3 -> m==1?"offer":"";
            case 4 -> m==0?"fold":"";
            case 5 -> m==1?"listen":"";
            case 6 -> m==0?"sleep":m==1?"rise":"";
            case 7 -> m>0?"reach":"";
            case 8 -> m>0?"inspect":"";
            case 9 -> "observe";
            case 10 -> m==1?"gesture":m==2?"crouch":"";
            case 11 -> m==1?"look_back":m==2?"guide":"";
            case 12 -> m==0&&a.tickCount<44?"speak":"";
            case 13 -> m==1?"conduct":m==2?"flourish":m==3?"summon":m==4?"bow":"";
            case 14 -> m==1?"fragment":m==2?"dissolve":m==3?"restore":"";
            default -> "";
        };
        boolean fast=i==1||i==9||i==10||i==11||i==12||i==14;
        String action=m<0?"vanish":m==6?"attack":
            moving?((i==12?m>=Smile.RUN:fast&&speed>.215)?"run":"walk"):gesture.isEmpty()?"idle":gesture;
        boolean step=action.equals("walk")||action.equals("run");
        double stride=i==2?3.1:i==12?(action.equals("run")?2.05:1.44):action.equals("run")?2.45:1.68;
        double period=i==2?1.28:action.equals("run")?.52:.82;
        s.getController().setAnimationSpeed(step?Math.max(i==12?.08:.22,Math.min(2.6,speed*20*period/stride)):1);
        return s.setAndContinue(clips.computeIfAbsent(action,k->switch(k){
            case "attack","scream","head_tilt","speak","observe","vanish","rise","restore","dissolve","fold" -> RawAnimation.begin().thenPlayAndHold(k);
            default -> RawAnimation.begin().thenLoop(k);
        }));
    }
}
