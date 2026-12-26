package com.gitst.bloodsky.client;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.entity.Actor;
import com.gitst.bloodsky.campaign.Story;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.gitst.bloodsky.client.Client.*;

@Mod.EventBusSubscriber(modid="bloodsky",value=Dist.CLIENT)
public final class Puppet extends EntityModel<Actor> {
    static final String[] NAMES=Actor.NAMES;
    static final Map<Integer,Puppet> CACHE=new HashMap<>();
    final ModelPart root;
    final int kind;
    final ResourceLocation texture;
    int u,v,row;
    void part(PartDefinition d,String n,float x,float y,float z,int w,int h,int depth){
        int size=kind==7||kind==2?256:128;
        int span=2*(w+depth);
        if(u+span>size){u=0;v+=row+1;row=0;}
        if(v+h+depth>size)throw new IllegalStateException(n);
        d.addOrReplaceChild(n,CubeListBuilder.create().texOffs(u,v).addBox(-w*.5f,0,-depth*.5f,w,h,depth),PartPose.offset(x,24-y,z));
        u+=span+1;row=Math.max(row,h+depth);
    }
    Puppet(int i){
        super(RenderType::entityTranslucent);kind=i;texture=Content.id("textures/entity/"+NAMES[kind]+".png");
        var mesh=new MeshDefinition();var d=mesh.getRoot();
        int leg=new int[]{32,12,64,12,17,12,12,54,12,14}[i],body=new int[]{24,12,12,12,14,15,12,40,12,11}[i];
        int lw=new int[]{3,4,3,4,2,4,4,9,4,3}[i],bw=new int[]{7,8,16,8,3,9,8,26,8,7}[i];
        int ld=i==7?10:i==5?5:lw,bd=new int[]{4,4,26,6,3,7,4,16,4,4}[i];
        int h=leg+body,hw=i==7?16:i==0?7:i==4?3:8,hh=i==7?18:i==3?10:i==5?7:i==4?3:8;
        int arm=i==7?25:i==0?34:i==4?16:i==5?17:i==9?15:12;
        for(int s:new int[]{-1,1}){
            part(d,"leg"+s,s*(i==2?6:i==7?6:2),leg,i==2?10:0,lw,leg,ld);
            if(i==2)part(d,"arm"+s,s*6,leg,-10,3,64,3);
            else part(d,"arm"+s,s*(bw*.5f+(i==7?4:1.5f)),h,0,i==7?8:i==0?2:i==4?1:3,arm,i==4?14:i==0?2:i==7?8:4);
        }
        part(d,"body",0,h,0,bw,body,bd);
        part(d,"head",0,h+hh+(i==0?3:i==2?12:0),i==2?-10:0,hw,hh,i==0?6:hw);
        if(i==0||i==2)part(d,"neck",0,h+(i==0?3:12),i==2?-10:0,i==0?2:5,i==0?3:12,i==0?2:5);
        if(i==2)part(d,"bell",0,64,0,6,7,6);
        if(i==3)part(d,"sign",0,20,-5,12,5,1);
        if(i==5)for(int s:new int[]{-1,1})part(d,"ear"+s,5*s,34,-1,2,10,5);
        if(i==7)for(int s:new int[]{-1,1})part(d,"hand"+s,17*s,69,0,8,25,8);
        if(i==2)for(int s:new int[]{-1,1}){
            part(d,"horn"+s,5*s,99,-10,2,8,3);
            part(d,"yoke"+s,6*s,76,-9,2,5,22);
        }
        if(i==0)part(d,"veil",0,56,2,7,19,1);
        if(i==3)part(d,"hood",0,35,2,10,4,7);
        if(i==4)for(int s:new int[]{-1,1})part(d,"blade"+s,2*s,31,0,1,24,3);
        if(i==5)part(d,"chin",0,29,-4,6,3,4);
        if(i==6)part(d,"collar",0,24,0,10,2,6);
        if(i==7)part(d,"mantle",0,92,9,26,48,2);
        if(i==8)part(d,"mask",0,32,-4,8,8,1);
        if(i==9)part(d,"nape",0,26,1,4,3,3);
        int size=i==7||i==2?256:128;
        root=LayerDefinition.create(mesh,size,size).bakeRoot();
    }
    public void setupAnim(Actor a,float walk,float speed,float time,float yaw,float pitch){
        animate(time,Math.min(1,speed*3),false);
        root.getChild("head").yRot=yaw*Mth.DEG_TO_RAD;
        float transition=Math.min(1,a.tickCount/40f);
        opacity=a.isPushable()?1:transition;
        if(a.motion()<0)opacity*=Math.max(0,1-a.fadeTicks/40f);
        if(kind==3){
            var sign=root.getChild("sign");sign.visible=a.motion()>0;
            sign.y+=6*(1-Math.min(1,a.poseTicks/25f));
        }
        if(kind==5)for(int s:new int[]{-1,1})root.getChild("ear"+s).zRot=s*(a.motion()==1?.44f:.04f);
        if(kind==4){
            boolean standing=a.motion()==1;root.getChild("head").visible=standing;
            for(int s:new int[]{-1,1}){root.getChild("leg"+s).visible=standing;root.getChild("arm"+s).x=s*.7f;}
        }
        if(kind==1){
            root.getChild("arm1").xRot=a.motion()==1?-1.47f:-.26f;
            headStep(a);
        }
        if(kind==9){
            root.getChild("head").zRot=.065f+(Config.still.get()?0:.082f*Mth.sin(time*.034f));
            root.getChild("head").y+=a.motion()==1?1.25f:0;
            for(int s:new int[]{-1,1})root.getChild("arm"+s).zRot=s*(.05f+.028f*Mth.sin(time/16));
        }
        if(kind==6&&a.motion()==2)root.getChild("arm1").zRot=-1.45f;
    }
    float opacity=1;
    void headStep(Actor a){root.getChild("head").yRot=Mth.DEG_TO_RAD*10*Math.round(a.getYHeadRot()/10f);}
    void animate(float t,float speed,boolean seated){
        root.getAllParts().forEach(ModelPart::resetPose);
        if(Config.still.get())t=0;
        var head=root.getChild("head");
        head.zRot=kind==0?.21f:0;
        if(kind==1)head.yRot=.1745f*Math.round(3*Math.sin(t/42));
        if(kind==5)root.getChild("body").xRot=.59f;
        if(kind==2)root.getChild("bell").xRot=.21f*Mth.sin(t*.098f);
        for(int s:new int[]{-1,1}){
            var l=root.getChild("leg"+s);var a=root.getChild("arm"+s);
            float stride=s*speed*Mth.sin(t*Mth.TWO_PI/(kind==0?40:kind==2?64:kind==4?14:30));
            l.xRot=seated?-1.484f:stride*(kind==0?.244f:kind==2?.157f:.5f);
            a.xRot=-l.xRot;
            if(kind==0)root.getChild("veil").xRot=.09f+.065f*Mth.sin(t/31);
            if(kind==2){
                root.getChild("horn"+s).zRot=.42f*s;
                root.getChild("yoke"+s).xRot=.04f*Mth.sin(t/13);
                head.xRot=.08f*Mth.sin(t/31);
            }
            if(kind==4)root.getChild("blade"+s).zRot=s*(.28f+.06f*Mth.sin(t/12));
            if(kind==7)root.getChild("mantle").xRot=.13f+.06f*Mth.sin(t/39);
            if(kind==1&&s==1){
                float movement=view!=null&&view.route()==4&&!view.closed()?Mth.sin(t*.157f):ticks-imitate<18?Mth.sin((ticks-imitate)*.1745f):0;
                a.xRot=-.262f-1.1f*Math.max(0,movement);
                if(view!=null&&view.ending()==4){a.zRot=2.64f+.22f*Mth.sin(t*.11f);a.xRot=-.3f;}
            }
            if(kind==3){a.xRot=-1.2f;a.zRot=s*.7f;root.getChild("sign").y+=Mth.sin(t/25)*1.2f;}
            if(kind==4){a.yRot=s*.785f;a.xRot=.35f;}
            if(kind==5)root.getChild("ear"+s).zRot=s*(.22f+.21f*Mth.sin(t*.08f));
            if(kind==7){
                float k=(t%400);float progress=Mth.clamp(Math.min(k,400-k)/160f,0,1);
                a.xRot=s==1?-1.8f*progress:-.2f;
                var hand=root.getChild("hand"+s);hand.xRot=a.xRot-.28f;
                hand.y=a.y+Mth.cos(a.xRot)*25;hand.z=Mth.sin(a.xRot)*25;
            }
        }
    }
    public void renderToBuffer(PoseStack pose,VertexConsumer buf,int light,int overlay,float r,float g,float b,float alpha){
        root.render(pose,buf,light,overlay,r,g,b,alpha*opacity);
    }
    // The older local models remain only for unregistered atmospheric silhouettes.
    static void accents(Actor a,float yaw,float dt,PoseStack ps,MultiBufferSource b,float alpha){
            if(a.kind==13&&(a.motion()==2||a.motion()==3)){
                for(int j=0;j<7;j++){
                    double u=j*Math.PI*2/7+(a.tickCount+dt)*.034;
                    rect(ps,b,new Vec3(Math.cos(u)*2,1.6+.34*Math.sin(u*3),Math.sin(u)*2),.24,.07,.17,j%2==0?0xffcd84:0xc9a6cd,alpha*.83f);
                }
            }
            if(a.kind==7&&a.motion()>0){
                float k=Math.min(1,(a.poseTicks+(a.motion()-2)*80)/160f);
                for(int j=-2;j<=2;j++){
                    double y=1+(2-Math.abs(j))*k;
                    rect(ps,b,new Vec3(j*1.1,1+y,2),1,y*2,.5,0x8a5854,alpha*k*.7f);
                }
            }
            if(a.kind==8&&a.motion()>=0){
                String mark=new String[]{"·","?","!","+","×"}[Mth.clamp(a.motion(),0,4)];
                ps.pushPose();ps.translate(0,1.76,0);ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());ps.translate(0,0,.34);ps.scale(-.048f,-.048f,.048f);
                mc.font.drawInBatch(mark,-mc.font.width(mark)/2f,-4,0xff16121c,false,ps.last().pose(),b,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0,0xf000f0);ps.popPose();
            }
            if(a.kind==2){
                ps.pushPose();ps.mulPose(Axis.YP.rotationDegrees(-yaw));
                for(int j=0;j<(Config.lite.get()?2:6);j++){
                    Vec3 q=new Vec3((j%2-.5)*1.45,.88,-2-j*1.75);
                    float f=alpha*.66f;
                    rect(ps,b,q,.86,.8,1.28,0xd6cbb8,f);
                    rect(ps,b,q.add(0,.22,.68),.53,.56,.5,0x9b8671,f);
                    for(int s:new int[]{-1,1})for(int z:new int[]{-1,1})
                        rect(ps,b,q.add(.28*s,-.6,.41*z+.11*Math.sin(a.tickCount*.15+j)*s*z),.16,.61,.16,0x4e4346,f);
                }
                ps.popPose();
            }
    }
    static boolean witness;
    static Vec3 spot,grass;
    static int seen,retreat,last=-1,growth,imitate=-1000;
    static Vec3 lake;
    static final Deque<Integer> gestures=new ArrayDeque<>(3);
    static void reset(){witness=false;spot=grass=lake=null;seen=retreat=growth=0;gestures.clear();imitate=-1000;}
    static void figure(PoseStack ps,MultiBufferSource buffers,int i,Vec3 at,float alpha,float scale,float speed,boolean sit){
        var m=CACHE.computeIfAbsent(i,Puppet::new);
        Vec3 dir=mc.player.position().subtract(at);
        ps.pushPose();ps.translate(at.x,at.y,at.z);
        ps.mulPose(Axis.YP.rotation((float)Math.atan2(-dir.x,-dir.z)));
        ps.scale(scale,-scale,scale);ps.translate(0,-1.5,0);
        m.animate(ticks,speed,sit);
        m.root.render(ps,buffers.getBuffer(RenderType.entityTranslucent(m.texture)),0xf000f0,OverlayTexture.NO_OVERLAY,1,1,1,Mth.clamp(alpha,0,1));
        ps.popPose();
    }
    static final ModelPart BOX=box();
    static ModelPart box(){
        var mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("block",CubeListBuilder.create().texOffs(0,0).addBox(-8,-8,-8,16,16,16),PartPose.ZERO);
        return LayerDefinition.create(mesh,128,128).bakeRoot();
    }
    static void rect(PoseStack ps,MultiBufferSource b,Vec3 q,double w,double h,double z,int color,float alpha){
        ps.pushPose();ps.translate(q.x,q.y,q.z);ps.scale((float)w,(float)h,(float)z);
        BOX.render(ps,b.getBuffer(RenderType.entityTranslucent(Content.id("textures/entity/projection.png"))),0xf000f0,OverlayTexture.NO_OVERLAY,
          ((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,Math.min(1,alpha));ps.popPose();
    }
    static Vec3 ground(Vec3 q){
        var p=BlockPos.containing(q);
        if(!mc.level.hasChunkAt(p))return null;
        int y=mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ());
        return new Vec3(q.x,y,q.z);
    }
    @SubscribeEvent public static void distance(ViewportEvent.RenderFog e){
        if(view==null||view.route()<0&&view.dream()<0&&!view.sealed()||e.getMode()!=FogRenderer.FogMode.FOG_TERRAIN||e.getCamera().getFluidInCamera()!=net.minecraft.world.level.material.FogType.NONE)return;
        float far=Math.min(e.getFarPlaneDistance(),view.sealed()?17:view.dream()>=0?new float[]{55,14,67}[view.dream()]:new float[]{93,36,65,69,55,92}[view.route()]);
        e.setNearPlaneDistance(far*(view.route()==4?.14f:.38f));e.setFarPlaneDistance(far);e.setCanceled(true);
    }
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e){
        if(view==null)return;
        if(view.sealed()&&!Corrosion.film()||view.dream()>=0||view.route()>=0){
            int c=view.sealed()&&!Corrosion.film()?0:view.dream()>=0?new int[]{0xf2cdba,0x140f1e,0xa177e1}[view.dream()]:new int[]{0x75aee8,0xe9dcac,0x9799a7,0x872a37,0xe9e7e0,0x75aee8}[view.route()];
            e.setRed((c>>16)/255f);e.setGreen(((c>>8)&255)/255f);e.setBlue((c&255)/255f);
        }else if(mc.level!=null&&mc.level.dimension()==net.minecraft.world.level.Level.OVERWORLD&&view.phase()>=1&&view.decay()>0){
            int c=com.gitst.bloodsky.campaign.Patina.sky(Corrosion.stage,0,0xbac9de);
            float k=(float)Math.min(.95,Math.max(0,Corrosion.stage-1)*.1);
            float sun=.2f+.8f*mc.level.getSkyDarken((float)e.getPartialTick());
            e.setRed(Mth.lerp(k,e.getRed(),sun*(c>>16&255)/255f));
            e.setGreen(Mth.lerp(k,e.getGreen(),sun*(c>>8&255)/255f));
            e.setBlue(Mth.lerp(k,e.getBlue(),sun*(c&255)/255f));
        }
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||view==null||mc.player==null||view.phase()<1&&!mc.player.isCreative())return;
        var cam=e.getCamera().getPosition();var ps=e.getPoseStack();var b=mc.renderBuffers().bufferSource();
        var p=mc.player.position();Vec3 dir=mc.player.getLookAngle().multiply(1,0,1).normalize();
        int dim=view.route();
        if(dim<0&&mc.level.dimension()!=net.minecraft.world.level.Level.OVERWORLD)return;
        boolean step=last!=ticks;last=ticks;
        if(step&&(event==28||dim==4)){
            if(mc.player.swinging&&mc.player.swingTime==1){
                if(gestures.size()>=3)gestures.removeFirst();
                gestures.addLast(ticks+30);
            }
            if(!gestures.isEmpty()&&gestures.peekFirst()<=ticks)imitate=gestures.removeFirst();
            if(event==28&&age==30)imitate=ticks;
        }
        float fade=Math.min(1,routeAge/40f);
        ps.pushPose();ps.translate(-cam.x,-cam.y,-cam.z);
        if(dim<0&&view.phase()<10&&view.intro()){
            if(view.phase()==3&&view.gates()[0]!=0)rect(ps,b,BlockPos.of(view.gates()[0]).getCenter().add(3,1,2),1,3,.1,0x554256,.24f);
        }
        if(dim<0&&view.phase()==10&&view.elapsed()+elapsed<320){
            Vec3 center=BlockPos.of(view.gates()[0]).getCenter().add(0,4,12);
            float k=Math.min(1,(view.elapsed()+elapsed)/120f);
            for(int j=-2;j<=2;j++){
                Vec3 at=center.add(j*(6-3*k),Math.abs(j)*3*(1-k),0);
                for(int a:new int[]{-1,1})rect(ps,b,at.add(a,0,0),.22,4,.22,0xffdab2,.5f*k);
                rect(ps,b,at.add(0,2,0),2.2,.22,.22,0xffdab2,.5f*k);
            }
            rect(ps,b,center.add(0,4-k*8,1),3,3,.5,0xffb972,.78f*(1-k));
        }
        if(dim==2&&view.signed()){
            var text=ComponentLabel.name();ps.pushPose();ps.translate(78.5,98.54,-4.13);ps.scale(-.012f,-.012f,.012f);
            mc.font.drawInBatch(text,-mc.font.width(text)/2f,0,0xfff0e2bd,false,ps.last().pose(),b,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0,0xf000f0);ps.popPose();
        }
        if((dim==2||dim==3)&&view.phase()<10){
            Vec3 q=dim==2?new Vec3(102,60,31):new Vec3(8,55,-58);
            float assembly=Mth.clamp((ticks%400-160)/80f,0,1);
            if(Config.still.get())assembly=1;
            if(assembly>0){
                for(int s:new int[]{-1,1})rect(ps,b,q.add(29+s*7,38+8*assembly,0),4,16*assembly,4,0x803947,.56f*fade);
                if(assembly>.8)rect(ps,b,q.add(29,54,0),18,4,4,0x803947,.56f*fade);
            }
            if(!Config.lite.get())figure(ps,b,7,q,fade*.44f,16,0,false);
            else{rect(ps,b,q.add(0,50,0),20,85,7,0x423b48,fade*.5f);rect(ps,b,q.add(0,101,0),15,18,8,0x423b48,fade*.5f);}
        }
        if(dim==4&&view.phase()<10){

            if(!view.closed())for(int j=0;j<Math.min(3,routeAge/40);j++)rect(ps,b,new Vec3(-3+j,97.45,3),.8,.9,.8,0xb7aea0,.65f);
        }
        if((dim==3||dim==4)&&routeAge<260&&view.phase()<10){
            Vec3 at=dim==4?new Vec3(-3,97.25,-3):new Vec3(3,97.25,14);
            figure(ps,b,8,at,Math.min(fade,(260-routeAge)/40f),1,0,false);
            String mask=routeAge<80?"....../....../....../..##../..##..":routeAge<140?".###../....#./..##../....../..#...":routeAge<180?"..##../..##../..##../....../..##..":dim==3?"..#.../..#.../#####./..#.../..#...":"#...#./.#.#../..#.../.#.#../#...#.";
            String[] rows=mask.split("/");
            for(int y=0;y<rows.length;y++)for(int x=0;x<6;x++)if(rows[y].charAt(x)=='#')rect(ps,b,at.add((x-2)*.06,1.88-y*.06,.32),.055,.055,.06,0x171622,fade);
        }
        if(view.ending()==2&&dim<0&&mc.level.getDayTime()%24000>11200&&mc.level.getDayTime()%24000<13400){
            if(step&&ticks%60==0){
                lake=null;
                for(int a=0;a<32&&lake==null;a++){
                    Vec3 q=ground(p.add(Math.cos(a*.196)*22,0,Math.sin(a*.196)*22));
                    if(q!=null&&mc.level.getFluidState(BlockPos.containing(q).below()).is(net.minecraft.tags.FluidTags.WATER)){
                        Vec3 bank=ground(q.add(p.subtract(q).normalize().scale(2)));
                        if(bank!=null)lake=bank;
                    }
                }
            }
            if(lake!=null)figure(ps,b,0,lake,.7f,1,0,true);
        }
        if(view.ending()==4&&(dim==5||dim<0))figure(ps,b,1,dim<0?BlockPos.of(view.gates()[0]).offset(3,1,3).getCenter().add(0,-.5,0):new Vec3(512,97,1),fade*.8f,1,0,false);
        if(event>=0&&Config.visual.get()>0)illusion(ps,b,p,dir);
        ps.popPose();b.endBatch();
    }
    static final class ComponentLabel {static String name(){return tr("nullsky").getString();}}
    static void illusion(PoseStack ps,MultiBufferSource b,Vec3 p,Vec3 dir){
        float f=Config.visual.get().floatValue()*Mth.clamp(Math.min(age,Story.SECONDS[event]*20-age)/40f,0,1);
        double k=Config.still.get()?.5:(double)age/(Story.SECONDS[event]*20);
        Vec3 q=target.getCenter(),sky=q.add(0,21,-45);
        switch(event){

            case 5 -> {rect(ps,b,q.add(0,1,0),.63,.65,.1,0xffdc59,f);rect(ps,b,q,.1,1.5,.1,0x527243,f);}
            case 6,19,24,28 -> {

                Vec3 at=q.add(event==19?-20+k*40:0,event==28?1:0,15);
                for(int j=0;j<(Config.lite.get()?2:4);j++){
                    var a=at.add(-2-j*2,0,j);
                    rect(ps,b,a,1.6,.85,.8,0xb1a58d,.62f*f);
                    rect(ps,b,a.add(.76,.52,-.25),.6,.6,.6,0x63545a,.75f*f);
                    for(int s:new int[]{-1,1})rect(ps,b,a.add(.52*s,-.57,0),.2,.6,.3,0x403749,.72f*f);
                }
            }
            case 10 -> {for(int j=0;j<12;j++)rect(ps,b,q.add(4*Math.sin(j*7),2+j%4,3*Math.cos(j*4)),.04,.39,.04,0x9fcbdd,.62f*f);}
            case 11 -> rect(ps,b,q.add(k-.5,.5,0),1,2,.25,0x704938,.74f*f);
            case 12 -> rect(ps,b,q,1.01,1.01,1.01,0x11101b,.15f*f);
            case 16 -> {for(int j=0;j<3;j++)figure(ps,b,3,q.add(j*4,0,12),.43f*f,1,0,false);}
            case 18 -> {rect(ps,b,q.add(4,0,3),1,.65,2,0xeee6d9,.84f*f);rect(ps,b,q.add(4,1.5,4),1.5,1.5,.1,0x829bad,.64f*f);}
            case 20 -> rect(ps,b,q.add(0,.08,0),.7,.02,.5,0x392431,.55f*f);
            case 21 -> figure(ps,b,0,q.add(0,-.4,-.6),f*.75f,.3f,0,false);
            case 22 -> rect(ps,b,sky.add(0,-17,0),82,15,3,0xffe9bf,.35f*f);
            case 23 -> {for(int j=0;j<6;j++)rect(ps,b,sky.add(j*8-24,15-19*k,j%3),11,5,11,0xcabbb6,.52f*f);}
            case 27 -> {for(int j:new int[]{-1,1})rect(ps,b,sky.add(j*17,12,0),4,80,5,0x3c3541,.68f*f);rect(ps,b,sky.add(0,51,0),38,4,5,0x3c3541,.68f*f);rect(ps,b,sky.add(k*4,12,0),2,73,1,0xffeece,.44f*f);}
        }
    }
}
