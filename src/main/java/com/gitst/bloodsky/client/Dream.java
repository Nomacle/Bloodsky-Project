package com.gitst.bloodsky.client;

import com.gitst.bloodsky.network.Link;
import com.gitst.bloodsky.Config;
import net.minecraft.core.particles.ParticleTypes;
import static com.gitst.bloodsky.client.Client.*;

final class Dream {
    static void enter(int i){
        Audio.fx("page_turn",null);Audio.play(new String[]{"familiar_places","no_signal","it_remembers"}[i]);
    }
    static void tick(){
        while(KEY.consumeClick())Link.ask(9,0);
        int i=view.dream();
        if(i<0||i>2)return;
        if(view.report().extension()>11000&&view.dreamTicks()==0)return;
        if(routeAge%40==2)mc.player.displayClientMessage(tr("waking",tr("dream"+i),Math.max(0,(619+view.report().extension()-view.dreamTicks()-elapsed)/20),KEY.getTranslatedKeyMessage()),true);
        if(routeAge%130==55)Audio.fx(i==1?"breath":i==2?"shepherd_bell":"wind",mc.player.blockPosition().offset(3,0,-5));
        if(i==1&&routeAge%90==41)Audio.fx("step_echo",mc.player.blockPosition().east(4));
        if(Config.particles.get()>0&&Config.visual.get()>0&&!Config.still.get()&&routeAge%(Config.lite.get()?12:3)==0){
            var pos=mc.player.position();var r=mc.level.random;
            mc.level.addParticle(i==1?ParticleTypes.ASH:i==2?ParticleTypes.REVERSE_PORTAL:ParticleTypes.END_ROD,
                pos.x+r.nextInt(21)-10,pos.y+r.nextDouble()*6,pos.z+r.nextInt(21)-10,0,.016,0);
        }
    }
}
