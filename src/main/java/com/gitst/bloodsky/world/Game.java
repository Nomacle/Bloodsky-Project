package com.gitst.bloodsky.world;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.block.Prop;
import com.gitst.bloodsky.campaign.*;
import com.gitst.bloodsky.entity.Actor;
import com.gitst.bloodsky.event.Director;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import static com.gitst.bloodsky.Content.*;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Game {
    public static final String[] LOOT={"false_compass","broken_clock","old_key","recorder","camera","cassette_tape","anchor","cassette_tape","disc_meadow","disc_archive","disc_home","last_memory","glitch","cassette_tape","recorder","blank_sign"};
    public static void say(ServerPlayer p,String message){p.displayClientMessage(Component.translatable("ui.bloodsky."+message),true);}
    public static boolean has(ServerPlayer p,String n){return p.getInventory().contains(new ItemStack(item(n)))||p.getInventory().hasAnyOf(Set.of(item(n)));}
    static void restore(ServerPlayer p,String n){
        if(!has(p,n)&&!p.getInventory().add(new ItemStack(item(n))))say(p,"full");
        if(n.equals("bloodsky_book")&&has(p,n))Honors.grant(p,"root",false);
    }
    public static void give(WorldBook d,ServerPlayer p,int slot){
        var v=d.person(p);
        if((v.claimed&(1<<slot))!=0)return;
        var stack=new ItemStack(item(LOOT[slot]));
        if(slot==5||slot==7||slot==13)stack.getOrCreateTag().putInt("Tape",slot==5?1:slot==7?2:0);
        if(!v.award(slot,p.getInventory().add(stack)))say(p,"full");
        d.setDirty();
    }
    public static void sign(WorldBook d,ServerPlayer p){
        if(d.story.signed||d.person(p).preview||Works.index(p.level())!=2)return;
        if(!has(p,"blank_sign"))restore(p,"blank_sign");
        if(has(p,"blank_sign"))d.person(p).claimed|=1<<15;
        d.setDirty();
    }
    static void recover(WorldBook d,ServerPlayer p){
        restore(p,"bloodsky_book");var v=d.person(p);
        for(int i=0;i<d.story.count();i++)restore(p,Story.STONES[i]);
        for(int i=0;i<15;i++)if((v.pending&(1<<i))!=0)give(d,p,i);
        for(int i=0;i<5;i++)if((v.pending&(1<<(16+i)))!=0){
            ItemStack f=new ItemStack(item("memory_fragment"));f.getOrCreateTag().putInt("Scene",i);
            if(p.getInventory().add(f)){v.pending&=~(1<<(16+i));Honors.grant(p,"memory_fragment",false);}
        }
        if((v.claimed&4)!=0)restore(p,"old_key");
        if((v.claimed&32768)!=0&&!d.story.signed)restore(p,"blank_sign");
    }
    @SubscribeEvent public static void load(net.minecraftforge.event.level.LevelEvent.Load e){
        if(e.getLevel() instanceof ServerLevel w&&w.dimension()==Level.OVERWORLD)WorldBook.in(w);
    }
    @SubscribeEvent public static void reloaded(net.minecraftforge.event.OnDatapackSyncEvent e){
        if(e.getPlayer()!=null)return;
        // PlayerAdvancements has rebuilt its objects. Reapply only recorded facts to the new tree.
        for(var p:e.getPlayerList().getPlayers())Honors.repair(WorldBook.of(p.server),p,false);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            var d=WorldBook.of(p.server);var v=d.person(p);
            if(d.leader.isEmpty()){d.leader=p.getStringUUID();var spawn=p.server.overworld().getSharedSpawnPos();d.sx=spawn.getX();d.sz=spawn.getZ();}
            reconcile(d,p);Dreams.returnItems(p);Honors.repair(d,p,false);Anchor.deliver(d,p);
            if(d.calendar.sealed){d.session(p).grace=40;d.cue(p,d.collapse.active()?"collapse":"checkSeal");return;}
            if(Dreams.inside(p)||v.oldMode>=0){d.session(p).awake=-1;v.dreamTicks=12100;}
            if(d.calendar.pending){restore(p,"bloodsky_book");d.cue(p,"legacy");return;}
            if(d.story.phase>0){restore(p,"bloodsky_book");Honors.days(d,p);Honors.stones(d,p);if(d.story.cured&&v.route>=0)Passage.back(d,p);if(d.story.phase>=3&&!v.intro){v.intro=true;v.page=3;}}
            d.cue(p,d.story.phase==0?"offer":v.intro?"summary":"intro");d.setDirty();
        }
    }
    static void reconcile(WorldBook d,ServerPlayer p){
        var v=d.person(p);int i=Works.index(p.level());
        v.route=i==4&&p.getX()>256?5:i;if(!Dreams.inside(p))v.nightmare=-1;if(i<0&&!Dreams.inside(p))v.preview=false;
        boolean testing=d.session(p).testHonors&&p.hasPermissions(2);
        Director.stop(d,p,"transition",false);d.sessions.remove(p.getUUID());
        if(testing)d.session(p).testHonors=true;
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            var d=WorldBook.of(p.server);reconcile(d,p);d.cue(p,"dimension");
        }
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            var d=WorldBook.of(p.server);reconcile(d,p);if(d.story.phase>0)recover(d,p);d.cue(p,"dimension");
        }
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            var d=WorldBook.of(p.server);Director.stop(d,p,"logout",false);Dreams.cancel(d,p);d.sessions.remove(p.getUUID());d.checking.remove(p.getUUID());if(!Dreams.inside(p))d.person(p).cancel(d.story.now);d.setDirty();
        }
    }
    @SubscribeEvent public static void drops(LivingDropsEvent e){
        if(e.getEntity() instanceof ServerPlayer)e.getDrops().removeIf(it->{
            String k=key(it.getItem());return k.equals("bloodsky_book")||Arrays.asList(Story.STONES).contains(k)||k.equals("blank_sign");
        });
    }
    static String key(ItemStack s){
        var id=ForgeRegistries.ITEMS.getKey(s.getItem());
        return id!=null&&id.getNamespace().equals("bloodsky")?id.getPath():"";
    }
    public static void scene(WorldBook d,ServerPlayer p,String cue){
        for(var q:p.server.getPlayerList().getPlayers()){
            Director.record(d,q,com.gitst.bloodsky.campaign.EventDirector.CHAPTER,cue,q.blockPosition(),true);
            d.session(q).dream=-1;
        }
        for(var v:d.story.players.values())if(v.oldMode<0)v.cancel(d.story.now);
        d.sync(p.server,cue);
    }
    static void purify(WorldBook d,ServerPlayer player){
        var server=player.server;
        var online=List.copyOf(server.getPlayerList().getPlayers());
        // Record every entitlement before changing dimensions or dispatching notifications.
        for(var q:online)d.history(q).purify();
        settle(d,server);
        for(var q:online){
            var h=d.history(q);
            h.revoked.remove("ritual");
            Honors.change(q,"ritual",true);
            q.getAdvancements().flushDirty(q);
            Anchor.deliver(d,q);
            if(h.pending())say(q,"anchorPending");
        }
        d.setDirty();
    }
    static void settle(WorldBook d,net.minecraft.server.MinecraftServer server){
        Works.release(d,server.overworld());
        if(d.job!=null&&d.job.ticket!=null){
            var w=Works.level(server,d.job.id-5);
            if(w!=null)w.getChunkSource().removeRegionTicket(TicketType.PORTAL,new ChunkPos(d.job.ticket),0,d.job.ticket);
        }
        d.job=null;d.paused.clear();d.audit.clear();d.scars.fresh.clear();
        d.calendar.restoration=100;d.prepared=d.previews=0;d.imitateAt=-1;d.setDirty();
        for(var q:List.copyOf(server.getPlayerList().getPlayers())){
            Director.stop(d,q,"resolved",false);
            Dreams.cancel(d,q);
            if(Dreams.inside(q))Dreams.wake(d,q);
            if(Works.index(q.level())>=0){q.stopRiding();Passage.back(d,q);}
            var t=d.session(q);t.visual=t.travel=t.preview=t.dream=t.awake=-1;t.returning=0;
        }
        portalDoors(server.overworld(),d);
    }
    public static void request(ServerPlayer p,int a,int n){
        var d=WorldBook.of(p.server);var t=d.session(p);var s=d.story;var v=d.person(p);
        if(a==18){Anchor.recall(p);return;}
        if(a==17){if(!d.calendar.sealed)Posture.toggle(p,d);return;}
        if(a==16){Finale.reset(d,p);return;}
        if(d.calendar.sealed)return;
        if(Dreams.inside(p)||d.rooms.containsKey(p.getUUID())){if(a==9||a==5)Dreams.wake(d,p);return;}
        if(d.calendar.pending){
            if(a==15&&d.leader(p)){d.calendar.start(s.now,p.server.overworld().getDayTime());d.sync(p.server,"restored");}
            else if(a==0)d.cue(p,"legacy");return;
        }
        long tick=p.server.getTickCount();
        // A client seeing PASS on the block may also send use-item for the same click.
        if(a==0&&tick<t.coreUseUntil)return;
        if(tick==t.lastPacket&&a!=2&&a!=9)return;
        t.lastPacket=tick;
        if(a==1&&s.phase==0){s.advance(1);for(var q:p.server.getPlayerList().getPlayers())restore(q,"bloodsky_book");d.sync(p.server,"intro");return;}
        if(v.preview&&a==5){Passage.back(d,p);return;}
        if(v.preview&&a!=0&&a!=10)return;
        if(s.phase==0){if(v.preview)Passage.back(d,p);else d.cue(p,"offer");return;}
        switch(a){
            case 0 -> {com.gitst.bloodsky.network.Link.move(p,5,46);t.screenUntil=s.now+160;d.cue(p,"open");return;}
            case 2 -> {v.intro=true;v.page=3;}
            case 3 -> {v.raised=true;v.intro=true;if(s.phase==1){s.advance(2);d.sync(p.server,"sync");}}
            case 4 -> recover(d,p);
            case 5 -> {if(Works.index(p.level())>=0){t.returning=100;t.start=p.position();say(p,"stand");}}
            case 6 -> {if(d.leader(p)&&s.cured&&s.ending==0&&n>=1&&n<=4){t.choice=n;t.choiceUntil=s.now+1200;d.send(p,"confirm",n,p.blockPosition());return;}}
            case 7 -> {
                if(t.choice==n&&t.choiceUntil>s.now&&s.choose(n,d.leader(p))){
                    for(var q:p.server.getPlayerList().getPlayers())Honors.finalChoice(d,q,n);
                    t.choice=0;scene(d,p,"ending");
                    if(n==1||n==4)for(var q:List.copyOf(p.server.getPlayerList().getPlayers()))Passage.back(d,q);
                    return;
                }
            }
            case 8 -> {if(s.epilogue(p.server.overworld().getDayTime()/24000)){Honors.grant(p,"origin",false);scene(d,p,"secret");return;}}
            case 9 -> {t.dream=-1;v.cancel(s.now);d.cue(p,"dream_wake");return;}
            case 10 -> {if(n>=3&&n<=8||n==13||n>=16&&n<=39)v.page=n;t.screenUntil=n==63?0:s.now+160;}
            case 11 -> {if(t.event>=0&&s.now<t.sceneEnd){v.habit(s.now/24000,0);Director.stop(d,p,"examined",false);}}
            case 12 -> {return;}
            case 14 -> {
                if(n==1&&s.cured&&s.ending>0&&d.leader(p)&&p.level()==p.server.overworld()){
                    Finale.restart(d,p.server);return;
                }
                say(p,"nearCore");
            }
            case 13 -> {if(s.phase==9&&p.level().dimension()==Level.OVERWORLD&&p.getMainHandItem().is(item("bloodsky_book"))){
                BlockPos core=d.center(0).offset(0,1,-2);
                if(d.ready(0)&&p.distanceToSqr(core.getCenter())<=36&&"core".equals(Works.action(d,p.serverLevel(),core,0))&&s.ritual()){
                    purify(d,p);
                    com.gitst.bloodsky.network.Link.move(p,8,82);scene(d,p,"resolved");return;}
            }
                say(p,s.count()<5?"missingstone":!p.getMainHandItem().is(item("bloodsky_book"))?"hold":"nearCore");
            }
        }
        d.setDirty();d.cue(p,"sync");
    }
    @SubscribeEvent public static void use(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator())return;
        var d=WorldBook.of(p.server);var s=d.story;var v=d.person(p);
        BlockPos q=e.getPos();var w=p.serverLevel();int id=Works.site(d,w,q);
        if(e.getHand()==InteractionHand.MAIN_HAND&&Director.answer(d,p,q)){
            e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);return;
        }
        if(w.getBlockState(q).is(Blocks.JUKEBOX)){
            if(key(e.getItemStack()).startsWith("disc_")&&p.distanceToSqr(q.getCenter())<=36&&
                w.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.JukeboxBlockEntity box&&box.getFirstItem().isEmpty()){
                var disc=e.getItemStack();
                if(!box.canPlaceItem(0,disc))return;
                box.setFirstItem(disc.copyWithCount(1));
                if(!box.getFirstItem().is(disc.getItem()))return;
                if(!box.isRecordPlaying())box.startPlaying();
                p.awardStat(net.minecraft.stats.Stats.PLAY_RECORD);
                if(!p.getAbilities().instabuild)disc.shrink(1);
                w.gameEvent(p,net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE,q);
                e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if(p.isCreative()&&e.getItemStack().getItem() instanceof SpawnEggItem)return;
        if(!s.cured&&p.isCreative()&&w.dimension()==Level.OVERWORLD&&e.getHand()==InteractionHand.MAIN_HAND&&p.distanceToSqr(q.getCenter())<=16){
            for(int i=0;i<5;i++)if(w.getBlockState(q).is(block(Plan.gateName(i)))&&(id<0||!"enter".equals(Works.action(d,w,q,id)))){
                e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
                door(w,d,q,!w.getBlockState(q).getValue(Prop.OPEN));
                if(!p.isShiftKeyDown())Passage.preview(d,p,i);return;
            }
        }
        String a=Works.action(d,w,q,id);
        if(a==null){
            if(w.getBlockState(q).is(block("white_chair"))&&e.getHand()==InteractionHand.MAIN_HAND&&!p.isShiftKeyDown()){
                Posture.sit(p,q);e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);return;
            }
            if((p.isCreative()||Works.index(w)>=0)&&e.getHand()==InteractionHand.MAIN_HAND&&p.distanceToSqr(q.getCenter())<=36&&
                w.getBlockState(q).getBlock() instanceof Prop prop&&Set.of("old_phone","wall_clock","music_box","school_desk","white_chair","empty_frame").contains(prop.kind)){
                door(w,d,q,!w.getBlockState(q).getValue(Prop.OPEN));
                d.send(p,switch(prop.kind){case "old_phone"->"answered";case "wall_clock"->"clock_tick";case "music_box"->"music_box";case "white_chair"->"chair_slide";default->"drawer";},0,q);
                e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if(p.distanceToSqr(q.getCenter())>36)return;
        if(e.getHand()!=InteractionHand.MAIN_HAND){e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);return;}
        if(a.startsWith("loot")||a.equals("chest")){
            if(w.getBlockEntity(q) instanceof net.minecraft.world.MenuProvider inventory)p.openMenu(inventory);
        }
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        var hand=p.getMainHandItem();int i=id-5;
        if(a!=null&&p.distanceToSqr(q.getCenter())<=25)w.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,q.getX()+.5,q.getY()+.8,q.getZ()+.5,4,.16,.1,.16,.01);
        if(a.equals("enter")||a.equals("end")||a.equals("back")){
            if(p.distanceToSqr(q.getCenter())>16)return;
            if(a.equals("back")){if(v.preview||s.now>=v.waitUntil)Passage.back(d,p);else say(p,"wait");}
            else if(a.equals("enter")&&!s.cured){
                if(s.open(id)){
                    for(var cell:d.plan(id).actions.entrySet())if(cell.getValue().equals("enter")){
                        var pos=Works.at(d.center(id),cell.getKey());
                        if(w.hasChunkAt(pos))door(w,d,pos,true);
                    }
                }
                if((d.prepared&(1<<id))!=0&&p.isCreative()&&p.hasPermissions(2))Passage.preview(d,p,id);
                else Passage.enter(d,p,id);
            }
            else if(!s.cured)say(p,"locked");
            return;
        }
        s=d.puzzle(p);
        if(a.equals("core")){
            d.session(p).coreUseUntil=p.server.getTickCount()+6;
            if(hand.is(item("blood"))&&s.count()<5){hand.shrink(1);d.send(p,"highlight",30,q);}
            else if(!hand.is(item("bloodsky_book")))say(p,"hold");
            else d.cue(p,s.cured?"choice":"core");
            return;
        }
        if(a.startsWith("loot")){
            int slot=Integer.parseInt(a.substring(4));
            if(v.preview){if(slot==2)s.sampleKey=true;d.cue(p,"drawer");return;}
            give(d,p,slot);
            d.cue(p,"drawer");
            if(slot==0&&s.phase>=4)give(d,p,12);
            if(slot==3)give(d,p,13);
            if(slot==5&&!(has(p,"recorder")||(v.claimed&8)!=0))give(d,p,14);
            return;
        }
        if(i<0||i>4||!s.open(i))return;
        if(a.equals("memory")){
            com.gitst.bloodsky.network.Link.move(p,9,16);
            if(v.preview){d.send(p,"picture",i,q);return;}
            if(s.remember(i)){
                ItemStack f=new ItemStack(item("memory_fragment"));f.getOrCreateTag().putInt("Scene",i);
                if(!p.getInventory().add(f)){v.pending|=1<<(16+i);say(p,"full");}
                if((v.pending&(1<<(16+i)))==0)Honors.grant(p,"memory_fragment",false);
                d.sync(p.server,"memory_found");
            }
            d.send(p,"picture",i,q);return;
        }
        boolean reward=false;
        switch(a){
            case "phone" -> {
                if(s.answer()){
                    com.gitst.bloodsky.network.Link.move(p,4,46);
                    if(!v.preview)open(w,q);
                    for(var other:w.players())if(d.puzzle(other)==s)d.send(other,"answered",0,q);
                }else say(p,s.ready(0)?"clock":"pause");
            }
            case "clock" -> {if(s.phone<0)say(p,"phone");else {reward=true;d.cue(p,"clock_tick");}}
            case "sign" -> {
                if(v.preview){s.sampleSign=true;say(p,"plate");d.cue(p,"page_turn");break;}
                var village=new BlockPos(40,97,1);
                boolean known=(v.claimed&32768)!=0||s.signed;
                if(!known&&(!w.hasChunkAt(village)||!w.getEntitiesOfClass(Actor.class,new net.minecraft.world.phys.AABB(village).inflate(18),x->x.kind==3).isEmpty())){
                    say(p,"villager");d.cue(p,"page_turn");
                }else{sign(d,p);d.cue(p,"page_turn");say(p,s.signed?"nullsky":"plate");}
            }
            case "socket" -> {
                if(!s.signed&&(v.preview?s.sampleSign:hand.is(item("blank_sign"))&&(v.claimed&32768)!=0)){
                    s.signed=true;if(v.preview)d.cue(p,"core_align");else {open(w,q);hand.shrink(1);d.sync(p.server,"core_align");}say(p,"nullsky");
                }else say(p,s.signed?"nullsky":"plate");
            }
            case "chest" -> {if(!s.signed)say(p,"plate");else {reward=true;d.cue(p,"drawer");}}
            case "key" -> {
                if(v.preview?s.sampleKey:hand.is(item("old_key"))&&(v.claimed&4)!=0){p.teleportTo(p.getX()<-3?-1.5:-5.5,97,9.5);d.cue(p,"door_creak");}
                else say(p,"key");
            }
            case "box" -> {d.cue(p,"music_box");if(s.ready(3)){reward=true;if(!v.preview)open(w,q);}else say(p,"listen");}
            case "book" -> {if(!s.closed){s.closed=true;if(v.preview)d.cue(p,"question");else{open(w,d.center(id).offset(2,1,0));d.sync(p.server,"question");}}else say(p,"question");}
            case "chair" -> {if(!Posture.sit(p,q))return;if(!s.closed)say(p,"readfirst");else {reward=true;d.cue(p,"chair_slide");}}
            default -> {
                if(a.startsWith("desk")){
                    reward=Integer.parseInt(a.substring(4))==s.desk;
                    if(reward){if(!v.preview)open(w,q);d.cue(p,"drawer");}else{say(p,"buzz");d.cue(p,"desk_hum");}
                }
            }
        }
        if(reward){
            if(s.collect(i,p.distanceToSqr(q.getCenter()))){
                if(v.preview){d.cue(p,"rehearsed");say(p,"rehearsed");}else {restore(p,Story.STONES[i]);for(var member:p.server.getPlayerList().getPlayers())Honors.stones(d,member);com.gitst.bloodsky.network.Link.move(p,6,44);scene(d,p,"stone_take");}
            }else say(p,s.count()>i?"done":"wait");
        }
        if(v.preview)sample(d,p);
        d.setDirty();
    }
    static void sample(WorldBook d,ServerPlayer p){
        int i=Works.index(p.level());if(!d.person(p).preview||i<0||!d.ready(5+i))return;
        var s=d.puzzle(p);
        for(var e:d.plan(5+i).actions.entrySet()){
            var q=Works.at(d.center(5+i),e.getKey());
            if(!p.serverLevel().hasChunkAt(q)||!q.closerThan(p.blockPosition(),80))continue;
            var b=p.level().getBlockState(q);
            if(!b.hasProperty(Prop.OPEN)||e.getValue().equals("back"))continue;
            boolean active=switch(e.getValue()){
                case "phone"->s.phone>=0;case "clock"->s.ready(0);case "socket"->s.signed;
                case "chair"->s.closed;case "box"->s.count()>3;
                default->s.count()>1&&e.getValue().equals("desk"+s.desk);
            };
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(q,b.setValue(Prop.OPEN,active)));
        }
    }
    static void refresh(WorldBook d,net.minecraft.server.MinecraftServer server){
        var s=d.story;
        for(int i=0;i<5;i++){
            if(!d.ready(i+5))continue;var w=Works.level(server,i);if(w==null||w.players().isEmpty())continue;
            for(var e:d.plan(i+5).actions.entrySet()){
                var q=Works.at(d.center(i+5),e.getKey());
                if(!w.hasChunkAt(q))continue;
                boolean active=switch(e.getValue()){
                    case "phone"->s.phone>=0;case "clock"->s.ready(0);case "socket"->s.signed;
                    case "chair"->s.closed;case "box"->s.count()>3;
                    default->s.count()>1&&e.getValue().equals("desk"+s.desk);
                };
                var state=w.getBlockState(q);
                if(!e.getValue().equals("back")&&state.hasProperty(Prop.OPEN)&&state.getValue(Prop.OPEN)!=active)w.setBlock(q,state.setValue(Prop.OPEN,active),2);
            }
        }
    }
    static void door(ServerLevel w,WorldBook d,BlockPos q,boolean show){
        var b=w.getBlockState(q);
        if(!b.hasProperty(Prop.OPEN))return;
        if(!b.is(block("glitch_portal"))&&b.getBlock() instanceof Prop prop&&!prop.kind.endsWith("_gate")){w.setBlock(q,b.setValue(Prop.OPEN,show),2);return;}
        if(show)d.doors.put(q.asLong(),w.getGameTime()+100);else d.doors.remove(q.asLong());
        if(b.getValue(Prop.OPEN)!=show){
            w.setBlock(q,b.setValue(Prop.OPEN,show),2);
            if(show&&d.doors.size()==1)w.playSound(null,q,sounds.get("portal_open").get(),net.minecraft.sounds.SoundSource.BLOCKS,.33f,1);
        }
    }
    static void portalDoors(ServerLevel w,WorldBook d){
        d.doors.entrySet().removeIf(entry->{
            if(w.getGameTime()<entry.getValue())return false;
            BlockPos q=BlockPos.of(entry.getKey());
            if(w.hasChunkAt(q)){
                var b=w.getBlockState(q);if(b.hasProperty(Prop.OPEN)&&b.getBlock() instanceof Prop prop&&prop.kind.endsWith("_gate"))
                    w.setBlock(q,b.setValue(Prop.OPEN,false),2);
            }
            return true;
        });
        for(int i=0;i<5;i++){
            if(!d.ready(i)||!w.hasChunkAt(d.center(i)))continue;
            boolean near=false;
            for(var p:w.players())if(p.blockPosition().closerThan(d.center(i).offset(i==0?-3:0,2,2),5)){near=true;break;}
            for(var entry:d.plan(i).actions.entrySet()){
                String action=entry.getValue();if(!action.equals("enter")&&!action.equals("end"))continue;
                var q=Works.at(d.center(i),entry.getKey());
                if(!w.hasChunkAt(q))continue;
                var b=w.getBlockState(q);
                boolean visible=!d.story.cured&&!action.equals("end")&&(d.story.open(i)||(d.prepared&(1<<i))!=0)&&(near||d.doors.containsKey(q.asLong()));
                if(b.hasProperty(Prop.OPEN)&&b.getValue(Prop.OPEN)!=visible)w.setBlock(q,b.setValue(Prop.OPEN,visible),2);
            }
        }
    }
    static void open(ServerLevel w,BlockPos q){
        var b=w.getBlockState(q);if(b.hasProperty(Prop.OPEN))w.setBlock(q,b.setValue(Prop.OPEN,true),2);
    }
    @SubscribeEvent public static void air(PlayerInteractEvent.RightClickItem e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var d=WorldBook.of(p.server);var v=d.person(p);var t=d.session(p);
        var hand=e.getItemStack();String n=key(hand);
        if(n.endsWith("_stone")&&java.util.Arrays.asList(Story.STONES).contains(n)){
            com.gitst.bloodsky.network.Link.move(p,6,42);d.cue(p,"inspectStone");e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);return;
        }
        switch(n){
            case "bloodsky_book" -> request(p,0,0);
            case "dream_key" -> {if(e.getHand()==InteractionHand.MAIN_HAND)Dreams.keyed(d,p);}
            case "oneiric_petal" -> {
                if((v.insights&16)==0&&has(p,"bloodsky_book")){
                    v.insights|=16;hand.shrink(1);d.setDirty();d.cue(p,"sleepNotes");
                }else say(p,"pressed");
            }
            case "stopped_watch" -> p.displayClientMessage(Component.translatable("ui.bloodsky.deadline",d.calendar.left()/1200,d.calendar.left()/20%60),true);
            case "forgotten_photo" -> {v.insights|=32;d.setDirty();d.cue(p,"sleepNotes");}
            case "broken_clock" -> say(p,Set.of(4,15,17,22,25,26,28).contains(t.event)?"time":"calm");
            case "false_compass" -> d.cue(p,"doors");
            case "camera" -> {if(!p.getCooldowns().isOnCooldown(hand.getItem())){p.getCooldowns().addCooldown(hand.getItem(),400);d.send(p,"highlight",5,p.blockPosition());}}
            case "recorder" -> {
                ItemStack other=p.getItemInHand(e.getHand()==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
                if(other.is(item("cassette_tape"))){int tape=Math.floorMod(other.getOrCreateTag().getInt("Tape"),3);hand.getOrCreateTag().putInt("Tape",tape);}
                if(hand.hasTag())d.send(p,"tape",Math.floorMod(hand.getTag().getInt("Tape"),3),p.blockPosition());
            }
            case "last_memory","memory_fragment" -> {
                if(hand.hasTag()&&hand.getTag().getBoolean("Dream")){v.insights|=1;d.setDirty();d.cue(p,"sleepNotes");}
                else d.send(p,"picture",n.equals("last_memory")?4:Math.floorMod(hand.getOrCreateTag().getInt("Scene"),5),p.blockPosition());
            }
            case "white_flower" -> {if(t.dream>=0)request(p,9,0);else return;}
            default -> {return;}
        }
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
    }
    @SubscribeEvent public static void ate(LivingEntityUseItemEvent.Finish e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getItem().is(item("glitch")))WorldBook.of(p.server).send(p,"highlight",20,p.blockPosition());
    }
    static boolean protectedCell(WorldBook d,ServerLevel w,BlockPos q){
        int id=Works.site(d,w,q);
        if(id<0)return false;
        if(id>=5){
            if(!d.ready(id))return false;
            var local=Works.local(d.center(id),q);
            if(Works.essential(d.plan(id),local,id))return true;
            return local.y()>0&&local.y()<=2&&Math.abs(local.x())<=1&&Math.abs(local.z()-Plan.START[id-5])<=4;
        }
        var local=Works.local(d.center(id),q);
        return d.plan(id).cells.containsKey(local)||d.plan(id).cells.containsKey(new Plan.P(local.x(),local.y()-1,local.z()))||d.plan(id).cells.containsKey(new Plan.P(local.x(),local.y()-2,local.z()));
    }
    @SubscribeEvent public static void explode(ExplosionEvent.Detonate e){
        if(e.getLevel() instanceof ServerLevel w){
            var d=WorldBook.of(w.getServer());e.getAffectedBlocks().removeIf(q->protectedCell(d,w,q));
        }
    }
    @SubscribeEvent public static void mine(BlockEvent.BreakEvent e){
        if(!(e.getPlayer() instanceof ServerPlayer p))return;
        var d=WorldBook.of(p.server);
        if(protectedCell(d,p.serverLevel(),e.getPos())){
            if(Works.index(p.level())==0&&Set.of(block("white_flower"),block("blood_plate"),block("steak_block")).contains(e.getState().getBlock()))d.harvested.add(e.getPos().asLong());
            else e.setCanceled(true);
        }else if(d.thanks!=0&&d.thanks==e.getPos().asLong()&&p.level().dimension()==Level.OVERWORLD&&e.getState().is(block("white_flower"))){
            var flower=new ItemStack(item("white_flower")).setHoverName(Component.translatable("ui.bloodsky.thanks"));
            e.setCanceled(true);p.serverLevel().removeBlock(e.getPos(),false);Block.popResource(p.serverLevel(),e.getPos(),flower);d.thanks=0;d.setDirty();
        }else habit(d,p,2);
    }
    public static void habit(WorldBook d,ServerPlayer p,int n){
        if(d.story.phase==0||d.person(p).preview)return;
        var v=d.person(p);v.habit(d.story.now/24000,n);d.story.highest=Math.max(d.story.highest,v.familiarity);
        d.session(p).action=d.story.now;d.setDirty();
    }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var d=WorldBook.of(p.server);
        if(protectedCell(d,p.serverLevel(),e.getPos())){e.setCanceled(true);return;}
        if(p.level().dimension()!=Level.OVERWORLD)return;
        d.scars.fresh.remove(new net.minecraft.world.level.ChunkPos(e.getPos()));
        habit(d,p,1);var id=ForgeRegistries.BLOCKS.getKey(e.getPlacedBlock().getBlock());
        if(id!=null&&id.getNamespace().equals("minecraft")&&Set.of("oak_planks","birch_planks","bricks","stone","cobblestone","dirt","spruce_planks","oak_log","white_wool").contains(id.getPath())){
            var v=d.person(p);v.decor=id.getPath();
            if(d.story.phase>0&&d.story.phase<4&&v.base!=0){
                BlockPos local=e.getPos().subtract(BlockPos.of(v.base));
                int x=local.getX(),y=local.getY()+1;
                if(Math.abs(x)<=4&&y>=1&&y<=4&&Math.abs(local.getZ())<=6)
                    d.facades.computeIfAbsent(p.getStringUUID(),k->new HashMap<>()).put(x+","+y,v.decor);
            }
        }
    }
    static boolean flower(ServerLevel w,WorldBook d,boolean thanks){
        var o=w.getSharedSpawnPos();
        for(var v:d.story.players.values())if(v.base!=0){o=BlockPos.of(v.base);break;}
        if(!w.hasChunkAt(o))o=w.getSharedSpawnPos();
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            BlockPos q=o.offset(x,0,z);
            if(!Passage.safe(w,q))q=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            if(Passage.safe(w,q)){w.setBlock(q,block("white_flower").defaultBlockState(),3);if(thanks){d.thanks=q.asLong();d.sync(w.getServer(),"thanks");}return true;}
        }
        return false;
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var server=e.getServer();var list=server.getPlayerList().getPlayers();if(list.isEmpty())return;
        var d=WorldBook.of(server);var s=d.story;var w=server.overworld();
        for(var p:list){
            if(server.getTickCount()%20==0)Anchor.deliver(d,p);
            if(server.getTickCount()%10==0||p.tickCount<=2)Anchor.refresh(d,p,p.tickCount<=2);
        }
        Dreams.prepare(server,d);
        if(s.phase>0&&!s.cured&&!d.calendar.sealed&&d.calendar.advance(s.now,w.getDayTime())){
            for(var q:list)Honors.days(d,q);
            if(d.calendar.sealed)d.eject=true;else d.sync(server,"dawn");
        }
        if(d.calendar.sealed){
            if(d.eject||d.collapse.age<0){
                for(var p:list)Director.record(d,p,com.gitst.bloodsky.campaign.EventDirector.FINALE,"seal",p.blockPosition(),true);
                Finale.seal(d,server);
            }
            if(Finale.film(d,server))return;
            for(var p:List.copyOf(list))Finale.tick(d,p);
            return;
        }

        d.scars.tick(w,d);
        if(d.calendar.pending)return;
        boolean change=s.tick(w.getDayTime()%24000);
        long sun=w.getDayTime()%24000;
        if(s.phase==2&&(d.ready(0)&&d.calendar.day>=2||d.calendar.day>=4||d.calendar.day==3&&sun>=11500&&sun<=13200)){s.advance(3);change=true;}
        if(change){
            scene(d,list.get(0),s.phase==3?"stairs":"reveal");
            if(s.phase==3)for(var p:list)if(p.level()==w)Actor.near(p,0,d.center(0).getCenter());
        }
        if(s.phase==0&&d.checking.isEmpty()&&d.prepared==0&&d.previews==0&&d.rooms.isEmpty()&&list.stream().noneMatch(p->Dreams.inside(p)||p.isCreative()))return;
        if(s.phase>0&&!s.cured&&!d.calendar.pending)d.skyline.tick(w,d);
        if(s.phase>0&&!s.cured&&s.now%200==0)for(var q:list)d.cue(q,"sync");
        if(!s.cured||d.job!=null||!d.checking.isEmpty()||d.previews!=0)Works.tick(server,d);
        Diagnostics.check(server,d);
        if(!s.cured&&s.line.update(s.now)&&s.line.phase==Telephone.Phase.ENDED)d.sync(server,"sync");
        if(d.imitateAt>=0&&s.now>=d.imitateAt&&w.hasChunkAt(d.center(0))){
            var q=d.center(0).offset(4,1,-1);
            if(w.isEmptyBlock(q))w.setBlock(q,Works.state(d.palette),2);
            d.imitateAt=-1;d.setDirty();
        }
        if(server.getTickCount()%(s.cured?100:20)==0&&(s.phase>0||d.prepared!=0||!d.doors.isEmpty()))portalDoors(w,d);
        if(server.getTickCount()%20==0&&s.phase>0){
            if(!s.cured)refresh(d,server);
            d.setDirty();
            if(s.flowerAt>=0&&s.now>=s.flowerAt&&flower(w,d,true))s.flowerAt=-1;
            if(s.secretDay>=0&&w.getDayTime()/24000>=s.secretDay&&flower(w,d,false))s.secretDay=-1;
            if(d.ready(0)&&w.hasChunkAt(d.center(0))){
                var q=d.center(0).offset(0,1,-2);var state=w.getBlockState(q);
                if(s.phase==9&&state.isAir()&&w.noCollision(new net.minecraft.world.phys.AABB(q))){
                    w.setBlock(q,block("memory_core").defaultBlockState(),3);state=w.getBlockState(q);
                }
                if(state.hasProperty(Prop.FILLED)&&state.getValue(Prop.FILLED)!=s.count())w.setBlock(q,state.setValue(Prop.FILLED,s.count()),2);
            }
        }
        if(!s.cured&&server.getTickCount()%20==0&&(s.phase>0||d.previews!=0))Actor.ensure(server,d);
        for(ServerPlayer p:list){
            if(p.isSpectator()&&d.session(p).travel>=0&&d.session(p).preview>=0)Passage.tick(d,p);
            if(!p.isAlive()||p.isSpectator()){Director.stop(d,p,"unavailable",false);continue;}
            if(Dreams.tick(d,p)||d.calendar.pending)continue;
            if(s.phase==3&&d.ready(0)&&(!p.isCreative()||(d.prepared&1)==0)&&!d.person(p).preview&&p.level()==w&&p.blockPosition().closerThan(d.center(0),8)&&p.getY()>=d.center(0).getY()){
                d.palette=d.person(p).decor;
                d.replica.putAll(d.facades.getOrDefault(p.getStringUUID(),Map.of()));d.facades.clear();
                d.imitateAt=s.now+30;
                Actor.mirror(p,d.center(0).offset(4,1,0).getCenter().add(0,-.5,0));
                s.advance(4);scene(d,p,"bloodsky");
            }
            Passage.tick(d,p);
            var state=d.puzzle(p);
            if(Works.index(p.level())==0){
                state.line.ring(state.now);
                if(state.line.update(state.now)||state.now-state.line.began==1200)d.cue(p,"sync");
            }
            if(d.person(p).preview&&server.getTickCount()%20==0)sample(d,p);
            if(s.phase>0&&!s.cured&&!d.calendar.pending)Director.tick(d,p);
        }
    }
}
