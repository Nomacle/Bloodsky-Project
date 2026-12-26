package com.gitst.bloodsky.campaign;

import java.util.*;

import java.util.random.RandomGenerator;

/** One timeline per Overworld. Times are active ticks except the sun and the sleep calendar. */
public final class Story {
    public static final String[] WORLDS={"the_meadow","the_interior","the_archive","the_red","null"};
    public static final String[] STONES={"hour_stone","echo_stone","name_stone","distance_stone","absence_stone"};
    public static final String[] EVENTS=("silence footsteps knock breathing missing_stars wrong_direction observer echo someone_mining empty_music suspended_rain closed light_failure distant_bell goodnight the_second_sun the_empty_village wrong_sunrise the_house the_procession someone_slept_here the_photograph midnight_noon the_falling_sky the_great_silence the_moon_is_watching the_missing_day the_arrival bloodsky").split(" ");
    public static final int[] SECONDS={18,4,5,8,14,12,7,4,9,7,6,5,8,7,3,55,60,60,75,40,20,45,25,80,90,80,40,110,20};
    public Telephone line=new Telephone();
    public boolean sampleSign,sampleKey;
    public int version=6,phase,stones,deferredStones,memories,ending,desk,highest;
    public long now,changed,phone=-1,note=-1,flowerAt=-1,secretDay=-1;
    public boolean signed,closed,cured,secret;
    public Map<String,Person> players=new HashMap<>();
    public static final class Person {
        public EventDirector director=new EventDirector();
        public int discovered,observed,encounters,chapters,relics,insights,extension;
        public boolean dreamTrial,commandDream;
        public int duration=600, witnessed;
        public int rememberSite,seenSites;
        public long familiarSpot;
        public boolean claimDream(int bit){if(bit<0||bit>=6||dreamTrial||(relics&(1<<bit))!=0)return false;relics|=1<<bit;return true;}
        public String origin="minecraft:overworld",exitWorld="minecraft:overworld";
        public long bed;
        public int plot=-1,dreamTicks,blackTicks,oldMode=-1;
        public long pillow;
        public boolean lost;
        public boolean intro,raised,visited,preview;
        public int page,presence,familiarity,habits,investigated,trade,moon,route=-1,claimed,pending,nightmare=-1,lastDream=-1;
        public long day=-1,lastNight=-10,slept=-1,returnPos,base,waitUntil,rest,pulse,immune,lastWake=-10000;
        public float yaw,pitch,sleepYaw,sleepPitch;
        public String decor="oak_planks";
        public long[] repeat=new long[29];
        public int limit(){return Math.max(100,Math.min(12000,duration))+Math.min(100,Math.max(0,extension));}
        public boolean stayInDream(){if(dreamTicks>=limit())return false;dreamTicks++;return true;}
        public boolean explored(){if(blackTicks<600){blackTicks++;return false;}blackTicks=0;return true;}
        public void habit(long today,int bit){
            if(day!=today){day=today;habits=trade=investigated=0;}
            if(bit==0 && investigated<3){investigated++;presence=Math.min(100,presence+5);}
            if(bit>0 && (habits&bit)==0 && Integer.bitCount(habits)<3){habits|=bit;familiarity=Math.min(100,familiarity+5);}
        }
        public void cancel(long time){nightmare=-1;rest=Math.max(rest,time+2400);}
        public boolean award(int slot,boolean fits){
            int bit=1<<slot;
            if((claimed&bit)!=0)return false;
            if(fits){claimed|=bit;pending&=~bit;}else pending|=bit;
            return fits;
        }
    }
    public Person person(String key){return players.computeIfAbsent(key,k->new Person());}
    public int count(){return Integer.bitCount(stones&31);}
    public int fracture(){return cured||phase<3?0:phase==3?15:80-10*count();}
    public void advance(int n){phase=n;changed=now;}
    public boolean tick(long sun){
        if(phase==0)return false;
        now++;
        if(phase==1 && now>=1200){advance(2);return true;}
        if(phase==2 && now>=48000 && (sun>=11500&&sun<=13000||now>=54000)){advance(3);return true;}
        return false;
    }
    public Story rehearsal(int i,long time){
        Story copy=new Story();copy.phase=4+i;copy.stones=(1<<i)-1;copy.desk=desk;
        copy.now=time;if(i==3)copy.note=time;if(i==0)copy.line.ring(time);
        return copy;
    }
    public boolean answer(){
        line.ring(now);if(!line.answer(now))return false;
        phone=now;return true;
    }
    public boolean open(int i){return i>=0&&i<5&&phase>=4+i&&!cured;}
    public boolean ready(int i){
        return switch(i){
            case 0 -> phone>=0 && now-phone>=120;
            case 1 -> true;
            case 2 -> signed;
            case 3 -> note>=0 && now-note>=240;
            case 4 -> closed;
            default -> false;
        };
    }
    public boolean collect(int i,double distanceSquared){
        return collect(i,distanceSquared,false);
    }
    private boolean collect(int i,double distanceSquared,boolean authorized){
        if(!open(i)||!authorized&&!ready(i)||distanceSquared>25||phase!=4+i||stones!=(1<<i)-1)return false;
        stones|=1<<i;
        while(count()<5&&(deferredStones&(1<<count()))!=0){int bit=1<<count();stones|=bit;deferredStones&=~bit;}
        advance(4+count());return true;
    }
    /** Administrative milestones use the same ordered collection gate as regular play. */
    public boolean supply(int i){
        if(i<0||i>4||ending!=0||cured||phase>4+i||stones!=(1<<i)-1)return false;
        if(phase<4+i)advance(4+i);
        if(i==0){phone=Math.max(0,now-120);line.picked=phone;}
        if(i==2)signed=true;
        if(i==3)note=Math.max(0,now-240);
        if(i==4)closed=true;
        return collect(i,0,true);
    }
    public void repair(){
        stones=(stones|deferredStones)&31;deferredStones=0;memories&=31;
        if(cured||ending!=0){stones=31;cured=true;}
        if(stones==31){
            int stage=ending!=0?(secret?12:11):cured?10:9;
            if(phase!=stage)advance(stage);
        }
        else if(!cured&&ending==0){
            int i=0;while((stones&(1<<i))!=0)i++;
            deferredStones=stones&~((1<<i)-1);stones&=(1<<i)-1;
            if((i>0||phase>=4)&&phase!=4+i)advance(4+i);
        }
    }
    public boolean remember(int i){
        if(!open(i)||(memories&(1<<i))!=0)return false;
        memories|=1<<i;return true;
    }
    public boolean ritual(){
        if(stones!=31||cured||phase!=9)return false;
        cured=true;advance(10);return true;
    }
    public boolean choose(int n,boolean authorized){
        if(!cured||ending!=0||n<1||n>4||!authorized||n==4&&highest<75)return false;
        ending=n;advance(11);if(n==1)flowerAt=now+480000;return true;
    }
    public boolean epilogue(long day){
        if(ending==0||memories!=31||secret)return false;
        secret=true;advance(12);secretDay=day+1;return true;
    }
    public double chance(Person p,double intensity,boolean anchor){
        return (.04+.0008*p.presence+.0004*fracture())*intensity*(anchor?.5:1);
    }
    public int dream(Person p,long night,double chance,RandomGenerator rng){
        if(cured||phase<1||night-p.lastNight<1||p.slept==night)return -1;
        p.slept=night;
        if(rng.nextDouble()>=chance)return -1;
        int id=rng.nextInt(p.lastDream<0?3:2);
        if(p.lastDream>=0&&p.lastDream<3&&id>=p.lastDream)id++;
        p.lastNight=night;return p.lastDream=id;
    }
}
