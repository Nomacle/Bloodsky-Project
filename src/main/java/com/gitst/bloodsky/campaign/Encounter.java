package com.gitst.bloodsky.campaign;

/** Tick transitions are independent of rendering and network interpolation. */
public final class Encounter {
    public static int hostility(int day){return day<5?0:day<10?16:day<15?36:day<19?62:88;}
    public static boolean reached(double squared){return squared<=25;}
    public static boolean copying(int age){return age<200;}
    public static final class Smile {
        public static final int WATCH=0, APPROACH=1, RUN=2, REACH=3;
        public static final int APPROACH_TICKS=56;
        public int phase,age,contact=-1;
        public double pace(int offset){
            return (phase>=RUN?1.48:.48)+.025*(offset&3);
        }
        public int tick(boolean looking,double distanceSquared){
            if(phase<0||++age>=600||distanceSquared<=1)return phase=-1;
            if(contact<0&&looking)contact=age;
            if(contact<0)return phase=WATCH;
            if(age-contact<APPROACH_TICKS)return phase=APPROACH;
            if(phase==APPROACH)return phase=RUN;
            // Play the reaching animation once, even if the player moves away.
            return phase=phase==REACH||distanceSquared<=7.84?REACH:RUN;
        }
    }
}
