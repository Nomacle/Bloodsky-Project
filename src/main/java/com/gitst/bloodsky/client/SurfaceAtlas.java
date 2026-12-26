package com.gitst.bloodsky.client;

import com.gitst.bloodsky.campaign.Patina;
import com.gitst.bloodsky.Content;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import java.util.*;
import static com.gitst.bloodsky.client.Client.*;

/** Cloud-only upload to the moving vanilla geometry. */
final class SurfaceAtlas {
    static int cloudStep=-1;
    static final ResourceLocation CLOUD=ResourceLocation.fromNamespaceAndPath("minecraft","textures/environment/clouds.png");
    static NativeImage cloud,pattern;
    static NativeImage read(ResourceLocation file){
        try(var in=mc.getResourceManager().open(file)){return NativeImage.read(NativeImage.Format.RGBA,in);}
        catch(Exception e){com.mojang.logging.LogUtils.getLogger().warn("BloodSky texture {}",file,e);return null;}
    }
    static void reload(TextureAtlas a){
        if(!a.location().equals(TextureAtlas.LOCATION_BLOCKS))return;
        Veins.bind(a);cloudStep=-1;
        if(cloud!=null)cloud.close();if(pattern!=null)pattern.close();cloud=pattern=null;
        Corrosion.invalidate();
    }
    static void tick(int day,boolean immediate){
        Veins.tick(day);
        int next=day<5?0:Math.min(day,17);
        if(next!=cloudStep){cloudStep=next;clouds(next);}
    }
    static void clouds(int day){
        if(cloud==null&&day==0)return;
        if(cloud==null)cloud=read(CLOUD);
        if(cloud!=null&&((long)cloud.getWidth()*cloud.getHeight()>4194304)){cloud.close();cloud=null;return;}
        if(pattern==null)pattern=read(Content.id("textures/environment/cloud_fault.png"));
        if(cloud==null||pattern==null)return;
        var tex=mc.getTextureManager().getTexture(CLOUD);
        int w=cloud.getWidth(),h=cloud.getHeight();tex.bind();
        try(var variant=new NativeImage(w,h,false)){
            variant.copyFrom(cloud);
            if(day>0)for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                int pixel=cloud.getPixelRGBA(x,y);if((pixel>>>24)==0)continue;
                if(day==17||Patina.field(x*12./w,y*12./h,17)<Patina.cover(day)){
                    int c=pattern.getPixelRGBA(x%pattern.getWidth(),y%pattern.getHeight());
                    variant.setPixelRGBA(x,y,pixel&0xff000000|c&0xffffff);
                }
            }
            variant.upload(0,0,0,false);
        }
    }
}
