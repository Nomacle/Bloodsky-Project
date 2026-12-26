package com.gitst.bloodsky.campaign;

import java.util.*;
public final class Siting {
    public record Point(int x,int z){}
    // A disc containing four sites implies three other sites within its diameter of the newest.
    public static boolean allowed(List<Point> sites,int x,int z,int day){
        int nearby=0,region=0;
        for(var a:sites){
            long dx=x-a.x,dz=z-a.z,d2=dx*dx+dz*dz;
            if(d2<144L*144)return false;
            if(d2<=512L*512&&++nearby>=3)return false;
            if((a.x>>9)==(x>>9)&&(a.z>>9)==(z>>9)&&++region>=(day<4?1:day<10?2:3))return false;
        }
        return true;
    }
    public static boolean crossed(double lo,double hi,int block){return lo<block+.64&&hi>block+.36;}
    public static int[] search(int radius,java.util.function.BiPredicate<Integer,Integer> free){
        for(int r=0;r<=radius;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)
            if(Math.max(Math.abs(x),Math.abs(z))==r&&free.test(x,z))return new int[]{x,z};
        return null;
    }
}
