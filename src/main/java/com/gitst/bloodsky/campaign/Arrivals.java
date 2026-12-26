package com.gitst.bloodsky.campaign;

/** Requests are monotonic. Rolling back the admin clock must not roll another chance or duplicate a gate. */
public final class Arrivals {
    public static final int[] EARLY={1,3,5,8,11};
    public static final int PREPARE_AT=12000; // start before players can skip the night
    public int rolled,requested;
    public int required(int day,long remaining){
        int mask=requested;
        for(int i=0;i<5;i++)if(day>EARLY[i]||day==EARLY[i]&&remaining<=PREPARE_AT)mask|=1<<i;
        return mask&31;
    }
    public static int altitude(int high,int max,int i){
        int y=high+new int[]{29,34,39,43,48}[i];
        return y+27<max?y:high+14+27<max?high+14:-1;
    }
    public boolean poll(int day,java.util.function.BooleanSupplier chance){
        int old=rolled,prior=requested;
        for(int i=0;i<5;i++){
            int bit=1<<i;
            if(day<EARLY[i])continue;
            if(day>EARLY[i]||((rolled&bit)==0&&chance.getAsBoolean()))requested|=bit;
            rolled|=bit;
        }
        return old!=rolled||prior!=requested;
    }
    public boolean wants(int i){return (requested&(1<<i))!=0;}
    public int pending(int ready){return requested&~ready&31;}
}
