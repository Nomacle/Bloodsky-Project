package com.gitst.bloodsky.client;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.network.Link;
import com.gitst.bloodsky.campaign.Story;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
import static com.gitst.bloodsky.client.Client.*;

public class Journal extends Screen {
    int page,story,choice,hints,scroll,waiting,age,x,y,left,span,paper,art,high;
    boolean intro,confirmCycle;
    int textPages=1,rows;
    int flip,closing,direction;
    boolean opening;
    static void picture(GuiGraphics g,String key,int x,int y,int w,int h,int u,int v){
        g.blit(Content.id("textures/gui/"+key+".png"),x,y,w,h,0f,0f,u,v,u,v);
    }
    final class InkButton extends Button {
        InkButton(int x,int y,int w,String label,Runnable action){
            super(x,y,w,14,tr(label),b->action.run(),DEFAULT_NARRATION);
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
            int a=getX(),b=getY(),end=a+getWidth();boolean focus=isHoveredOrFocused()&&active;
            if(focus)g.fill(a+3,b+13,end-3,b+14,0xff923d31);
            float scale=Math.min(1,(getWidth()-4f)/Math.max(1,font.width(getMessage())));
            g.pose().pushPose();g.pose().translate(a+getWidth()/2f,b+8,0);g.pose().scale(scale,scale,1);
            g.drawString(font,getMessage(),-font.width(getMessage())/2,-4,focus?0xff9c302b:active?0xff412b24:0xff9c795a,false);g.pose().popPose();
        }
    }
    static final int INK=0x332523;
    Journal(int start){
        super(tr("title"));page=start;intro=start<=2;opening=true;
        story=Math.max(0,view.phase()-1);
    }
    void page(int i){
        confirmCycle=false;direction=i<page?-1:1;flip=Config.still.get()?0:13;page=i;scroll=0;waiting=0;
        if(i>2)intro=false;
        if(saved(i))Link.ask(10,i);
        Audio.fx("page_turn",null);rebuildWidgets();
    }
    static boolean saved(int n){return n>=3&&n<=8||n==13||n>=16&&n<=39;}
    boolean known(int i){return (view.report().seen()&(1<<i))!=0||(view.report().pages()&32)!=0;}
    boolean visited(int i){return ((view.discovered()|view.report().pages())&(1<<i))!=0;}
    void button(int row,int col,int count,String label,Runnable action,boolean enabled){
        rows=Math.max(rows,row+1);
        int area=paper/2-24;
        int w=area/count;
        addRenderableWidget(new InkButton(left+w*col,y+high-27-row*16,w-1,label,action)).active=enabled&&waiting==0;
    }
    void go(int row,int col,int count,String label,int i){button(row,col,count,label,()->page(i),true);}
    void ask(int action,int val){if(action==1&&Aftermath.blockStart())return;waiting=80;Link.ask(action,val);rebuildWidgets();}
    public void ack(){if(waiting>0){waiting=0;rebuildWidgets();}}
    protected void init(){
        rows=0;paper=Math.min(364,width-10);high=Math.min(211,height-12);x=(width-paper)/2;y=(height-high)/2;
        art=paper/2-26;left=x+paper/2+12;span=paper/2-27;
        if(page==4){
            int[] to={5,18,6,7,23,38,8,13,39};
            String[] names={"doors","landscapes","stones","memories","beasts","sleepPages","return","options","ledger"};
            int line=Math.min(17,(high-47)/9);
            for(int j=0;j<to.length;j++){
                int target=to[j];
                addRenderableWidget(new InkButton(x+12,y+26+line*j,art,names[j],()->page(target)));
            }
            button(1,0,2,"prev",()->{story--;scroll=0;rebuildWidgets();},story>0);
            button(1,1,2,"next",()->{story++;scroll=0;rebuildWidgets();},story+1<view.phase());
            if(view.phase()>=10)go(0,0,2,"choice",10);
            else if(view.phase()<2)go(0,0,2,"leaf",3);
            else if(event>=0||Atmosphere.directed>=0)button(0,0,2,"inspect",()->ask(11,0),true);
            else go(0,0,2,"timeLeft",16);
            button(0,1,2,"close",this::onClose,true);return;
        }
        if(page>=18){
            if(page>18)go(0,0,3,"prev",page-1);
            go(0,1,3,"index",4);
            if(page<39)go(0,2,3,"next",page+1);
            return;
        }
        if(page==17){go(0,0,1,"back",16);return;}
        if(page==16){
            if(!view.pending())go(1,0,1,"events",17);
            if(view.pending())button(0,0,2,"startClock",()->ask(15,0),view.leader());
            else go(0,0,2,"back",4);
            button(0,1,2,"close",this::onClose,true);return;
        }
        if(page==15){
            button(0,0,2,"start",()->ask(1,0),true);button(0,1,2,"close",this::onClose,true);return;
        }
        if(intro){
            button(0,0,3,"prev",()->page(page-1),page>0);
            button(0,1,3,"skip",this::onClose,true);
            button(0,2,3,"next",()->{if(page==2){Link.ask(2,0);page(3);}else page(page+1);},true);
            return;
        }
        if(page==11){
            go(0,0,2,"back",10);button(0,1,2,"confirm",()->ask(7,choice),view.leader());return;
        }
        if(page==10&&view.ending()>0&&view.leader()&&mc.level.dimension()==net.minecraft.world.level.Level.OVERWORLD){
            button(1,0,1,confirmCycle?"confirm":"newCycle",()->{
                if(confirmCycle)ask(14,1);else{confirmCycle=true;scroll=0;rebuildWidgets();}
            },true);
        }
        if(page==10&&view.ending()==0){
            for(int i=1;i<=4;i++){int k=i;button(2-(i-1)/2,(i-1)%2,2,"end"+i,()->ask(6,k),view.leader()&&(i!=4||view.familiar()>=75));}
            go(0,0,1,"back",4);return;
        }
        if(page==13){
            for(int i=0;i<4;i++){
                int k=i;
                var setting=List.of(Config.still,Config.mute,Config.captions,Config.lite).get(i);
                button(2-i/2,i%2,2,"opt"+k+(setting.get()?"on":"off"),()->{setting.set(!setting.get());setting.save();rebuildWidgets();},true);
            }
            button(3,0,1,Config.pulse.get()?"pulseOn":"pulseOff",()->{Config.pulse.set(!Config.pulse.get());Config.pulse.save();rebuildWidgets();},true);
            go(0,0,2,"back",4);button(0,1,2,"replay",()->{intro=true;Audio.play("yesterday");page(0);},true);return;
        }
        if(page==14){
            for(int i=0;i<3;i++){int k=i;button(2-i/2,i%2,2,"dream"+i,()->ask(12,k),true);}
            go(0,0,1,"back",4);return;
        }
        go(0,0,2,"index",4);
        button(0,1,2,"close",this::onClose,true);
        switch(page){
            case 3 -> button(1,0,1,"raise",()->ask(3,0),!view.raised()&&view.phase()<2);
            case 5,6 -> button(1,0,1,hints==0?"hint":"exact",()->{hints++;scroll=0;},view.elapsed()+elapsed>=1800&&view.phase()>=4&&view.phase()<=9);
            case 7 -> {
                button(1,0,2,"prev",()->{picture=(picture+4)%5;rebuildWidgets();},true);
                button(1,1,2,"next",()->{picture=(picture+1)%5;rebuildWidgets();},true);
                if(view.ending()>0&&view.memories()==31)button(2,0,1,"secret",()->{if(view.phase()==12)page(12);else ask(8,0);},true);
            }
            case 8 -> {
                button(1,0,2,"restore",()->ask(4,0),true);
                button(1,1,2,"travel",()->{Link.ask(5,0);minecraft.setScreen(null);},view.route()>=0);
                
            }
            case 9 -> button(1,0,1,"finish",()->ask(13,0),view.phase()==9&&(Config.still.get()||age>=60));
            case 12 -> {}
        }
    }
    public void tick(){
        if(closing>0){if(--closing==0)super.onClose();return;}
        if(flip>0)flip--;
        age++;
        if(page==9&&age%12==0&&age<=60&&!Config.still.get())Audio.fx("core_align",null);
        if(waiting>0&&--waiting==0||age==61||age+view.elapsed()==1801)rebuildWidgets();
        if(age%100==10&&waiting==0&&saved(page))Link.ask(10,page);
        if(page==3&&minecraft.player.getXRot()<-40&&!view.raised()&&view.phase()<2&&waiting==0)ask(3,0);
        if(minecraft.player.hurtTime>0||page==12&&age>=360)onClose();
    }
    public boolean isPauseScreen(){return false;}
    public void onClose(){
        if(closing>0)return;
        if(intro){Link.ask(2,0);Audio.fade(14);}
        else Link.ask(10,63);
        Audio.fx("book_close",null);
        if(Config.still.get()||minecraft.player==null||minecraft.player.hurtTime>0)super.onClose();
        else{closing=8;clearWidgets();}
    }
    public boolean mouseScrolled(double x,double y,double dy){scroll=Mth.clamp(scroll-(int)Math.signum(dy),0,textPages-1);return true;}
    @Override public boolean mouseClicked(double mx,double my,int b){
        if(b==0&&textPages>1&&mx>=left&&mx<left+span/2&&my>=y+7&&my<=y+25)
            return mouseScrolled(mx,my,mx<left+span/4?1:-1);
        return super.mouseClicked(mx,my,b);
    }
    public boolean keyPressed(int key,int scan,int mods){
        if(page>=18&&key==263&&page>18){page(page-1);return true;}
        if(page>=18&&key==262&&page<39){page(page+1);return true;}
        if(key==266||key==267)return mouseScrolled(0,0,key==266?1:-1);
        return super.keyPressed(key,scan,mods);
    }
    static Component route(int n){
        var p=mc.player;
        if(view.gates()[n]==0)return tr("preparing");
        BlockPos q=BlockPos.of(view.gates()[n]);
        double dx=q.getX()-p.getX(),dz=q.getZ()-p.getZ();
        String compass=new String[]{"E","SE","S","SW","W","NW","N","NE"}[Math.floorMod((int)Math.round(Math.atan2(dz,dx)*4/Math.PI),8)];
        if((view.report().sites()&(1<<n))==0)return tr("bearingHint",tr("route"+n),tr(compass),Math.max(25,25*Math.round(Math.hypot(dx,dz)/25.)));
        return tr("bearing",tr("route"+n),tr(compass),Math.round(Math.hypot(dx,dz)),q.getX(),q.getZ());
    }
    List<Component> body(){
        List<Component> out=new ArrayList<>();
        int count=Integer.bitCount(view.stones()),mem=Integer.bitCount(view.memories());
        if(page>=18&&page<=22){
            int i=page-18;
            if(!visited(i)){out.add(tr("unwritten"));out.add(route(i));}
            else{
                out.add(tr("route"+i));out.add(tr("worldLore"+i));out.add(tr("clue"+i));
                out.add(tr((view.stones()&(1<<i))!=0?"obtained":"seekingStone"));
            }
        }else if(page>=23&&page<=37){
            int i=page-23;
            if(!known(i))out.add(tr("unwritten"));
            else{
                out.add(Component.translatable("entity.bloodsky."+com.gitst.bloodsky.entity.Actor.NAMES[i]));
                out.add(tr("beast"+i));
            }
        }else if(page==38){
            int mask=(view.report().pages()&64)!=0?63:view.report().insights();
            if(mask==0)out.add(tr("sleepStart"));
            for(int i=0;i<6;i++)if((mask&(1<<i))!=0)out.add(tr("sleepNote"+i));
        }else if(page==39){
            out.add(tr("day",view.day()));
            long seconds=Math.max(0,view.left()-elapsed)/20;
            out.add(view.phase()>=10?tr("healed"):tr("deadline",seconds/60,seconds%60));
            out.add(tr("drift"+(view.phase()>=10?0:Math.min(3,view.decay()/25))));
            out.add(tr("ledgerCounts",count,mem,Integer.bitCount(view.report().sites())));
            for(String id:view.report().history()){
                for(var rule:com.gitst.bloodsky.campaign.EventDirector.RULES)if(rule.id().equals(id))out.add(tr("event"+rule.index()));
            }
            if(!view.report().debug().isEmpty()){out.add(tr("technical",view.phase()));out.add(Component.literal(view.report().debug()));}
        }
        switch(page){
            case 0,1 -> out.add(tr("intro"+page));
            case 2 -> out.add(tr("intro2"));
            case 3 -> out.add(tr(view.phase()>=2||view.raised()?"raised":"blank"));
            case 4 -> {
                out.add(tr("day",view.day()));out.add(tr("scene"+(story+1)));
                if(story==0)out.add(tr("intro0"));
                if(story>=4&&story<=8)out.add(tr("worldLore"+(story-4)));
                if(story==1)out.add(tr("raised"));
                if(story==3)out.add(tr("remember"));
                if(story==8)out.add(tr(view.phase()==9?"ritualSteps":"question"));
                if(story==10&&view.ending()>0)out.add(tr("ending"+view.ending()));
                if(story==11)out.add(tr("again"));
                out.add(tr("shortcut",Client.KEY.getTranslatedKeyMessage()));
            }
            case 5 -> {
                for(int i=0;i<5;i++)if(view.gates()[i]!=0||view.phase()>=(i==0?3:4+i)){
                    out.add(route(i));
                    if(view.gates()[i]!=0&&view.phase()<4+i)out.add(tr("locked"));
                }
                if(out.isEmpty())out.add(tr("raised"));else out.add(tr("ladder"));
            }
            case 6,9 -> {
                out.add(tr("count",count));
                if(count==5&&view.phase()==9){
                    if(mem<5)out.add(tr("portalWarning",5-mem));
                    out.add(tr("ritualSteps"));
                    if(view.gates()[0]!=0){
                        BlockPos core=BlockPos.of(view.gates()[0]).offset(0,1,-2);
                        out.add(Component.literal("X "+core.getX()+"  Y "+core.getY()+"  Z "+core.getZ()));
                    }else out.add(tr("preparing"));
                }else if(count<5){
                    out.add(tr("missingstone"));out.add(Component.translatable("item.bloodsky."+Story.STONES[count]));out.add(tr("clue"+count));
                }
                for(int k=0;k<5;k++){
                    out.add(Component.translatable("item.bloodsky."+Story.STONES[k]));
                    out.add(tr("route"+k).copy().append(" · ").append(tr((view.stones()&(1<<k))!=0?"obtained":visited(k)?"seekingStone":"unknown")));
                }
            }
            case 7 -> {out.add(tr("count",mem));out.add(tr((view.memories()&(1<<picture))!=0?"memo"+picture:"unknown"));}
            case 8 -> out.add(tr(view.route()>=0?"stand":"home"));
            case 10 -> {
                out.add(tr("anchorStory"));
                if(confirmCycle)out.add(tr("cycleWarning"));else if(view.ending()>0)out.add(tr("ending"+view.ending()));
                else {out.add(tr(view.leader()?"choose":"needleader"));out.add(tr("remain",5-mem));if(view.familiar()<75)out.add(tr("threshold",view.familiar()));}
            }
            case 11 -> {out.add(tr("ending"+choice));out.add(tr("remain",5-mem));}
            case 12 -> out.add(tr("again"));
            case 13 -> out.add(tr("options"));
            case 14 -> out.add(tr("dreams"));
            case 15 -> out.add(tr("offer"));
            case 17 -> {
                out.add(tr("events"));
                for(int i=0;i<Story.EVENTS.length;i++)if((view.observed()&(1<<i))!=0)out.add(tr("event"+i));
                if(view.observed()==0)out.add(tr("unwritten"));
            }
            case 16 -> {
                if(view.pending()){out.add(tr("legacy"));break;}
                out.add(tr("day",view.day()));
                long seconds=(Math.max(0,view.left()-(view.phase()>=10?0:elapsed))+19)/20;
                out.add(view.phase()>=10?tr("healed"):tr("deadline",seconds/60,seconds%60));
                if(view.phase()<10)out.add(tr("daysLeft",Math.max(0,20-view.day())));
                out.add(tr("decay",view.decay()));out.add(tr("count",count));
                out.add(tr("discovered",Integer.bitCount(view.discovered())));
                for(int i=0;i<5;i++)if((view.discovered()&(1<<i))!=0)out.add(tr("route"+i));
                if(view.phase()<3)out.add(tr("raised"));
                else if(view.phase()==3)out.add(route(0));
                else if(view.phase()<10)out.add(tr("clue"+count));
                else out.add(tr(view.ending()>0?"ending"+view.ending():"choose"));
            }
        }
        if((page==5||page==6)&&hints>0)out.add(tr((hints==1?"clue":"hint")+count));
        if(event==26)out.add(Component.literal("§m32 / 13 / 0000"));
        return out;
    }
    void draw(GuiGraphics g,int a,int b){
        if(page==4)return;
        if(page>=23&&page<=37){
            int i=page-23;
            if(known(i))picture(g,"folio/"+com.gitst.bloodsky.entity.Actor.NAMES[i],a,b,104,96,104,96);
            else picture(g,"folio/unknown",a,b,104,96,104,96);
            return;
        }
        if(page==6){
            for(int j=0;j<5;j++){
                int yy=b-5+j*22;
                g.renderItem(Content.item(Story.STONES[j]).getDefaultInstance(),a+12,yy);
                g.drawString(font,font.plainSubstrByWidth(tr("route"+j).getString(),art-33),a+32,yy+5,INK,false);
            }return;
        }
        if(page==39||page==38){picture(g,page==39?"folio/ledger":"folio/sleep",a,b,104,96,104,96);return;}
        if(page>=18&&page<=22){picture(g,visited(page-18)?"folio/place"+(page-18):"folio/unknown",a,b,104,96,104,96);return;}
        if(intro){picture(g,"plate"+page,a,b,104,96,104,96);return;}
        int k=Config.still.get()?100:age;
        g.fill(a+31,b+2,a+67,b+38,0xffa84940);
        for(int j=0;j<5;j++){
            double r=j*Math.PI*2/5;
            int px=a+41+(int)(35*Math.sin(r)),py=b+48-(int)(32*Math.cos(r));
            g.fill(px-1,py-1,px+17,py+17,0xff604039);g.fill(px+1,py+1,px+15,py+15,0xffc7b18c);
            if(page>=4&&page!=7&&(view.stones()&(1<<j))!=0&&(page!=9||k>=12*j))g.renderItem(Content.item(Story.STONES[j]).getDefaultInstance(),px,py);
        }
        if(page==16){
            int stop=a+Math.min(100,view.decay());g.fill(a,b+94,a+100,b+99,0xff947854);g.fill(a,b+94,stop,b+99,0xff953536);
        }
        if(page==12||page==7&&(view.memories()&(1<<picture))!=0||page==4&&story>=3){
            g.fill(a,b+24,a+102,b+91,0xff99b4be);g.fill(a,b+74,a+102,b+91,0xff859067);
            for(int i=0;i<6;i++)g.fill(a+14+i*5,b+47-i*4,a+83-i*5,b+76,i%2==0?0xff815543:0xff92614a);
            g.fill(a+37,b+59,a+49,b+76,0xff392831);g.fill(a+54,b+55,a+65,b+66,0xffefd08c);
            if(page==7)g.renderItem(Content.item(new String[]{"old_phone","school_desk","blank_sign","music_box","white_chair"}[picture]).getDefaultInstance(),a+11,b+66);
            if(page==12){
                g.fill(a+73,b+55,a+83,b+79,0xff56657c);g.fill(a+71,b+43,a+85,b+57,0xff513939);
                if(k>80){g.fill(a+72,b+48,a+84,b+56,0xffc49e79);g.fill(a+74,b+50,a+76,b+52,0xff38262a);g.fill(a+80,b+50,a+82,b+52,0xff38262a);}
            }
        }
    }
    public void render(GuiGraphics g,int mx,int my,float dt){
        g.fill(0,0,width,height,0x55120e17);
        boolean wide=true;
        float t=Config.still.get()?1:closing>0?(closing-dt)/8f:opening?Math.min(1,(age+dt)/20f):1;
        if(t<1){
            int fold=x+paper/2;
            float progress=(float)(.5-.5*Math.cos(Math.PI*t));
            int cw=Math.max(1,(int)(paper*.49f*(1-progress)));
            int sw=Math.max(1,(int)(paper*progress));
            picture(g,"spread",fold-sw/2,y,sw,high,300,180);
            picture(g,"cover",fold-cw/2,y,cw,high,150,180);
            return;
        }
        picture(g,wide?"spread":"leaf",x,y,paper,high,wide?300:150,180);
        int pageNo=intro?page+1:page-2;
        String num=intro?pageNo+" / 3":pageNo+" / 37";
        g.drawString(font,num,x+paper-16-font.width(num),y+13,0xff875544,false);
        if(page==4)g.drawString(font,tr("index"),x+18,y+13,INK,false);
        if(intro)g.drawString(font,font.plainSubstrByWidth(tr("sheet"+page).getString(),art),x+16,y+12,INK,false);
        g.enableScissor(x+8,y+9,x+paper/2-8,y+high-11);
        if(high>=136)draw(g,x+(paper/2-104)/2,y+Math.max(27,(high-96)/2));
        g.disableScissor();
        int step=font.lineHeight+3,top=y+29,bottom=y+high-30-(Math.max(1,rows)-1)*16;
        int capacity=Math.max(1,(bottom-top)/step);
        var lines=body().stream().flatMap(line->font.split(line,span-2).stream()).toList();
        textPages=Math.max(1,(lines.size()+capacity-1)/capacity);
        scroll=Mth.clamp(scroll,0,textPages-1);
        if(textPages>1){
            g.drawString(font,"<",left+2,y+13,INK,false);
            String mark=(scroll+1)+"/"+textPages;
            g.drawString(font,mark,left+span/4-font.width(mark)/2,y+13,INK,false);
            g.drawString(font,">",left+span/2-7,y+13,INK,false);
        }
        g.enableScissor(left,top,left+span,bottom);
        for(int r=0,index=scroll*capacity;r<capacity&&index<lines.size();r++,index++)
            g.drawString(font,lines.get(index),left,top+r*step,INK,false);
        g.disableScissor();
        super.render(g,mx,my,dt);
        if(flip>0){
            double f=Mth.clamp((13-flip+dt)/13.,0,1),angle=Math.PI*(.5-.5*Math.cos(Math.PI*f));
            int spine=wide?x+paper/2:x+5,extent=wide?paper/2-6:paper-10;
            int sign=wide?direction:1;
            int shadeWidth=(int)(Math.sin(angle)*14);
            if(shadeWidth>0)g.fill(spine-shadeWidth,y+6,spine+shadeWidth,y+high-9,0x39664432);
            for(int j=0;j<40;j++){
                double u=j/40.,v=(j+1)/40.;
                int a=spine+(int)(sign*extent*u*Math.cos(angle-.42*Math.sin(angle)*(1-u)));
                int b=spine+(int)(sign*extent*v*Math.cos(angle-.42*Math.sin(angle)*(1-v)));
                if(!wide&&f>.5)break;
                int lift=(int)(10*Math.sin(angle)*Math.sin(Math.PI*u));
                int lo=Math.min(a,b),hi=Math.max(a,b)+1;
                int shade=(int)(88*Math.sin(angle)*(.35+.65*Math.cos(u*Math.PI/2)));
                g.fill(lo+6,y+6,hi+6,y+high-2,(shade<<24)|0x352014);
                g.blit(Content.id("textures/gui/leaf.png"),lo,y+5-lift,hi-lo,high-10+lift, (float)(u*148),0,4,180,150,180);
                g.fill(lo,y+5-lift,hi,y+high-5,(shade<<24)|0x694837);
            }
        }
    }
}
