package com.gitst.bloodsky.world;

import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.block.Prop;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.UUID;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Posture {
    static final String SEAT="BloodSkyChair";
    static final AttributeModifier SLOW=new AttributeModifier(UUID.fromString("76b58f12-74ac-4caa-b2b7-9a88b11747ed"),"BloodSky crawl",-.52,AttributeModifier.Operation.MULTIPLY_TOTAL);
    static boolean fits(ServerPlayer p,Pose pose){
        return p.level().noCollision(p,p.getDimensions(pose).makeBoundingBox(p.position()).deflate(.00001));
    }
    static boolean allowed(ServerPlayer p){
        return p.isAlive()&&!p.isPassenger()&&!p.isSleeping()&&!p.isSpectator()&&!p.getAbilities().flying&&!p.onClimbable()
            &&!p.isFallFlying()&&!p.isInWaterOrBubble()&&!p.isInLava()&&!Dreams.inside(p);
    }
    @SubscribeEvent public static void eye(net.minecraftforge.event.entity.EntityEvent.Size e){
        if(e.getPose()==Pose.SWIMMING&&e.getEntity() instanceof net.minecraft.world.entity.player.Player p&&p.tickCount>0&&crawling(p))e.setNewEyeHeight(.32f);
    }
    static void release(ServerPlayer p){
        var speed=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null&&speed.hasModifier(SLOW)){
            speed.removeModifier(SLOW);
            if(p.getForcedPose()==Pose.SWIMMING)p.setForcedPose(null);
            p.refreshDimensions();
        }
    }
    static void toggle(ServerPlayer p,WorldBook d){
        var t=d.session(p);long now=p.server.overworld().getGameTime();
        if(t.posture>now)return;t.posture=now+5;
        var speed=p.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;
        if(speed.hasModifier(SLOW)){
            if(!com.gitst.bloodsky.campaign.Milestones.canStand(true,fits(p,Pose.STANDING))){Game.say(p,"crawlLow");return;}
            release(p);p.setPose(Pose.STANDING);return;
        }
        if(!allowed(p)||!p.onGround()||p.getForcedPose()!=null||!fits(p,Pose.SWIMMING))return;
        speed.addTransientModifier(SLOW);p.setSprinting(false);p.setForcedPose(Pose.SWIMMING);p.setPose(Pose.SWIMMING);
        p.refreshDimensions();
    }
    public static boolean crawling(net.minecraft.world.entity.player.Player p){
        var speed=p.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed!=null&&speed.hasModifier(SLOW);
    }
    static boolean sit(ServerPlayer p,BlockPos q){
        if(p.isPassenger()||p.isSleeping()||p.isSpectator()||p.distanceToSqr(q.getCenter())>20)return false;
        var w=p.serverLevel();var state=w.getBlockState(q);if(!state.is(Content.block("white_chair")))return false;
        if(!w.getEntitiesOfClass(ArmorStand.class,new AABB(q).inflate(.2),s->seat(s)&&s.getPersistentData().getLong(SEAT)==q.asLong()).isEmpty()){Game.say(p,"seatBusy");return false;}
        var facing=state.getValue(Prop.FACE);
        var centre=Vec3.atBottomCenterOf(q).add(.065*facing.getStepX(),9/16.,.065*facing.getStepZ());
        if(!w.noCollision(p,new AABB(centre.x-.28,centre.y+.005,centre.z-.28,centre.x+.28,centre.y+1.52,centre.z+.28)))return false;
        var stand=new ArmorStand(w,centre.x,centre.y-10.5/16.-p.getMyRidingOffset(),centre.z);
        var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Marker",true);stand.readAdditionalSaveData(tag);
        stand.setInvisible(true);stand.setNoGravity(true);stand.setInvulnerable(true);stand.setSilent(true);
        stand.getPersistentData().putLong(SEAT,q.asLong());
        float yaw=state.getValue(Prop.FACE).toYRot();stand.setYRot(yaw);
        if(!w.addFreshEntity(stand))return false;
        release(p);
        if(!p.startRiding(stand,true)){stand.discard();return false;}
        p.connection.teleport(centre.x,centre.y-10.5/16.,centre.z,yaw,0);
        p.setYBodyRot(yaw);p.setYHeadRot(yaw);return true;
    }
    static boolean seat(Entity e){return e instanceof ArmorStand&&e.getPersistentData().contains(SEAT);}
    static void leave(ServerPlayer p){
        release(p);
        if(seat(p.getVehicle())){var s=p.getVehicle();p.stopRiding();s.discard();}
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent e){
        if(!e.getLevel().isClientSide()&&e.loadedFromDisk()&&seat(e.getEntity()))e.setCanceled(true);
    }
    @SubscribeEvent public static void dismount(EntityMountEvent e){
        if(e.isDismounting()&&e.getEntityMounting() instanceof ServerPlayer p&&seat(e.getEntityBeingMounted())){
            var q=BlockPos.of(e.getEntityBeingMounted().getPersistentData().getLong(SEAT));
            WorldBook.of(p.server).session(p).standFrom=q;
        }
    }
    @SubscribeEvent public static void tickSeat(LivingEvent.LivingTickEvent e){
        if(e.getEntity() instanceof ArmorStand s&&s.level() instanceof ServerLevel w&&seat(s)){
            var q=BlockPos.of(s.getPersistentData().getLong(SEAT));
            if(!com.gitst.bloodsky.campaign.Milestones.keepSeat(s.getFirstPassenger() instanceof ServerPlayer,s.getFirstPassenger()!=null&&s.getFirstPassenger().isAlive()&&!s.getFirstPassenger().isRemoved(),w.getBlockState(q).is(Content.block("white_chair")))){
                s.ejectPassengers();s.discard();
            }
        }
    }
    @SubscribeEvent public static void player(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        if(seat(p.getVehicle()))p.setYBodyRot(p.getVehicle().getYRot());
        var t=WorldBook.of(p.server).session(p);
        if(t.standFrom!=null){
            var q=t.standFrom;t.standFrom=null;
            if(p.isAlive()&&!p.isPassenger()&&q.closerToCenterThan(p.position(),4)){
                var state=p.level().getBlockState(q);
                var face=state.hasProperty(Prop.FACE)?state.getValue(Prop.FACE):p.getDirection();
                var dest=Passage.landing(p.serverLevel(),q.relative(face));
                if(dest!=null)p.connection.teleport(dest.getX()+.5,dest.getY(),dest.getZ()+.5,face.toYRot(),0);
            }
        }
        var speed=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null&&speed.hasModifier(SLOW)){
            if(!allowed(p)||p.getForcedPose()!=Pose.SWIMMING)release(p);
            else p.setSprinting(false);
        }
    }
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)leave(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)leave(p);}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)leave(p);}
}
