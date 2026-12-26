package com.gitst.bloodsky.campaign;

/** Administrative changes are monotone and use Story.collect + ritual. Never make the ending choice. */
public final class Milestones {
    public static boolean reach(Story s,int step){
        if(step<1||step>10||s.ending!=0||step<s.phase||s.cured||s.stones!=(1<<s.count())-1)return false;
        if(s.phase<Math.min(step,4))s.advance(Math.min(step,4));
        int target=Math.min(5,Math.max(0,step-4));
        while(s.count()<target)if(!s.supply(s.count()))return false;
        if(step==10&&!s.ritual())return false;
        return s.phase==step||step>=5&&s.phase>step&&s.phase<=9;
    }
    public static boolean granted(Story s,int stone){
        return stone>=0&&stone<5&&(s.stones&(1<<stone))!=0;
    }
    public static boolean give(Story s,int stone){
        return stone>=0&&stone<5&&!granted(s,stone)&&reach(s,stone+5);
    }
    public static boolean canStand(boolean crawling,boolean free){return crawling&&free;}
    public static boolean keepSeat(boolean passenger,boolean alive,boolean exists){return passenger&&alive&&exists;}
}
