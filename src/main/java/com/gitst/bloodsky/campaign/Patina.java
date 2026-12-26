package com.gitst.bloodsky.campaign;

/** Linear thresholds are applied to a continuous, repeatable field. Colors are NativeImage ABGR. */
public final class Patina {
    public static double clamp(double x){return Math.max(0,Math.min(1,x));}
    static double random(int x,int y,int seed){
        int n=x*374761393+y*668265263+seed*19417;
        n=(n^n>>>13)*1274126177;return ((n^n>>>16)&65535)/65535.;
    }
    static double blend(double a,double b,double f){return a+(b-a)*f;}
    static double noise(double x,double y,int seed){
        int u=(int)Math.floor(x),v=(int)Math.floor(y);x-=u;y-=v;
        x*=x*(3-2*x);y*=y*(3-2*y);
        return blend(blend(random(u,v,seed),random(u+1,v,seed),x),
            blend(random(u,v+1,seed),random(u+1,v+1,seed),x),y);
    }
    public static double field(double x,double y,int seed){
        return clamp(.5+1.52*(.56*noise(x*3,y*3,seed)+.28*noise(x*7,y*7,seed+4)+.16*noise(x*21,y*21,seed+1)-.5));
    }
    public static double sun(double x,double y){
        double rim=(x-.334)*2.1+(y-.5)*.55;
        return .025+.95*clamp(rim+.26*(field(x*3,y*3,13)-.5)+.09*Math.sin(29*y+8*x));
    }
    public static int level(int stage){return stage<3?0:stage<6?1:stage<10?2:stage<14?3:stage<19?4:5;}
    public static double cover(int stage){return stage<5?0:stage>=17?1:stage<8?.06+(stage-5)*.05:.28+.08*(stage-8);}
    public static int fade(int abgr,double amount){
        if(amount<=0)return abgr;
        double f=1-clamp(amount);
        return abgr&0xff000000|(int)((abgr>>16&255)*f)<<16|(int)((abgr>>8&255)*f)<<8|(int)((abgr&255)*f);
    }
    public static int pixel(int abgr,int level,double mask){
        if(level==0)return abgr;if(level>=5)return abgr&0xff000000;
        double cut=switch(level){case 1->.10;case 2->.29;case 3->.50;default->.81;};
        double f=clamp((cut-mask)*6+.5);
        return fade(abgr,f*(.62+.085*level)+.009*level);
    }
    public static int sky(double stage,double altitude,int original){
        int[] anchors={1,3,5,10,15,19,20};
        int[] low={original,0xf4b9bd,0xf09989,0xd6493c,0x84252b,0x320d14,0};
        int[] high={original,0xa38abe,0xc87683,0x9e2234,0x410e1b,0x09030a,0};
        int i=0;while(i<5&&stage>anchors[i+1])i++;
        double f=clamp((stage-anchors[i])/(anchors[i+1]-anchors[i]));
        return mix(mix(low[i],low[i+1],f),mix(high[i],high[i+1],f),Math.pow(clamp(altitude),.68));
    }
    public static int mix(int a,int b,double k){
        int c=0;for(int shift=0;shift<=16;shift+=8)c|=(int)Math.round(blend(a>>shift&255,b>>shift&255,k))<<shift;
        return c;
    }
}
