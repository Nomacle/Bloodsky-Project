package com.gitst.bloodsky.campaign;

import java.util.*;
public final class Spiral {
    public record Cell(int x,int y,int z,boolean half,boolean rail) {
        public Cell turn(){return new Cell(-z,y,x,half,rail);}
    }
    // Clockwise. Width 2, outer parapet. Stops at the same landing every full revolution.
    public static List<Cell> stairs(int height){
        List<Cell> out=new ArrayList<>();
        int steps=height*2,flat=(32-steps%32)%32;
        for(int j=0;j<steps+flat;j++){
            int side=(j/8)%4,k=j%8,h=((j+1)*steps+steps+flat-1)/(steps+flat);
            for(int w=0;w<3;w++){
                Cell c=new Cell(k-4,(h-1)/2+(w==2?1:0),-5-w,h%2==1,w==2);
                for(int r=0;r<side;r++)c=c.turn();
                out.add(c);
                if(w==2)out.add(new Cell(c.x,c.y-1,c.z,false,true));
            }
            if(k==7)for(int x=4;x<=7;x++)for(int z=-7;z<=-4;z++){
                boolean rail=x==7||z==-7;
                Cell c=new Cell(x,(h-1)/2,-4+(z+4),false,rail);
                for(int r=0;r<side;r++)c=c.turn();
                out.add(c);
                if(rail)out.add(new Cell(c.x,c.y+1,c.z,false,true));
            }
        }
        return out;
    }
    public static int floor(int highest,int max){int h=Math.max(224,highest+24);return h+28<max?h:-1;}
    public static int[] offset(int n){
        if(n==0)return new int[]{0,0};
        int r=(int)Math.ceil((Math.sqrt(n+1)-1)/2),k=n-(2*r-1)*(2*r-1);
        int x=k%(2*r)-r;
        return switch(k/(2*r)){case 0->new int[]{x,-r};case 1->new int[]{r,x};case 2->new int[]{-x,r};default->new int[]{-r,-x};};
    }
}
