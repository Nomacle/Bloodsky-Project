package com.gitst.bloodsky.entity;

import com.gitst.bloodsky.campaign.Blight;
import com.gitst.bloodsky.network.Link;
import com.gitst.bloodsky.world.WorldBook;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Independent visual and behavioural rolls. No modification of the vanilla entity registry. */
@Mod.EventBusSubscriber(modid="bloodsky")
public final class Altered {
    static final List<EntityType<?>> TYPES=List.of(EntityType.PIG,EntityType.COW,EntityType.SHEEP,EntityType.CHICKEN,
        EntityType.VILLAGER,EntityType.IRON_GOLEM,EntityType.ZOMBIE,EntityType.SKELETON,EntityType.ENDERMAN);
    static final String KEY="BloodSkyLiving",NEXT="BloodSkyNext",ERA="BloodSkyCampaign";
    static boolean eligible(Mob m){
        return !m.isBaby()&&!m.hasCustomName()&&!m.isLeashed()&&!m.isVehicle()&&!m.isPassenger()&&!m.isNoAi()
            &&!(m instanceof TamableAnimal a&&a.isTame())
            &&!(m instanceof net.minecraft.world.entity.animal.IronGolem g&&g.isPlayerCreated())
            &&!(m instanceof net.minecraft.world.entity.npc.Villager v&&v.isTrading())
            &&!(m instanceof net.minecraft.world.entity.animal.Animal a&&a.isInLove());
    }
    @SubscribeEvent public static void add(EntityJoinLevelEvent e){
        if(e.getEntity() instanceof Mob m&&e.getLevel() instanceof ServerLevel w){
            int type=TYPES.indexOf(m.getType());if(type<0)return;
            m.goalSelector.removeAllGoals(g->g instanceof Pause);
            if(w.dimension()==Level.OVERWORLD)m.goalSelector.addGoal(0,new Pause(m,type));
        }
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e){
        if(e.getTarget() instanceof Mob m&&e.getEntity() instanceof ServerPlayer p&&TYPES.contains(m.getType()))
            Link.mark(m,p,(m.getPersistentData().getInt(KEY)&1)!=0);
    }
    @SubscribeEvent public static void update(LivingEvent.LivingTickEvent e){
        if(!(e.getEntity() instanceof Mob m)||!(m.level() instanceof ServerLevel w)||!TYPES.contains(m.getType())||(m.tickCount+m.getId())%40!=0)return;
        var data=m.getPersistentData();var d=WorldBook.of(w.getServer());
        int last=data.getInt(KEY);
        boolean enabled=w.dimension()==Level.OVERWORLD&&d.story.phase>0&&!d.story.cured&&!d.calendar.sealed&&!d.calendar.pending&&eligible(m);
        int current=enabled?Blight.symptoms(d.calendar.day,m.getUUID().hashCode()^d.campaign.hashCode()):0;
        if(current!=0&&!d.campaign.equals(data.getString(ERA))){
            data.putString(ERA,d.campaign);data.putLong(NEXT,w.getGameTime()+80+m.getRandom().nextInt(720));
        }
        if(current!=last){
            if(current==0){data.remove(KEY);data.remove(ERA);data.remove(NEXT);}else data.putInt(KEY,current);
            Link.mark(m,null,(current&1)!=0);
        }
    }
    static final class Pause extends Goal {
        final Mob m;final int type;ServerPlayer p;int age,limit;boolean charge,struck;
        Vec3 centre;
        Pause(Mob m,int type){this.m=m;this.type=type;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
        int dayRange(int day){return day>=15?24:16;}
        public boolean canUse(){
            if((m.getPersistentData().getInt(KEY)&2)==0||!eligible(m)||m.getLastHurtByMob()!=null||m.level().getGameTime()<m.getPersistentData().getLong(NEXT))return false;
            var w=(ServerLevel)m.level();var d=WorldBook.of(w.getServer());
            if(d.story.cured||d.calendar.sealed||type==5&&d.calendar.day<15||m.getTarget()!=null&&type<6)return false;
            int range=type==8?36:dayRange(d.calendar.day);
            p=w.players().stream().filter(q->q.isAlive()&&!com.gitst.bloodsky.world.Anchor.equipped(q)&&!q.isCreative()&&!q.isSpectator()&&m.distanceToSqr(q)<range*range&&m.hasLineOfSight(q))
                .min(Comparator.comparingDouble(q->m.distanceToSqr(q))).orElse(null);
            return p!=null;
        }
        public void start(){
            age=0;limit=48+m.getRandom().nextInt(type==7?34:70);centre=m.position();struck=false;
            int day=WorldBook.of(p.server).calendar.day;
            int chance=com.gitst.bloodsky.campaign.Encounter.hostility(day);
            charge=(type<2||type==4||type==5)&&m.level().getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL&&m.getRandom().nextInt(100)<chance;
            if(charge)limit=140+day*4;
            m.getPersistentData().putLong(NEXT,m.level().getGameTime()+(charge?Math.max(360,1500-day*60):950)+m.getRandom().nextInt(700));
            m.getNavigation().stop();
            if(type==5&&charge)m.setTarget(p);
        }
        public boolean canContinueToUse(){
            return p!=null&&!com.gitst.bloodsky.world.Anchor.equipped(p)&&p.isAlive()&&!p.isCreative()&&(!charge||m.level().getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL)&&!p.isSpectator()&&p.level()==m.level()&&age<limit&&eligible(m)&&m.distanceToSqr(p)<(type==8?1600:784)
                &&(m.getPersistentData().getInt(KEY)&2)!=0&&!WorldBook.of(p.server).story.cured&&m.hurtTime==0;
        }
        public boolean requiresUpdateEveryTick(){return true;}
        public void tick(){
            age++;if(charge)m.getLookControl().setLookAt(p,18,12);
            if(type==2){
                double a=age*.084;
                if(age%8==1)m.getNavigation().moveTo(centre.x+Math.sin(a)*2,centre.y,centre.z+Math.cos(a)*2,.76);
                m.getLookControl().setLookAt(centre.x,m.getEyeY()+9,centre.z,10,8);return;
            }
            if(type==3&&age%18==1){m.setYRot(m.getYRot()+83);m.setYBodyRot(m.getYRot());}
            if(charge&&age>12&&!p.isCreative()){
                if(age%10==3)m.getNavigation().moveTo(p,1.31);
                if(!struck&&m.distanceToSqr(p)<3.8&&m.hasLineOfSight(p)){struck=true;m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);p.hurt(m.damageSources().mobAttack(m),type==5?4f:2f);limit=age;}
            }else if(type==1&&m.distanceToSqr(p)>12){if(age%14==1)m.getNavigation().moveTo(p,.66);}
            else m.getNavigation().stop();
        }
        public void stop(){
            m.getNavigation().stop();if(type==5&&charge&&m.getTarget()==p)m.setTarget(null);
            p=null;centre=null;
        }
    }
}
