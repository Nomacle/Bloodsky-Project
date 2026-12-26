package com.gitst.bloodsky.client;

import com.gitst.bloodsky.*;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import java.util.*;

final class Audio extends AbstractTickableSoundInstance {
    static Audio song,tape;
    static List<Audio> active=new ArrayList<>();
    static int silence;
    int age,exit=-1,fadeIn,born=Client.ticks;
    float gain,decay;
    String id;
    private net.minecraft.world.entity.Entity emitter;
    Audio(String name,BlockPos pos,boolean music){
        super(Content.sounds.get(name).get(),music?SoundSource.MUSIC:SoundSource.AMBIENT,RandomSource.create());
        id=name;gain=music?Config.music.get().floatValue():Config.sound.get().floatValue();fadeIn=music?40:1;
        volume=gain/fadeIn;
        relative=pos==null;
        if(relative)attenuation=Attenuation.NONE;
        else{x=pos.getX()+.5;y=pos.getY()+.5;z=pos.getZ()+.5;}
        if(name.startsWith("smile_")){gain*=name.endsWith("cry")?.46f:.88f;volume=gain;}
        if(name.equals("distant_cry")){fadeIn=60;volume=.001f;}
        active.add(this);Client.mc.getSoundManager().play(this);
    }
    public void tick(){
        if(emitter!=null){
            if(emitter.isRemoved()||emitter.level()!=Client.mc.level){stop();return;}
            x=emitter.getX();y=emitter.getEyeY();z=emitter.getZ();
        }
        if(exit==0){stop();return;}
        if(exit>0){volume=Math.max(.0001f,volume-decay);exit--;return;}
        volume=gain*Math.min(1,(float)++age/fadeIn);
    }
    static void fade(int ticks){
        if(song!=null){song.exit=ticks;song.decay=song.volume/ticks;song=null;}
    }
    static void play(String n){
        if(song!=null&&song.id.equals("music."+n)&&!song.isStopped())return;
        fade(60);song=new Audio("music."+n,null,true);silence=2400+Client.mc.level.random.nextInt(3601);
    }
    static Audio fx(String n,BlockPos pos){
        if(n.equals("smile_cry")&&Config.mute.get())return null;
        if(n.equals("distant_cry")&&Config.mute.get())n="wind";
        if(active.size()>=18)return null;
        if(n.equals("desk_hum")||n.equals("phone_ring")){
            for(Audio a:active)if(!a.isStopped()&&a.id.equals(n))return null;
        }
        return new Audio(n,pos,false);
    }
    static void smile(String name,int entityId,BlockPos position){
        if(Client.mc.level==null||!(Client.mc.level.getEntity(entityId) instanceof com.gitst.bloodsky.entity.Actor actor)||actor.kind!=12)return;
        if(name.equals("smile_cry")){
            if(Config.mute.get())return;
            for(var sound:active)if(sound.emitter==actor&&sound.id.equals("smile_voice"))sound.stop();
        }
        Audio sound=fx(name,position);
        if(sound!=null)sound.emitter=actor;
    }
    static boolean changedVolume,cryPlayed;
    static void collapse(){
        double tick=Corrosion.progress();
        if(!cryPlayed&&tick>=76&&tick<120){cryPlayed=true;fx("distant_cry",Client.mc.player.blockPosition().offset(0,0,6));}
        float factor=(float)Math.max(.005,1-tick/191);
        Client.mc.getSoundManager().updateSourceVolume(SoundSource.MASTER,Client.mc.options.getSoundSourceVolume(SoundSource.MASTER)*factor);
        changedVolume=true;
    }
    static float curtain=1;
    static boolean noMixer;
    static java.lang.reflect.Field engineField,channelsField;
    @SuppressWarnings("unchecked")
    static void hush(boolean quiet){
        if(noMixer||!quiet&&curtain>=1)return;
        curtain=net.minecraft.util.Mth.approach(curtain,quiet?.045f:1,.025f);
        try{
            var manager=Client.mc.getSoundManager();
            if(engineField==null)engineField=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(
                net.minecraft.client.sounds.SoundManager.class,"f_120349_");
            if(channelsField==null)channelsField=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(
                net.minecraft.client.sounds.SoundEngine.class,"f_120226_");
            var channels=(Map<SoundInstance,net.minecraft.client.sounds.ChannelAccess.ChannelHandle>)channelsField.get(engineField.get(manager));
            channels.forEach((source,channel)->{
                var category=source.getSource();
                if(category==SoundSource.AMBIENT||category==SoundSource.WEATHER||category==SoundSource.NEUTRAL){
                    float gain=Math.min(1f,source.getVolume()*Client.mc.options.getSoundSourceVolume(category))*curtain;
                    channel.execute(sound->sound.setVolume(gain));
                }
            });
        }catch(IllegalAccessException|RuntimeException ex){noMixer=true;com.mojang.logging.LogUtils.getLogger().warn("BloodSky mixer unavailable",ex);}
    }
    static void restoreVolume(){
        if(curtain<1){curtain=.99f;hush(false);}
        if(changedVolume)Client.mc.getSoundManager().updateSourceVolume(SoundSource.MASTER,Client.mc.options.getSoundSourceVolume(SoundSource.MASTER));
        changedVolume=cryPlayed=false;
    }
    static void stopRing(){
        for(var a:active)if(a.id.equals("phone_ring")){a.stop();Client.mc.getSoundManager().stop(a);}
    }
    static void recording(int i){
        if(tape!=null&&Client.mc.getSoundManager().isActive(tape)){tape.stop();tape=null;}
        else tape=fx(new String[]{"desk_hum","tower_bell","chair_slide"}[i],null);
    }
    static void update(){
        var manager=Client.mc.getSoundManager();
        active.removeIf(a->a.isStopped()||Client.ticks-a.born>12&&!manager.isActive(a));
        if(song!=null&&!active.contains(song))song=null;
        if(song==null&&silence>0)silence--;
    }
    static void stopCue(){
        for(Audio a:active)if(a!=song&&a!=tape&&java.util.Set.of("knock","step_echo","listener_repeat","wall_mining","door_creak","breath").contains(a.id)){
            a.exit=12;a.decay=a.volume/12;
        }
        if(song!=null&&song.id.equals("music.empty_music"))fade(12);
    }
    static void clear(){
        for(var a:active)Client.mc.getSoundManager().stop(a);
        active.clear();song=tape=null;silence=0;
    }
}
