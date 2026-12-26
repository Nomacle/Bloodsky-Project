package com.gitst.bloodsky.client;

import com.gitst.bloodsky.network.Link;
import com.gitst.bloodsky.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import static com.gitst.bloodsky.client.Client.*;

@Mod.EventBusSubscriber(value=Dist.CLIENT,modid="bloodsky")
public final class Aftermath {
    private static final Properties flags=new Properties();
    private static boolean loaded,dirty;
    private static int leave,wait;
    private static String previous;
    private static Path file(){return FMLPaths.GAMEDIR.get().resolve("bloodsky").resolve(mc.getUser().getProfileId()+".properties");}
    static boolean active(){
        if(!loaded){
            loaded=true;
            if(Files.isRegularFile(file()))try(var in=Files.newInputStream(file())){flags.load(in);}
            catch(IOException|IllegalArgumentException ex){com.mojang.logging.LogUtils.getLogger().warn("BloodSky menu",ex);}
        }
        return flags.stringPropertyNames().stream().anyMatch(k->k.startsWith("lost."));
    }
    static void save(){
        try{
            Path f=file();Files.createDirectories(f.getParent());
            Path next=Files.createTempFile(f.getParent(),"journal",".tmp");
            try(var out=Files.newOutputStream(next)){flags.store(out,"BloodSky");}
            try{Files.move(next,f,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException ex){Files.move(next,f,StandardCopyOption.REPLACE_EXISTING);}
            dirty=false;
        }catch(IOException ex){dirty=true;com.mojang.logging.LogUtils.getLogger().warn("BloodSky menu",ex);}
    }
    static boolean blockStart(){
        if(!active())return false;
        leave=2;wait=1;return true;
    }
    static void clearFlags(boolean quit){
        active();
        var before=new Properties();before.putAll(flags);
        for(String k:new HashSet<>(flags.stringPropertyNames()))if(k.startsWith("lost.")){
            String id=flags.getProperty(k);flags.remove(k);if(!id.isBlank())flags.setProperty("resume."+k.substring(5),id);
        }
        save();if(dirty){flags.clear();flags.putAll(before);if(quit&&mc.level==null)mc.setScreen(new Quiet());return;}
        if(quit&&mc.level==null&&!mc.hasSingleplayerServer())mc.stop();
        else if(mc.level==null)mc.setScreen(new TitleScreen());
    }
    static boolean receive(Link.View v){
        switch(v.cue()){
            case "worldReset" -> {
                if(previous!=null){flags.remove("resume."+previous);flags.remove("lost."+previous);save();}
                clear();leave=0;wait=0;previous=null;
                Audio.restoreVolume();SurfaceAtlas.tick(0,true);show(0);return true;
            }
            case "instanceReset" -> {
                clearFlags(false);say(dirty?"writeError":"restored");return true;
            }
            case "collapse" -> {
                if(mc.screen instanceof Journal)mc.setScreen(null);
                event=-1;pending=-1;Audio.fade(86);Audio.stopRing();Audio.stopCue();
                return true;
            }
            case "restored" -> {
                if(previous!=null){flags.remove("resume."+previous);previous=null;save();}
            }
            case "checkSeal" -> {
                active();previous=v.campaign();clear();
                if(!v.folder().isBlank()&&v.folder().equals(flags.getProperty("resume."+previous))&&v.leader())Link.ask(16,0);
                return true;
            }
            case "eject","fault" -> {
                clear();active();
                boolean fault=v.cue().equals("fault");
                if(fault){
                    String folder=mc.hasSingleplayerServer()?v.folder():"";
                    flags.setProperty("lost."+v.campaign(),folder);save();
                }
                leave=fault?2:1;wait=8;return true;
            }
        }
        return v.sealed();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        if(leave!=0&&--wait<=0){
            int state=leave;leave=0;
            if(mc.level!=null){mc.level.disconnect();mc.clearLevel();}
            mc.setScreen(state==1?new TitleScreen():new Fault());
        }
        if(mc.screen instanceof Fault||mc.level==null&&active())mc.getMusicManager().stopPlaying();
    }
    @SubscribeEvent public static void opening(ScreenEvent.Opening e){
        if(view!=null&&(view.sealed()||view.dream()>=0)&&e.getNewScreen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>){
            e.setCanceled(true);return;
        }
        if(!active())return;
        if(e.getNewScreen() instanceof TitleScreen)e.setNewScreen(new Quiet());
        if(e.getNewScreen() instanceof CreateWorldScreen)e.setNewScreen(new Fault());
    }
    private static final java.lang.reflect.Field SUMMARY=Arrays.stream(WorldSelectionList.WorldListEntry.class.getDeclaredFields())
        .filter(f->f.getType()==LevelSummary.class&&f.trySetAccessible()).findFirst().orElse(null);
    private static boolean hidden(Object entry){
        if(!(entry instanceof WorldSelectionList.WorldListEntry row)||SUMMARY==null)return false;
        try{
            String folder=((LevelSummary)SUMMARY.get(row)).getLevelId();
            return flags.stringPropertyNames().stream().anyMatch(k->k.startsWith("lost.")&&flags.getProperty(k).equals(folder));
        }catch(IllegalAccessException ignored){return false;}
    }
    static void filter(Screen screen){
        if(!(screen instanceof SelectWorldScreen selector)||!active())return;
        for(var item:selector.children())if(item instanceof WorldSelectionList list){
            if(hidden(list.getSelected())){list.setSelected(null);selector.updateButtonStatus(false,false);}
            list.children().removeIf(row->{if(!hidden(row))return false;if(row instanceof WorldSelectionList.WorldListEntry entry)entry.close();return true;});
        }
    }
    @SubscribeEvent public static void pre(ScreenEvent.Render.Pre e){filter(e.getScreen());}
    @SubscribeEvent public static void post(ScreenEvent.Render.Post e){filter(e.getScreen());}
    static final class Quiet extends Screen {
        Quiet(){super(tr("emptyMenu"));}
        protected void init(){
            int x=width/2-97,y=height/2-50;
            addRenderableWidget(Button.builder(Component.translatable("menu.singleplayer"),b->minecraft.setScreen(new SelectWorldScreen(this))).bounds(x,y,194,20).build());
            addRenderableWidget(Button.builder(Component.translatable("menu.multiplayer"),b->minecraft.setScreen(new JoinMultiplayerScreen(this))).bounds(x,y+24,194,20).build());
            addRenderableWidget(Button.builder(Component.translatable("menu.options"),b->minecraft.setScreen(new OptionsScreen(this,minecraft.options))).bounds(x,y+55,95,20).build());
            addRenderableWidget(Button.builder(Component.translatable("menu.quit"),b->minecraft.stop()).bounds(x+99,y+55,95,20).build());
        }
        public boolean shouldCloseOnEsc(){return false;}
        public void render(GuiGraphics g,int x,int y,float f){
            g.fill(0,0,width,height,0xff000000);super.render(g,x,y,f);
            g.drawString(font,x<80&&y>height-24?tr("reset"):Component.literal("· · ·"),8,height-15,0xff766873,false);
            if(dirty)g.drawCenteredString(font,tr("writeError"),width/2,10,0xffdfb29b);
        }
        public boolean mouseClicked(double x,double y,int b){
            if(b==0&&x<80&&y>height-24){
                minecraft.setScreen(new ConfirmScreen(ok->{if(ok)clearFlags(true);else minecraft.setScreen(this);},tr("reset"),tr("onlyMod")));
                return true;
            }
            return super.mouseClicked(x,y,b);
        }
    }
    static final class Fault extends Screen {
        int age;
        Fault(){super(tr("fault"));}
        public void tick(){if(++age>115)onClose();}
        public void onClose(){minecraft.setScreen(new TitleScreen());}
        public void render(GuiGraphics g,int x,int y,float delta){
            g.fill(0,0,width,height,0xff000000);
            float t=Config.still.get()?1:Math.max(0,Math.min(1,Math.min(age+delta,115-age-delta)/21));
            int cx=width/2,cy=height/2;
            int alpha=Math.max(5,(int)(t*255))<<24;
            int drift=Config.still.get()?0:(int)(Math.sin((age+delta)*.08)*3);
            g.fill(cx-46,cy-25,cx-4+drift,cy-24,alpha|0x51363a);
            g.fill(cx+4+drift,cy-25,cx+46,cy-24,alpha|0x51363a);
            g.drawCenteredString(font,"◇",cx+drift,cy-29,alpha|0xb47869);
            for(int i=0;i<3;i++){
                int shift=i==1?drift:0;
                g.drawCenteredString(font,tr("fault"+i),cx+shift,cy-7+i*15,alpha|(i==0?0xe0c9b4:0x846f76));
            }
        }
    }
}
