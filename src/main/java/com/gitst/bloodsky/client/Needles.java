package com.gitst.bloodsky.client;

import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.campaign.Plan;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import static com.gitst.bloodsky.client.Client.*;

final class Needles {
    static void register(FMLClientSetupEvent e){
        e.enqueueWork(()->{
            var angle=Content.id("angle");
            ItemProperties.register(Content.item("false_compass"),angle,(stack,w,user,seed)->{
                if(view==null||user==null||view.phase()<3)return 0;
                int i=view.route();
                int next=view.stones()==31?0:Integer.bitCount(view.stones());
                if(i<0&&(view.gates()[next]==0||view.dream()>=0))return 0;
                BlockPos q=i<0?BlockPos.of(view.gates()[next]):new BlockPos(i==5?512:0,97,Plan.START[i]+(i==3?3:-3));
                double target=Math.atan2(q.getZ()-user.getZ(),q.getX()-user.getX());
                return (float)Mth.positiveModulo(target/(2*Math.PI)-user.getYRot()/360.-.25,1.);
            });
            ItemProperties.register(Content.item("broken_clock"),angle,(stack,w,user,seed)->
                    (switch(event){case 4,15,17,22,25,26,28->Math.floorMod(-ticks,80);default->25;})/80f);
            ItemProperties.register(Content.item("cassette_tape"),Content.id("tape"),(s,w,user,seed)->s.hasTag()?s.getTag().getInt("Tape"):0);
        });
    }
}
