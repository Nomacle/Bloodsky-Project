package com.gitst.bloodsky.campaign;

/** The seed is the save's campaign identifier. No dimension seed is sent to the client. */
public final class Blight {
    private static double roll(int x,int y,int z,int seed){
        int a=x*73856093 ^ y*19349663 ^ z*83492791 ^ seed;
        a=(a^a>>>16)*0x7feb352d;a=(a^a>>>15)*0x846ca68b;
        return ((a^a>>>16)&0xffff)/65535.;
    }
    private static double smooth(double t){return t*t*(3-2*t);}
    static double noise(int x,int y,int z,int s,int size){
        int a=Math.floorDiv(x,size),b=Math.floorDiv(y,size),c=Math.floorDiv(z,size);
        double u=smooth(Math.floorMod(x,size)/(double)size),v=smooth(Math.floorMod(y,size)/(double)size),w=smooth(Math.floorMod(z,size)/(double)size);
        double total=0;
        for(int i=0;i<2;i++)for(int j=0;j<2;j++)for(int k=0;k<2;k++)
            total+=roll(a+i,b+j,c+k,s)*(i==0?1-u:u)*(j==0?1-v:v)*(k==0?1-w:w);
        return total;
    }
    public static int grade(int day,int seed,int x,int y,int z,int material){
        if(day<=3)return 0;if(day>=20)return 5;
        double region=.54*noise(x,y,z,seed,13)+.22*noise(x,y,z,seed+17,4)+.24*roll(x,y,z,seed^material);
        double threshold=.22+(day-4)*.043;
        double diff=threshold-region;
        if(day>=7&&diff>-.06&&roll(x,y,z,seed+89)<(day-5)*.017)return 5;
        return diff<0?0:diff<.085?1:diff<.165?2:diff<.25?3:diff<.374?4:5;
    }
    public static int symptoms(int day,int key){
        if(day<4)return 0;
        int visible=Math.floorMod(key,100)<Math.min(64,(day-3)*3)?1:0;
        int restless=Math.floorMod(Integer.rotateLeft(key,15),100)<Math.min(48,2+(day-4)*3)?2:0;
        return visible|restless;
    }
    /** Same seeds and spherical coordinates as Corrosion.faults, within a 23 degree cone. */
    public static boolean seesCrack(int day,double x,double y,double z){
        if(day<5||day>=20||y<=0)return false;
        for(int i=0;i<1+(day-5)*2/3;i++){
            double phi=.18+new java.util.Random(3731L+i*431).nextDouble()*1.1,theta=i*2.399+.28;
            if(y*Math.sin(phi)+Math.cos(phi)*(x*Math.cos(theta)+z*Math.sin(theta))>.92)return true;
        }
        return false;
    }
    public static double halo(double radius,int day){
        double r=Patina.clamp(radius);
        return (.57*Math.exp(-7.2*r*r)+.21*Math.exp(-2.9*r*r))*(1-smooth(r))*(1-Patina.clamp((day-1)/18.));
    }
    public static int ink(int c,int level,double u,double v,int seed){
        if(level==0)return c;if(level==5)return c&0xff000000;
        double f=Patina.field(u,v,seed);
        double cut=Math.abs(u-.5+.43*(v-.5)+.32*(Patina.field(u*1.6,v*1.6,seed+17)-.5));
        boolean branch=Math.abs(v-.46-.35*(u-.5)-.23*(f-.5))<.044&&u>.43;
        boolean broken=cut<.034+(level-1)*.018||level>1&&branch;
        if(level==1&&Math.abs(v-.5)>.27)broken=false;
        if(broken)return Patina.fade(c,.87+.03*level);
        return level<3?Patina.fade(c,level==1?0:.105):Patina.pixel(c,level,f);
    }
}
