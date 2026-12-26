package com.gitst.bloodsky.campaign;

/** Active time and the sun are independent. Skipped nights advance the calendar. */
public final class Rhythm {
    public static final long LIMIT=19L*24000;
    public long elapsed,lastSky=-1,lastTick=-1;
    public int day=1,restoration;
    public boolean pending,sealed;
    public void migrate(long now,boolean cured){
        elapsed=Math.min(LIMIT,Math.max(now,(day-1L)*24000+now%24000));
        pending=!cured&&elapsed>=LIMIT;
        day=(int)Math.min(20,1+elapsed/24000);
    }
    public void start(long now,long sky){
        day=1;elapsed=0;lastTick=now;lastSky=sky;pending=sealed=false;restoration=0;
    }
    public boolean skip(int target,long now,long sky){
        if(sealed||pending||target<1||target>20)return false;
        elapsed=(target-1L)*24000;day=target;lastTick=now;lastSky=sky;
        sealed=day==20;return true;
    }
    public boolean advance(long now,long sky){
        if(pending||sealed)return false;
        if(lastTick<0){lastTick=now;lastSky=sky;}
        // Charge a skipped night once. Frozen daylight still consumes active play time.
        long delta=Math.max(Math.max(0,now-lastTick),Math.max(0,sky-lastSky));
        lastTick=now;lastSky=sky;
        int before=day;elapsed+=Math.min(LIMIT-elapsed,delta);
        day=1+(int)(elapsed/24000);sealed=elapsed>=LIMIT;
        return day!=before;
    }
    public long left(){return Math.max(0,LIMIT-elapsed);}
    public int corruption(){return pending?0:Math.max(0,1+(int)(elapsed*99/LIMIT)-restoration);}
    public double intensity(){return Math.min(2.3,.55+.115*(day-1));}
    public int tier(){return day<2?0:day<3?1:day<6?2:day<11?3:day<16?4:5;}
    public int silhouette(){return day<2?0:day<=4?2+day:day<=7?day*3:day<=10?day*4:day<=15?day*5:82;}
    public int visual(){return sealed?20:pending?0:Math.max(0,Math.min(19,day)-restoration/5);}
    public static final class Collapse {
        public int age=-1;
        public boolean begin(boolean cured){if(cured||age>=0)return false;age=0;return true;}
        public boolean active(){return age>=0&&age<200;}
        public boolean step(){return active()&&++age==200;}
        public double shade(double tick,boolean wave){
            double f=Math.min(1,Math.max(0,tick/188));
            return Math.max(0,Math.min(1,f*f*(3-2*f)+(wave?.068*Math.sin(f*Math.PI*4)*Math.sin(f*Math.PI):0)));
        }
    }
    public static final class Hearing {
        public int wait,life,timbre;
        public boolean changed;
        public void sound(int type){
            if(life<=0)wait=40;
            life=200;timbre=type;changed=true;
        }
        public int step(){
            if(life<=0||--life==0)return 0;
            if(wait>0&&--wait>0)return 1;
            if(changed){changed=false;life=160;return 2;}
            return 3;
        }
    }
    public static final class Gaze {
        public int focus,flight;
        public void step(boolean seen,int limit){
            if(flight>0)flight++;
            else if(!seen)focus=0;
            else if(++focus>=limit)flight=1;
        }
    }
}
