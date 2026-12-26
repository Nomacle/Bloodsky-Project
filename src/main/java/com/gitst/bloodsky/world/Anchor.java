package com.gitst.bloodsky.world;

import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.campaign.Legacy;
import com.gitst.bloodsky.network.Link;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Anchor extends Item implements ICurioItem {
    static final UUID HEALTH=UUID.fromString("a1ab4e8d-eb13-4cdf-9429-1787bc4f17cc");
    public Anchor(){super(new Properties().stacksTo(1).rarity(Rarity.EPIC));}
    @Override public boolean isFoil(ItemStack stack){return true;}
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> tips,TooltipFlag flag){
        for(int i=0;i<8;i++)tips.add(Component.translatable("anchor.bloodsky.tip"+i)
            .withStyle(i<2?net.minecraft.ChatFormatting.GRAY:net.minecraft.ChatFormatting.AQUA));
    }
    public static boolean equipped(ServerPlayer p){
        return CuriosApi.getCuriosInventory(p).map(inv->inv.isEquipped(Content.item("reality_anchor"))).orElse(false);
    }
    static long now(ServerPlayer p){return p.server.overworld().getGameTime();}
    static boolean insert(ServerPlayer p){
        if(!p.isAlive()||p.getInventory().getFreeSlot()<0)return false;
        var stack=new ItemStack(Content.item("reality_anchor"));
        if(!p.getInventory().add(stack)||!stack.isEmpty())return false;
        p.inventoryMenu.broadcastChanges();return true;
    }
    static void deliver(WorldBook d,ServerPlayer p){
        if(d.history(p).deliver(()->insert(p))){d.setDirty();Game.say(p,"anchorReceived");}
    }
    @SubscribeEvent public static void change(CurioChangeEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&(e.getFrom().getItem() instanceof Anchor||e.getTo().getItem() instanceof Anchor))
            refresh(WorldBook.of(p.server),p,true);
    }
    static void refresh(WorldBook d,ServerPlayer p,boolean force){
        var t=d.session(p);var h=d.history(p);long time=now(p);
        boolean on=equipped(p);var max=p.getAttribute(Attributes.MAX_HEALTH);
        if(max==null)return;
        int delta=Legacy.modifierChange(on,max.getModifier(HEALTH)!=null);
        if(delta>0)max.addTransientModifier(new AttributeModifier(HEALTH,"BloodSky vitality",10,AttributeModifier.Operation.ADDITION));
        if(delta<0){max.removeModifier(HEALTH);if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());}
        if(force||delta!=0||t.equipped!=on||on&&time>=t.syncAt){
            t.equipped=on;t.syncAt=time+200;
            Link.anchor(p,on,(int)Math.max(0,h.returnAt-time),(int)Math.max(0,h.rescueAt-time));
        }
    }
    private static boolean eligible(DamageSource source){
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)&&!source.is(DamageTypeTags.BYPASSES_EFFECTS);
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void damage(LivingHurtEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&equipped(p))
            e.setAmount(e.getAmount()*(float)Legacy.damage(true,eligible(e.getSource()),e.getSource().is(DamageTypeTags.IS_FALL)));
    }
    // Forge posts death after vanilla has tried the totem in either hand.
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!equipped(p))return;
        var d=WorldBook.of(p.server);
        if(!d.history(p).rescue(now(p),true,eligible(e.getSource()),p.isHolding(Items.TOTEM_OF_UNDYING)))return;
        e.setCanceled(true);p.setHealth(Math.min(10,p.getMaxHealth()));p.clearFire();p.fallDistance=0;
        d.setDirty();refresh(d,p,true);Game.say(p,"hope");
    }
    static void recall(ServerPlayer p){
        var d=WorldBook.of(p.server);var t=d.session(p);var h=d.history(p);long time=now(p);
        if(time<t.recallProbe)return;
        t.recallProbe=time+20;
        if(!p.isAlive()||p.isSpectator()||p.isPassenger()||p.isSleeping()||p.isChangingDimension()||
           t.travel>=0||t.returning>0||d.calendar.sealed||d.calendar.pending||d.rooms.containsKey(p.getUUID())||
           Dreams.inside(p)||Works.index(p.level())>=0||d.person(p).preview||!equipped(p)||time<h.returnAt)return;
        var w=p.server.getLevel(p.getRespawnDimension());var bed=p.getRespawnPosition();
        BlockPos q=null;
        if(bed==null){w=p.server.overworld();q=Passage.surface(w,w.getSharedSpawnPos());}
        else if(w!=null&&w.getWorldBorder().isWithinBounds(bed)&&!w.dimension().location().getNamespace().equals("bloodsky")){
            var pos=Player.findRespawnPositionAndUseSpawnBlock(w,bed,p.getRespawnAngle(),p.isRespawnForced(),true);
            if(pos.isPresent())q=BlockPos.containing(pos.get());
        }
        if(q==null||!Passage.safe(w,q)||!w.noCollision(p,new AABB(q.getX()+.2,q.getY(),q.getZ()+.2,q.getX()+.8,q.getY()+1.81,q.getZ()+.8))){
            Game.say(p,"unsafeRecall");return;
        }
        if(!h.recall(time,true,true))return;
        d.setDirty();p.stopUsingItem();p.closeContainer();
        Passage.jump(d,p,w,q,p.getRespawnAngle(),0);refresh(d,p,true);
    }
}
