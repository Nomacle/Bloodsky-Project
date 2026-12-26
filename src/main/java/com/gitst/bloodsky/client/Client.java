package com.gitst.bloodsky.client;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.network.Link;
import com.gitst.bloodsky.cinematic.Sequence;
import com.gitst.bloodsky.campaign.*;
import com.gitst.bloodsky.entity.Actor;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid="bloodsky",value=Dist.CLIENT)
public final class Client {
    // Triggered by the existing server-to-client journal packet. No tracks installed in 1.6.0.
    static final Sequence cinema=new Sequence();
    static Sequence.Output presentation;
    static void cueFilm(Link.View v){
        var id=switch(v.cue()){
            case "resolved"->Sequence.Ending.PURIFIED;
            case "collapse"->Sequence.Ending.COLLAPSE;
            case "ending"->switch(v.ending()){
                case 1->Sequence.Ending.FORGET;case 2->Sequence.Ending.REMEMBER;
                case 3->Sequence.Ending.STAY;case 4->Sequence.Ending.OTHER;default->null;
            };
            default->null;
        };
        if(id!=null)cinema.start(id,presentation);
        if(v.cue().equals("dimension")||v.cue().equals("worldReset"))cinema.cancel();
    }
    static final Minecraft mc=Minecraft.getInstance();
    static final KeyMapping KEY=new KeyMapping("key.bloodsky.journal",GLFW.GLFW_KEY_J,"key.categories.bloodsky");
    @SubscribeEvent public static void grounded(net.minecraftforge.client.event.RenderPlayerEvent.Pre e){
        var p=e.getEntity();
        if(com.gitst.bloodsky.world.Posture.crawling(p)&&!p.isInWaterOrBubble())
            e.getPoseStack().translate(0,-.106*p.getSwimAmount(e.getPartialTick()),0);
    }
    static final KeyMapping RETURN=new KeyMapping("key.bloodsky.return",GLFW.GLFW_KEY_H,"key.categories.bloodsky");
    static int recall,hope;
    static void charge(Link.Charge c){recall=c.equipped()?c.recall():0;hope=c.equipped()?c.rescue():0;}
    @SubscribeEvent public static void overlay(RenderGuiEvent.Post e){
        if(mc.options.hideGui||mc.player==null||mc.screen!=null||recall<=0&&hope<=0)return;
        var g=e.getGuiGraphics();int y=g.guiHeight()-16;
        for(int time:new int[]{recall,hope}){
            if(time>0){
                var text=Component.translatable(time==recall&&y==g.guiHeight()-16?"ui.bloodsky.recall":"ui.bloodsky.rescue",(time+19)/20);
                g.drawString(mc.font,text,6,y,0xC6E9FF);
            }
            y-=11;
        }
    }
    static final KeyMapping CRAWL=new KeyMapping("key.bloodsky.crawl",GLFW.GLFW_KEY_RIGHT_SHIFT,"key.categories.bloodsky");
    static Link.View view;
    static int ticks,event=-1,age,picture,elapsed,pending=-1,delay,highlight,stay,routeAge;
    static BlockPos target=BlockPos.ZERO;
    static boolean raised,stable,ring,desk;
    static Component tr(String s,Object... args){return Component.translatable("ui.bloodsky."+s,args);}
    static void say(String n){if(mc.player!=null)mc.player.displayClientMessage(tr(n),true);}
    @Mod.EventBusSubscriber(modid="bloodsky",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent public static void properties(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){Needles.register(e);}
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(KEY);e.register(RETURN);Link.display=Client::charge;e.register(CRAWL);Link.show=Client::accept;Link.tint=LivingShade::receive;Link.animate=Gestures::accept;}
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
            for(int i=0;i<Actor.ALL.size();i++){int k=i;e.registerEntityRenderer(Actor.ALL.get(i).get(),ctx->new LivingRenderer(ctx,k));}
        }
    }
    static void show(int n){pending=n;delay=n==0?20:0;}
    static void accept(Link.View v){
        if(view!=null&&view.phase()!=v.phase()){event=-1;Puppet.reset();}
        view=v;elapsed=0;
        if(mc.screen instanceof Journal j)j.ack();
        int i=v.arg();String n=v.cue();
        if(Atmosphere.directed!=31&&(v.answered()||!v.ringing()))Audio.stopRing();
        cueFilm(v);
        if(Aftermath.receive(v))return;
        switch(n){
            case "smile_voice","smile_cry" -> Audio.smile(n,i,BlockPos.of(v.position()));
            case "dreamGift" -> Audio.fx("memory_found",BlockPos.of(v.position()));
            case "dreamObject" -> Audio.fx(i==0?"drawer":i==1?"clock_tick":"page_turn",BlockPos.of(v.position()));
            case "sleepNotes" -> show(38);
            case "inspectStone" -> show(6);
            case "directed" -> Atmosphere.begin(i,BlockPos.of(v.position()));
            case "answerEcho" -> {Audio.stopRing();Audio.fx("breath",BlockPos.of(v.position()));say("echoCall");}
            case "legacy" -> show(16);
            case "restored" -> {if(mc.screen instanceof Journal)mc.setScreen(null);say("restored");}
            case "visual" -> mc.player.displayClientMessage(tr("stage",v.stage()),true);
            case "rehearsed" -> Audio.fx("stone_take",null);
            case "answered" -> {Audio.stopRing();Audio.fx("breath",BlockPos.of(v.position()));say("pause");}
            case "intro" -> show(Math.min(2,v.page()));
            case "offer" -> show(15);
            case "summary" -> {if(v.phase()>=3)say(v.day()>=15&&v.phase()<10?"soon":"summary");}
            case "open" -> {
                if(pending!=9&&!(mc.screen instanceof Journal j&&j.page==9))
                    show(v.intro()?(v.page()>3&&Journal.saved(v.page())?v.page():4):Math.min(2,v.page()));
            }
            case "dimension" -> {clear();}
            case "reveal" -> say("raised");
            case "omen" -> {if(mc.screen==null){Audio.fx(i<2?"wind":"tower_bell",null);}}
            case "dawn" -> {if(mc.screen==null&&v.day()>=16)say("soon");}
            case "stairs" -> {Audio.play("someone_else");start(1,mc.player.blockPosition().above(6));say("raised");}
            case "bloodsky" -> {Audio.fx("portal_open",null);start(28,mc.player.blockPosition());Audio.play("red_horizon");say("remember");}
            case "resolved" -> {clear();Audio.play("yesterday_resolved");Audio.fx("core_align",null);show(10);}
            case "choice" -> show(10);
            case "core" -> show(9);
            case "confirm" -> {if(mc.screen instanceof Journal j&&j.page==10){j.choice=i;j.page(11);}}
            case "ending" -> {clear();if(mc.screen instanceof Journal)show(10);say("ending"+v.ending());}
            case "secret" -> {Audio.play("until_next_time");show(12);}
            case "doors" -> show(5);
            case "picture" -> {picture=i;show(7);}
            case "event" -> start(i,BlockPos.of(v.position()));
            case "cancelEvent" -> {event=-1;Audio.stopCue();Atmosphere.end();}
            case "echoSound" -> Audio.fx(new String[]{"step_echo","wall_mining","listener_repeat","door_creak"}[i],BlockPos.of(v.position()));
            case "dream" -> {clear();if(mc.screen instanceof Journal)mc.setScreen(null);Dream.enter(i);}
            case "highlight" -> highlight=i*20;
            case "tape" -> {Audio.recording(i);say("tape"+i);}
            case "question" -> {Audio.fx("chair_slide",null);say("question");}
            case "stone_take" -> {Audio.fx(n,null);if(v.stones()==7)Audio.fx("mother_wood",null);if(v.stones()==3)Audio.fx("tower_bell",null);if(v.stones()==7)Audio.play("mother");say("stone"+Integer.bitCount(v.stones()));}
            case "thanks","seeking" -> say(n);
            case "portal_cross","portal_return" -> {Atmosphere.portal();Audio.fx(n,null);routeAge=0;Audio.silence=36;}
            default -> {if(Content.sounds.containsKey(n))Audio.fx(n,null);}
        }
    }
    @SubscribeEvent public static void record(net.minecraftforge.client.event.sound.PlaySoundEvent e){
        var sound=e.getSound();
        if(sound!=null&&sound.getSource()==net.minecraft.sounds.SoundSource.RECORDS&&sound.getLocation().getNamespace().equals("bloodsky")){
            Audio.fade(15);Audio.silence=2300;
        }
    }
    static void start(int n,BlockPos at){if(event>=0)Audio.stopCue();event=n;age=0;target=at;}
    static void clear(){
        Atmosphere.end();event=-1;pending=-1;highlight=routeAge=0;stable=ring=desk=false;Puppet.reset();Audio.clear();
    }
    @SubscribeEvent public static void out(ClientPlayerNetworkEvent.LoggingOut e){cinema.cancel();Audio.restoreVolume();clear();view=null;recall=hope=0;}
    // ForcedPose is local to each side. Use the server-synchronized movement modifier for client prediction.
    static boolean forcedCrawl;
    @SubscribeEvent public static void posture(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.START||e.player!=mc.player)return;
        var p=e.player;
        var crawl=net.minecraft.world.entity.Pose.SWIMMING;
        if(com.gitst.bloodsky.world.Posture.crawling(p)){
            if(p.getForcedPose()==null||forcedCrawl&&p.getForcedPose()==crawl){
                p.setForcedPose(crawl);forcedCrawl=true;p.setSprinting(false);
            }
        }else if(forcedCrawl){
            if(p.getForcedPose()==crawl)p.setForcedPose(null);
            forcedCrawl=false;
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||view==null||mc.player==null||mc.level==null||mc.isPaused())return;
        if(!mc.player.isAlive())cinema.cancel();
        else if(cinema.state()==Sequence.State.RUNNING)cinema.step(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow().getWindow(),GLFW.GLFW_KEY_ENTER));
        if(recall>0)recall--;if(hope>0)hope--;
        while(RETURN.consumeClick())if(mc.screen==null&&recall==0)Link.ask(18,0);
        ticks++;elapsed++;routeAge++;Audio.update();Gestures.update();Atmosphere.tick();
        if(view.sealed()){if(Corrosion.film())Audio.collapse();else mc.getMusicManager().stopPlaying();return;}
        if(view.dream()>=0){Dream.tick();return;}
        while(CRAWL.consumeClick())if(mc.screen==null)Link.ask(17,0);
        while(KEY.consumeClick()){
            if(mc.screen instanceof Journal j)j.onClose();
            else if(mc.screen==null)Link.ask(0,0);
        }
        var p=mc.player;
        if(!p.isAlive()){clear();return;}
        if(pending>=0&&delay--<=0&&(mc.screen==null||mc.screen instanceof Journal)&&p.hurtTime==0){
            int page=pending;pending=-1;mc.setScreen(new Journal(page));Audio.fx("book_open",null);
            if(page<=2)Audio.play("yesterday");
        }
        if(event>=0){
            age++;if(age>=Story.SECONDS[event]*20||p.hurtTime>0||view.phase()>=10&&!p.isCreative()){event=-1;Audio.stopCue();}
            else effect();
        }
        if(highlight>0)highlight--;

        if(routeAge%40==0&&mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit){
            var q=hit.getBlockPos();var b=mc.level.getBlockState(q);
            if(b.hasProperty(com.gitst.bloodsky.block.Prop.OPEN)&&b.getValue(com.gitst.bloodsky.block.Prop.OPEN)){
                for(int gate=0;gate<5;gate++)if(b.is(Content.block(Plan.gateName(gate))))spark(q);
            }
        }
        int i=view.route();
        if(i>=0&&Audio.silence==0&&Audio.song==null)Audio.play(new String[]{"sixteen_thirty","fluorescent","it_remembers","everything_we_lost","home","home"}[i]);
        if(i<0){
            if(highlight>100&&ticks%10==0&&view.phase()>=3)mc.player.displayClientMessage(Journal.route(Math.min(4,Integer.bitCount(view.stones()))),true);
            if(view.day()>=16&&view.phase()>0&&view.phase()<10&&ticks%1800==360)say("soon");
    
            return;
        }
        if(routeAge%10!=0||i>4)return;
        if(highlight>0){var m=Plan.MEM[i];BlockPos q=new BlockPos(m.x(),96+m.y(),m.z());if(q.closerThan(p.blockPosition(),12))spark(q);}
        if(i==0){
            BlockPos phone=new BlockPos(-3,98,48),clock=new BlockPos(0,99,53);
            if(!phone.closerThan(p.blockPosition(),15))return;
            var st=mc.level.getBlockState(phone);
            if(!view.answered()&&st.is(Content.block("old_phone"))){
                if(view.ringing()&&routeAge%120==0)Audio.fx("phone_ring",phone);
                if(view.ringing()||routeAge%60==0)spark(phone);caption(view.ringing()?"phone":"receiver");
            }else {
                var b=mc.level.getBlockState(clock);
                if(view.clock()&&!b.isAir()){
                    if(routeAge%60==0)Audio.fx("clock_tick",clock);
                    caption("clock");spark(clock);
                }else caption("pause");
            }
        }
        if(i==1){
            if(!desk&&p.getZ()>17){Audio.fx("door_creak",new BlockPos(3,98,24));Audio.fx("breath",p.blockPosition().offset(0,0,-4));desk=true;}
            double best=9;
            for(int n=0;n<9;n++){
                BlockPos q=new BlockPos(7+n%3*3,97,21+n/3*3);
                boolean mute=n==view.desk();double dist=p.distanceToSqr(q.getCenter());
                if(dist<100&&!mute){if(routeAge%60==0)Audio.fx("desk_hum",q);spark(q);}
                if(dist<best){best=dist;caption(mute?"quiet":"buzz");}
            }
        }
        if(i==2){
            if(routeAge%440==80)Audio.fx("wind",p.blockPosition().above(4));
            if(routeAge%400==160)Audio.fx("mother_wood",p.blockPosition().offset(6,1,6));
        }
        if(i==3&&view.phase()<10){
            if(routeAge==20){Audio.fx("static",new BlockPos(2,97,32));Audio.play("no_signal");}
            BlockPos q=new BlockPos(0,98,0);
            if(routeAge==40)Audio.fx("distant_cry",p.blockPosition().north(10));
            if(routeAge==150)Audio.fx("music_box",p.blockPosition().north(5));
            if(routeAge%100==0&&routeAge>160&&(view.stones()&8)==0)Audio.fx("music_box",q);
            if(view.note())caption("stable");else caption("listen");
            spark(new BlockPos(0,97,Math.max(0,p.getBlockZ()-4)));
        }
        if(i==4&&routeAge%40==0&&!view.closed()&&p.getZ()>-7)Audio.fx("page_turn",new BlockPos(0,98,0));
    }
    static String lastCaption="";static int nextCaption;
    static void caption(String n){if(Config.captions.get()&&(!lastCaption.equals(n)||ticks>=nextCaption)){say(n);lastCaption=n;nextCaption=ticks+170;}}
    static void spark(BlockPos q){if(!Config.still.get())mc.level.addParticle(ParticleTypes.END_ROD,q.getX()+.5,q.getY()+1,q.getZ()+.5,0,.012,0);}
    static void effect(){
        var p=mc.player;var back=p.position().subtract(p.getLookAngle().scale(7));
        BlockPos q=BlockPos.containing(back);
        switch(event){
            case 0,24 -> {if(age==1){Audio.fade(45);Audio.silence=Story.SECONDS[event]*20;}}
            case 1 -> {if(age==10||age==30||age==50)Audio.fx("step_echo",target);}
            case 2 -> {if(age==4||age==18||age==46)Audio.fx("knock",target);}
            case 3 -> {if(age==1||age==80)Audio.fx("breath",q);}
            case 6 -> {if(age==12)Audio.fx("wind",target);if(age>=30&&age%20==0)spark(target);}
            case 7 -> {if(age==22)Audio.fx("listener_repeat",q);}
            case 8 -> {if(age%40==12)Audio.fx("wall_mining",target);}
            case 9 -> {if(age==1&&Audio.song==null)Audio.play("empty_music");}
            case 11 -> {if(age==12)Audio.fx("door_creak",target);}
            case 13 -> {if(age==1)Audio.fx("tower_bell",q);}
            case 14 -> {if(age==1)say("goodnight");}
            case 15,17 -> {if(age==70)Audio.fx("tower_bell",target);}
            case 19 -> {if(age==1)Audio.fx("wind",null);}
            case 20 -> {if(age==1)Audio.fx("door_creak",target);if(age%12==0)spark(target);}
            case 25 -> {if(age==80||age==280)Audio.fx("breath",target);}
            case 26 -> {if(age==1)say("date");}
            case 28 -> {if(age==90)say("copy");}
        }
    }
}
