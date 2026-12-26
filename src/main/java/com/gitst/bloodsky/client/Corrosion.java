package com.gitst.bloodsky.client;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.campaign.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.Random;
import static com.gitst.bloodsky.client.Client.*;

/** Replace the Overworld sky draw as a unit. Vanilla retains the clouds, sky clock and weather passes. */
@Mod.EventBusSubscriber(modid="bloodsky",value=Dist.CLIENT)
public final class Corrosion extends DimensionSpecialEffects.OverworldEffects {
    static final ResourceLocation SUN=Content.id("runtime/sun"),MOON=Content.id("runtime/moon");
    static int cached=-1;
    static double stage;
    static final Rhythm.Collapse curve=new Rhythm.Collapse();
    @Mod.EventBusSubscriber(modid="bloodsky",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void register(RegisterDimensionSpecialEffectsEvent e){
            e.register(Level.OVERWORLD.location(),new Corrosion());
        }
        @SubscribeEvent public static void models(ModelEvent.ModifyBakingResult e){Veins.bake(e);}
        @SubscribeEvent public static void textures(TextureStitchEvent.Post e){SurfaceAtlas.reload(e.getAtlas());}
    }
    static void invalidate(){cached=-1;}
    static boolean film(){return view!=null&&view.sealed()&&view.collapse()>=0&&view.collapse()<200;}
    static double progress(){return film()?Math.min(200,view.collapse()+elapsed):200;}
    static int target(){
        if(view==null||mc.level==null||mc.level.dimension()!=Level.OVERWORLD||view.pending()||Config.visual.get()<=0&&!view.sealed())return 0;
        return film()?Math.min(20,18+(int)progress()/65):view.stage();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||mc.level==null||mc.isPaused())return;
        int goal=target();
        stage=goal==0||stage==0?goal:stage+(goal-stage)*.055;
        if(Math.abs(stage-goal)<.01)stage=goal;
        SurfaceAtlas.tick(goal,false);
    }
    @SubscribeEvent public static void out(ClientPlayerNetworkEvent.LoggingOut e){
        SurfaceAtlas.tick(0,true);stage=0;invalidate();
    }
    static NativeImage body(String path,int day,boolean sun){
        var image=SurfaceAtlas.read(ResourceLocation.fromNamespaceAndPath("minecraft","textures/environment/"+path+".png"));
        if(image==null)return null;
        double strength=Patina.clamp((day-1)/18.);
        if(sun){
            // Straight alpha over warm RGB even on the transparent edge. No dark vanilla background.
            var disc=new NativeImage(256,256,false);
            for(int y=0;y<256;y++)for(int x=0;x<256;x++){
                double u=(x+.5)/256.,v=(y+.5)/256.;
                int c;
                if(u>=.375&&u<.625&&v>=.375&&v<.625){
                    c=image.getPixelRGBA((int)(u*image.getWidth()),(int)(v*image.getHeight()));
                    double edge=Patina.sun(.33+(u-.375)*1.36,.33+(v-.375)*1.36);
                    double burn=Patina.clamp((strength-edge)*18+.45);
                    c=Patina.fade(c,.36*strength+.65*burn);
                    if(burn>.1&&burn<.85)c=(c&0xff000000)|0x225fad;
                }else c=0x00ffffff;
                disc.setPixelRGBA(x,y,c);
            }
            image.close();return disc;
        }
        int w=Math.max(1,image.getWidth()/4),h=Math.max(1,image.getHeight()/2);
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
            int c=image.getPixelRGBA(x,y);
            double field=Patina.field((x%w+.5)/w,(y%h+.5)/h,49);
            int a=(int)((c>>>24)*Math.max(c&255,Math.max(c>>8&255,c>>16&255))/255.);
            image.setPixelRGBA(x,y,(a<<24)|(Patina.fade(c,strength*(.18+.62*Patina.clamp((.42*strength-field)*6)))&0xffffff));
        }
        return image;
    }
    // Geodesic ribbons in sky coordinates. Neither world objects nor camera-space quads.
    static void split(BufferBuilder b,Matrix4f m,Random random,double a,double p,double heading,double len,double width,int steps,boolean forks){
        for(int n=0;n<steps;n++){
            double turn=heading+(random.nextDouble()-.5)*1.35;
            double x=a+Math.cos(turn)*len,z=p+Math.sin(turn)*len;
            double da=Math.sin(turn)*width,dp=-Math.cos(turn)*width;
            point(b,m,a-da,p-dp,0x070409);point(b,m,a+da,p+dp,0x090610);
            point(b,m,x+da*.85,z+dp*.85,0x030205);point(b,m,x-da*.85,z-dp*.85,0x030205);
            if(forks&&n%3==1)split(b,m,random,x,z,heading+(n%2==0?1:-1)*1.04,len*.58,width*.55,5,false);
            a=x;p=z;width*=.91;
        }
    }
    static void faults(Matrix4f matrix,int day){
        if(day<5||day>=20)return;
        var b=Tesselator.getInstance().getBuilder();RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        for(int i=0;i<1+(day-5)*2/3;i++){
            var random=new Random(3731L+i*431);double h= .18+random.nextDouble()*1.10;
            split(b,matrix,random,i*2.399+.28*random.nextDouble(),h,random.nextDouble()*4-2,.034+random.nextDouble()*.02,.004+(day-5)*.0007,3+day-5,day>=8);
        }
        Tesselator.getInstance().end();
    }
    static boolean prepare(int day){
        if(cached==day)return true;
        var sun=body("sun",day,true);var moon=body("moon_phases",day,false);
        if(sun==null||moon==null){if(sun!=null)sun.close();if(moon!=null)moon.close();return false;}
        var glow=new DynamicTexture(sun);glow.setFilter(true,false);
        mc.getTextureManager().register(SUN,glow);
        mc.getTextureManager().register(MOON,new DynamicTexture(moon));
        cached=day;return true;
    }
    static void point(BufferBuilder b,Matrix4f matrix,double theta,double phi,int color){
        double r=92*Math.cos(phi);
        b.vertex(matrix,(float)(r*Math.cos(theta)),(float)(92*Math.sin(phi)),(float)(r*Math.sin(theta)))
            .color(color>>16&255,color>>8&255,color&255,255).endVertex();
    }
    static final int[] LOW={0xffd8aa,0x96846f,0x817798,0xc2603b,0xfffdf6,0xffd8b9,0x190f23,0xffcfbf};
    static final int[] HIGH={0x70a9df,0x242326,0x133343,0x530e26,0xedeeef,0x82b5ec,0x09060f,0x907cd0};
    static int scene(ClientLevel w){
        var id=w.dimension().location();
        if(!id.getNamespace().equals("bloodsky"))return -1;
        return switch(id.getPath()){
            case "the_meadow"->0;case "the_interior"->1;case "the_archive"->2;case "the_red"->3;case "null"->4;
            case "dream"->5;case "nightmare"->6;case "wonderland"->7;default->-1;};
    }
    static void dome(ClientLevel w,float dt,Camera camera,Matrix4f matrix,double day){
        var nativeSky=w.getSkyColor(camera.getPosition(),dt);
        int original=((int)(nativeSky.x*255)<<16)|((int)(nativeSky.y*255)<<8)|(int)(nativeSky.z*255);
        var b=Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        double light=.15+.85*w.getSkyDarken(dt);
        double weather=1-.46*w.getRainLevel(dt)-.32*w.getThunderLevel(dt);
        double amount=Patina.clamp((day-1)/4);
        int rings=Config.lite.get()?14:28;
        int[] colors=new int[rings+1];int place=scene(w);
        for(int j=0;j<=rings;j++){
            double y=Math.sin(Math.PI*(j/(double)rings-.5));
            if(day<20&&place>=0){
                double tint=switch(place){
                    case 1,6 -> .82+.12*y;
                    case 2 -> .45+.48*y;
                    case 3 -> Math.sqrt(Math.max(0,y));
                    case 4 -> .28;
                    case 7 -> .52+.36*y+.1*Math.sin(10*y);
                    default -> y*1.52;
                };
                colors[j]=Patina.mix(LOW[place],HIGH[place],Patina.clamp(tint));continue;
            }
            int shade=Patina.sky(day,Math.max(0,y),0x82ade9);
            shade=Patina.mix(0,shade,Patina.clamp(light*weather*(y<0?1+y*.38:1)));
            colors[j]=day>=20?0:Patina.mix(original,shade,amount);
            // The anomalous dawn and old second-sun event use a band of refracted light, never an extra disc.
            if((event==15||event==17)&&day<19){
                double life=Math.sin(Math.PI*Patina.clamp((age+dt)/(Story.SECONDS[event]*20.)));
                double warm=event==15?Math.max(0,1-Math.abs(y-.29)/.23):Math.max(0,1-Math.abs(y)/.37);
                colors[j]=Patina.mix(colors[j],event==15?0xef9760:0xdd6856,.39*life*warm*weather);
            }
        }
        for(int i=0;i<40;i++)for(int j=0;j<rings;j++){
            double a=i*Math.PI/20,t=a+Math.PI/20,p=Math.PI*(j/(double)rings-.5),q=p+Math.PI/rings;
            point(b,matrix,a,p,colors[j]);point(b,matrix,t,p,colors[j]);
            point(b,matrix,t,q,colors[j+1]);point(b,matrix,a,q,colors[j+1]);
        }
        Tesselator.getInstance().end();
    }
    static void stars(Matrix4f matrix,float light){
        if(light<.02)return;
        var b=Tesselator.getInstance().getBuilder();b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        Random r=new Random(1729);
        int value=Math.min(255,(int)(light*380));
        for(int i=0;i<(Config.lite.get()?180:520);i++){
            double a=r.nextDouble()*Math.PI*2,p=Math.asin(r.nextDouble()*2-1),s=.00085+r.nextDouble()*.0018;
            int color=(int)(value*(.55+r.nextDouble()*.44))*0x010101;
            point(b,matrix,a,p,color);point(b,matrix,a+s,p,color);
            point(b,matrix,a+s,p+s,color);point(b,matrix,a,p+s,color);
        }
        Tesselator.getInstance().end();
    }
    // Draw diffuse light independently of the texture shader's alpha cutoff.
    static void glow(Matrix4f m,int day,float visible){
        if(day>=19||visible*Blight.halo(0,day)<.002)return;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var b=Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        for(int ring=0;ring<32;ring++){
            float r=ring/32f,R=(ring+1)/32f;
            int a=Math.round((float)Blight.halo(r,day)*255*visible),z=Math.round((float)Blight.halo(R,day)*255*visible);
            if(a==0)break;
            for(int i=0;i<48;i++){
                float t=i*Mth.TWO_PI/48,u=(i+1)*Mth.TWO_PI/48;
                float x=32*Mth.cos(t),y=32*Mth.sin(t),X=32*Mth.cos(u),Y=32*Mth.sin(u);
                b.vertex(m,r*x,100,r*y).color(255,249,233,a).endVertex();
                b.vertex(m,R*x,100,R*y).color(255,249,233,z).endVertex();
                b.vertex(m,R*X,100,R*Y).color(255,249,233,z).endVertex();
                b.vertex(m,r*X,100,r*Y).color(255,249,233,a).endVertex();
            }
        }
        Tesselator.getInstance().end();
    }
    static void disc(Matrix4f m,boolean sun,int phase,float alpha){
        float h=sun?100:-100,r=sun?30:20;
        float u=sun?0:phase%4*.25f,v=sun?0:phase/4*.5f,du=sun?1:.25f,dv=sun?1:.5f;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0,sun?SUN:MOON);
        var b=Tesselator.getInstance().getBuilder();int a=(int)(255*alpha);
        b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
        float z=sun?-r:r;
        b.vertex(m,-r,h,z).uv(u,v).color(255,255,255,a).endVertex();
        b.vertex(m,r,h,z).uv(u+du,v).color(255,255,255,a).endVertex();
        b.vertex(m,r,h,-z).uv(u+du,v+dv).color(255,255,255,a).endVertex();
        b.vertex(m,-r,h,-z).uv(u,v+dv).color(255,255,255,a).endVertex();
        Tesselator.getInstance().end();
    }
    @Override public boolean renderSky(ClientLevel w,int ticks,float dt,PoseStack ps,Camera camera,Matrix4f projection,boolean fog,Runnable setup){
        if(view==null)return false;
        boolean black=view.sealed()&&!film()||target()==20;
        int place=scene(w);
        if(place<0&&!black&&(w.dimension()!=Level.OVERWORLD||stage<=1||fog||camera.getFluidInCamera()!=FogType.NONE||Config.visual.get()<=0))return false;
        int day=black?20:Math.max(1,(int)Math.round(stage));
        if(place<0&&!black&&!prepare(day))return false;
        setup.run();ps.pushPose();RenderSystem.disableCull();RenderSystem.depthMask(false);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(1,1,1,1);
        try{
            dome(w,dt,camera,ps.last().pose(),black?20:place>=0?1:stage);
            if(place>=0&&!black){
                if(place==2||place==7)stars(ps.last().pose(),place==2?.56f:.33f);
            }else if(!black){
                faults(ps.last().pose(),day);
                ps.mulPose(Axis.YP.rotationDegrees(-90));ps.mulPose(Axis.XP.rotationDegrees(w.getTimeOfDay(dt)*360));
                float visible=(1-w.getRainLevel(dt))*(1-.5f*w.getThunderLevel(dt));
                stars(ps.last().pose(),w.getStarBrightness(dt)*visible*(1-day/22f)*(event==4?.15f:1));
                glow(ps.last().pose(),day,visible);
                disc(ps.last().pose(),true,0,visible);disc(ps.last().pose(),false,w.getMoonPhase(),visible*(event==25?.42f:1));
            }
        }finally{ps.popPose();RenderSystem.depthMask(true);RenderSystem.enableCull();RenderSystem.disableBlend();}
        return true;
    }
    @Override public boolean renderClouds(ClientLevel w,int t,float dt,PoseStack ps,double x,double y,double z,Matrix4f m){
        return view!=null&&(scene(w)>=0||view.sealed()&&!film()||target()==20);
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e){
        if(view==null)return;
        int a=0;
        if(film())a=(int)(255*curve.shade(progress(),Config.pulse.get()&&!Config.still.get()));
        else if(view.sealed())a=view.dream()==3?48:255;
        else if(view.dream()>=0&&!Config.still.get())a=Math.max(0,Math.max(32-routeAge,view.dreamTicks()+elapsed-568-view.report().extension()))*6;
        if(a>0)e.getGuiGraphics().fill(0,0,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),Math.min(255,a)<<24);
    }
}
