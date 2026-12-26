package com.gitst.bloodsky.campaign;

import java.util.*;

/** Immutable coordinates in the local frame of one access or destination. */
public final class Plan {
    public record P(int x,int y,int z) {
        public P turn(){return new P(-z,y,x);}
        public P up(){return new P(x,y+1,z);}
    }
    public final Map<P,String> additions=new LinkedHashMap<>();
    public final Map<P,String> cells=new LinkedHashMap<>(), actions=new HashMap<>();
    public static final int[] START={0,0,0,34,-12,-12};
    public static final P[] MEM={new P(-5,2,48),new P(10,2,29),new P(82,3,-4),new P(2,2,1),new P(2,1,1)};
    void put(int x,int y,int z,String id){
        P p=new P(x,y,z);actions.remove(p);
        if(id.isEmpty())cells.remove(p);else cells.put(p,id);
    }
    void use(int x,int y,int z,String id,String action){put(x,y,z,id);actions.put(new P(x,y,z),action);}
    void fill(int x,int y,int z,int X,int Y,int Z,String id){
        for(int i=x;i<=X;i++)for(int j=y;j<=Y;j++)for(int k=z;k<=Z;k++)put(i,j,k,id);
    }
    void room(int x,int z,int a,int b,int h,String id){
        for(int s:new int[]{-1,1}){
            fill(x-a,1,z+s*b,x+a,h,z+s*b,id);
            fill(x+s*a,1,z-b,x+s*a,h,z+b,id);
            fill(x+s*a,2,z-1,x+s*a,3,z+1,"memory_glass");
        }
        fill(x-a,h+1,z-b,x+a,h+1,z+b,"forgotten_wood");
        fill(x-1,1,z-b,x+1,3,z-b,"");
        put(x,h,z,"fluorescent_light");
    }
    void gate(int x,int z,int w,int h,String rim,String action){
        for(int s:new int[]{-1,1})fill(x+s*(w/2+1),1,z,x+s*(w/2+1),h,z,rim);
        fill(x-w/2-1,h+1,z,x+w/2+1,h+1,z,rim);
        for(int j=1;j<=h;j++)for(int k=-w/2;k<=w/2;k++)use(x+k,j,z,"glitch_portal",action);
    }
    void box(int x,int z,int slot){use(x,1,z,"barrel","loot"+slot);}
    void bed(int x,int z){put(x,1,z,"bed");put(x,1,z+1,"head");}
    void arch(int z){
        for(int s:new int[]{-1,1}){
            fill(s*6-2,1,z-1,s*6+1,12,z+2,"red_sandstone");
            for(int n=0;n<6;n++)fill(s*(6-n)-1,12+n,z-1,s*(6-n)+1,13+n,z+1,"red_sandstone");
        }
    }
    public static Plan omen(int n){
        Plan p=new Plan();
        if(n<6){
            // Broken observatory, bell pier, cloister, suspended library, lens and sandstone shrine.
            String floor=new String[]{"smooth_stone","forgotten_wood","stone_bricks","dark_oak_planks","quartz_block","red_sandstone"}[n];
            int r=3+n/2;
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                int d=x*x+z*z;
                if(d>r*r+1||x>0&&z<-1&&n%2==0)continue;
                p.put(x,0,z,floor);
                if(d<=r*r-4)p.fill(x,-1-(r*r-d)/9,z,x,-1,z,n==5?"red_nether_bricks":"silent_stone");
                if(d<r*r-3||Math.floorMod(x*7+z*3,4)!=0)continue;
                p.put(x,1,z,"chiseled_stone_bricks");
                p.fill(x,-3,z,x,-2,z,"chain");p.put(x,-4,z,"memory_glass");
            }
            switch(n){
                case 0 -> {
                    p.fill(0,1,0,0,2,0,"quartz_pillar");p.put(0,3,0,"dot");
                    for(int i=-2;i<=2;i++)p.put(i,5-Math.abs(i),1,"memory_glass");
                    p.put(-2,1,0,"old_phone");
                }
                case 1 -> {
                    p.fill(-6,0,-1,6,0,1,floor);
                    for(int x:new int[]{-4,4})p.fill(x,-2,0,x,4,0,"birch_log");
                    p.fill(-5,5,0,5,5,0,"dark_oak_planks");p.fill(0,3,0,0,4,0,"chain");p.put(0,2,0,"bell");
                    p.put(-5,1,0,"white_chair");
                }
                case 2 -> {
                    for(int x:new int[]{-3,0,3})for(int z:new int[]{-2,2})
                        p.fill(x,1,z,x,x==3&&z<0?2:6,z,"chiseled_stone_bricks");
                    p.fill(-3,7,2,3,7,2,floor);p.fill(-3,7,-2,-3,7,2,floor);
                    p.put(0,1,0,"fracture");p.put(-2,1,1,"white_flower");
                }
                case 3 -> {
                    p.fill(-3,1,2,3,4,2,"bookshelf");p.fill(-3,1,-1,-3,3,1,"bookshelf");
                    p.fill(-4,5,1,4,5,3,floor);p.fill(0,2,2,0,3,2,"memory_glass");
                    p.put(0,1,0,"school_desk");p.put(1,1,-1,"white_chair");p.put(0,4,1,"fluorescent_light");
                }
                case 4 -> {
                    for(int x=-4;x<=4;x++)for(int h=-4;h<=4;h++){
                        int d=x*x+h*h;if(d>=12&&d<=18)p.put(x,h+5,0,"quartz_block");
                        else if(d<12)p.put(x,h+5,0,"memory_glass");
                    }
                    p.put(0,5,0,"question");p.fill(-1,1,0,1,2,0,"quartz_pillar");
                }
                case 5 -> {
                    for(int h=0;h<4;h++)p.fill(-3+h,1+h,-3+h,3-h,1+h,3-h,floor);
                    p.put(0,5,0,"static_block");p.arch(0);
                }
            }
            return p;
        }
        if(n==6){
            for(int x=-6;x<=6;x++)if(Math.abs(x)>1){
                p.fill(x,0,-1,x,0,1,"stone_bricks");
                if(x%3==0)for(int z:new int[]{-1,1})p.fill(x,1,z,x,4,z,"chiseled_stone_bricks");
            }
            p.fill(-6,5,-1,-3,5,1,"stone_bricks");p.put(-4,4,0,"fluorescent_light");return p;
        }
        if(n==7){
            for(int j=-7;j<=7;j++)if(j!=3&&j!=4){p.fill(j,j+6,0,j,j+6,2,"forgotten_wood");p.put(j,j+5,1,"memory_glass");}
            p.put(7,14,1,"question");return p;
        }
        if(n==8){
            p.fill(-5,0,-4,5,0,4,"forgotten_wood");p.room(0,0,4,3,4,"old_wallpaper");
            for(int j=0;j<=4;j++)p.fill(-5+j,6+j,-4,5-j,6+j,4,"dark_oak_planks");
            p.fill(-3,-4,2,-3,-1,2,"chain");p.put(-3,-5,2,"sea_lantern");p.put(0,1,1,"white_chair");return p;
        }
        throw new IllegalArgumentException("omen "+n);
    }
    public static Plan sky(int i,int rise){
        return sky(i,rise,0);
    }
    public static Plan sky(int i,int rise,int lift){
        Plan p=new Plan();p.buildSky(i,rise);
        p.actions.forEach((q,a)->{if(a.equals("enter"))p.cells.put(q,gateName(i));});
        return p;
    }
    public static String gateName(int i){return switch(i){case 0->"meadow_gate";case 1->"interior_gate";case 2->"archive_gate";case 3->"red_gate";default->"null_gate";};}
    void buildSky(int i,int rise){
        int a=new int[]{7,11,6,10,5}[i],b=i<2?7:i==2?6:5;
        fill(-a,0,-b,a,0,b,new String[]{"forgotten_wood","smooth_stone","stone_bricks","red_sandstone","quartz_block"}[i]);
        // The last three blocks form a flat landing for player-built approaches.
        for(int x=-2;x<=2;x++)for(int z=-b-2;z< -b;z++)put(x,0,z,"smooth_stone");
        for(int s:new int[]{-1,1}){
            put(s*2,1,-b-1,"sea_lantern");
            for(int z=-b;z<b;z+=2)put(s*a,-1,z,i==3?"red_nether_bricks":i==4?"quartz_block":"stone_bricks");
            if(i==0){
                fill(s*6,1,-5,s*6,3,5,"birch_planks");
                for(int z:new int[]{-3,0,3})put(s*6,2,z,"memory_glass");
                put(s*4,1,5,"white_chair");
            }
            if(i==1){
                fill(s*9,1,3,s*9,7,6,"smooth_stone");
                fill(s*8,1,5,s*8,2,5,"bookshelf");
                put(s*6,1,4,"school_desk");put(s*6,2,4,"old_phone");
                for(int y=1;y<=8;y+=4)fill(s*10,y,1,s*10,y+1,1,"sea_lantern");
            }
            if(i==2){
                fill(s*4,1,4,s*4,3,4,"bookshelf");
                for(int y=8;y<=20;y+=6){
                    fill(-5,y,5,5,y,5,"chiseled_stone_bricks");
                    for(int j=0;j<6;j++)put(s*5,y,5-j,"mossy_stone_bricks");
                    put(4*s,y+1,5,"sea_lantern");
                }
            }
            if(i==3){
                for(int k=0;k<4;k++){
                    int x=(7-k)*s;
                    fill(x,1,-3,x,1+2*k,-3,"red_nether_bricks");
                    put(x,2+2*k,-3,"shroomlight");
                }
                fill(9*s,-3,-2,9*s,-3,0,"red_sandstone");put(9*s,-2,-1,"chiseled_red_sandstone");
            }
            if(i==4){
                fill(4*s,1,4,4*s,8,4,"black_concrete");
                fill(4*s,-4,4,4*s,-1,4,"chain");put(4*s,-5,4,"sea_lantern");
            }
        }
        switch(i){
            case 0 -> {
                for(int x:new int[]{-6,6})for(int z:new int[]{-6,6})fill(x,1,z,x,5,z,"oak_log");
                for(int x=-7;x<=7;x++){int y=8-Math.abs(x)/2;fill(x,y,-7,x,y,7,"forgotten_wood");}
                gate(-3,2,1,3,"oak_log","enter");gate(3,2,1,3,"oak_log","end");
                use(0,1,-2,"memory_core","core");box(5,-3,0);put(0,3,2,"shroomlight");put(-6,1,-3,"dot");
            }
            case 1 -> {
                fill(-11,1,2,11,10,2,"end_stone_bricks");
                for(int x:new int[]{-9,-6,-3,3,6,9})for(int y:new int[]{2,6})fill(x,y,2,x+1,y+1,2,"black_stained_glass");
                gate(0,2,3,4,"quartz_block","enter");put(0,8,2,"wall_clock");
            }
            case 2 -> {
                for(int x:new int[]{-5,5})for(int z:new int[]{-5,5})fill(x,1,z,x,23,z,"stone_bricks");
                fill(-6,24,-6,6,24,6,"stone_bricks");fill(0,19,0,0,23,0,"chain");put(0,17,0,"stone_bricks");put(0,18,0,"bell");
                gate(0,2,3,5,"stone_bricks","enter");
            }
            case 3 -> {arch(2);gate(0,2,5,6,"red_sandstone","enter");}
            case 4 -> {gate(0,2,3,4,"forgotten_wood","enter");put(3,1,1,"white_flower");}
        }
    }
    public static Plan scene(int i,String decor){
        return scene(i,decor,Map.of());
    }
    public static Plan scene(int i,String decor,Map<String,String> facade){
        Plan p=new Plan();p.buildScene(i,decor);
        if(i==3||i==5){
            int z=i==3?4:-5;
            for(int y=1;y<=4;y++)for(int x=-4;x<=4;x++){
                String n=facade.get(x+","+y);
                if(n!=null&&Math.abs(x)>1)p.put(x,y,z,n);
            }
        }
        return p;
    }
    // Scenery never decides a reward. Keep the paths and interaction coordinates unobstructed.
    void interiors(int i){
        if(i==0){
            for(int z=-11;z<75;z++)for(int x=-30;x<=30;x++){
                int edge=Math.abs(x)-17;
                if(edge<=0)continue;
                int h=(int)Math.max(0,edge*(.29+.13*Math.sin(z*.21+x*.16))+.56*Math.cos(z*.42));
                if(h>0)fill(x,1,z,x,h,z,"white_grass");
                if(Math.floorMod(x*23+z*41,57)==0)put(x,h+1,z,"white_flower");
            }
            room(-15,35,3,4,4,"forgotten_wood");bed(-16,35);
            for(int z:new int[]{7,25,41,59}){
                fill(8,1,z,8,7,z,"forgotten_wood");fill(7,7,z,10,7,z,"forgotten_wood");
                put(10,6,z,"lantern");
            }
            for(int z:new int[]{-8,25,63})for(int x:new int[]{-21,17})
                fill(x-4,23+z/16,z,x+3,23+z/16,z+2,"artificial_sky");
        }else if(i==1){
            fill(-9,1,4,-7,4,4,"old_wallpaper");
            for(int x:new int[]{-20,-14,-7,7,13,20})for(int z:new int[]{0,6,12,18,24,28})put(x,7,z,"fluorescent_light");
            for(int z=0;z<=29;z+=6){
                fill(-22,2,z,-22,3,z+1,"old_wallpaper");
                fill(22,2,z,22,3,z+1,"old_wallpaper");
            }
            // North supermarket, cut-through to the windowless ward and a return loop.
            fill(14,1,11,21,5,11,"old_wallpaper");fill(16,1,11,17,3,11,"");
            fill(13,1,7,13,3,8,"");
            fill(-21,1,15,-5,5,15,"old_wallpaper");fill(-17,1,15,-16,3,15,"");
            fill(-15,1,16,-15,5,28,"old_wallpaper");fill(-15,1,21,-15,3,22,"");
            for(int z=17;z<27;z+=3)for(int x:new int[]{-12,-7})fill(x,1,z,x+1,1,z,"oak_stairs");
            for(int z=1;z<27;z+=5){
                fill(-21,1,z,-21,4,z,"forgotten_wood");
                put(-20,4,z,"fluorescent_light");
            }
            fill(-22,1,12,-22,4,14,"old_wallpaper");fill(22,1,12,22,4,14,"old_wallpaper");
            fill(-2,5,-3,2,5,28,"old_wallpaper");
            for(int z=-1;z<29;z+=4)put(0,4,z,"fluorescent_light");
            fill(-2,1,27,2,4,27,"old_wallpaper");put(0,2,27,"empty_frame");
        }else if(i==2){
            for(int x:new int[]{0,40,80})for(int k=0;k<6;k++)fill(x-6+k,-3-k,-6+k,x+6-k,-3-k,6-k,"forgotten_wood");
            for(int x:new int[]{-6,6})fill(x,1,-6,x,9,-6,"stone_bricks");
            fill(-6,10,-7,6,10,-5,"stone_bricks");put(0,9,-6,"fluorescent_light");
            for(int x:new int[]{70,85}){room(x,-7,2,2,3,"forgotten_wood");put(x,1,-7,"white_chair");}
            fill(42,1,-6,42,9,-6,"iron_bars");fill(40,8,-6,44,8,-6,"iron_bars");
            for(int x:new int[]{14,24,33,49,59,66}){
                fill(x,2,-2,x,3,-2,"oak_fence");put(x,4,-2,"lantern");
            }
        }else if(i==3){
            for(int z=-34;z<30;z+=6)for(int x:new int[]{-34,32}){
                int h=4+Math.floorMod(x*27+z*13,15);
                fill(x,1,z,x+1,h,z+1,"red_sandstone");
                fill(x,h+2,z,x+1,h+3,z+1,"static_block");
            }
            for(int z=8;z<33;z+=5)put(-2,1,z,"shroomlight");
            for(int x:new int[]{-4,4})fill(x,6,0,x,6,1,"static_block");
        }else if(i==4){
            for(int z=6;z<=36;z++)for(int x=-5;x<=5;x++)
                if(x==-5||x==5||z==36||Math.floorMod(x+z,4)!=0)put(x+z/3,0,z,"light_gray_concrete");
            for(int x:new int[]{-25,23})for(int z=-28;z<=26;z+=9)put(x,1,z,"empty_frame");
        }else{
            room(-15,13,4,5,4,"forgotten_wood");
            for(int x=-22;x<=22;x+=4)put(x,1,17,"white_flower");
        }
    }
    // Side paths keep the original landmarks and puzzle coordinates.
    void annex(int i){
        if(i==0){
            for(int z:new int[]{3,21,49,69})for(int s:new int[]{-1,1}){
                int x=15*s;
                fill(x,1,z,x,5,z,"birch_log");
                for(int y=4;y<=7;y++){
                    int r=y<6?2:1;
                    for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)
                        if(a*a+b*b<=r*r+1&&(a!=0||b!=0||y>5))put(x+a,y,z+b,"dream_petal");
                }
            }
            room(-11,9,3,3,4,"birch_planks");put(-11,1,11,"white_chair");
        }
        if(i==1){
            fill(-22,0,31,22,0,47,"silent_stone");fill(-22,7,31,22,7,47,"old_wallpaper");
            fill(-1,1,30,1,3,30,"");fill(-1,1,27,1,3,27,"");
            fill(-22,1,47,22,6,47,"old_wallpaper");
            for(int s:new int[]{-22,22})fill(s,1,31,s,6,46,"old_wallpaper");
            for(int x=-18;x<=18;x+=9){
                room(x,41,4,5,5,"old_wallpaper");bed(x-2,42);put(x+2,1,44,"school_desk");
                put(x+2,2,44,"old_phone");put(x,6,33,"fluorescent_light");put(x,2,46,"empty_frame");
            }
            fill(-21,1,33,21,1,33,"endless_carpet");
        }
        if(i==2){
            for(int x:new int[]{18,61}){
                fill(x-1,0,2,x+1,0,14,"forgotten_wood");fill(x,1,2,x,2,2,"");
                for(int k=0;k<5;k++)fill(x-5+k,-k,13+k,x+5-k,-k,23-k,"stone_bricks");
                for(int a=-4;a<=4;a+=4)fill(x+a,1,21,x+a,5+a/2,21,"mossy_stone_bricks");
                fill(x-1,1,18,x+1,3,18,"bookshelf");put(x,4,18,"dot");
            }
        }
        if(i==3)for(int a=0;a<5;a++){
            int x=-28+a*13;
            room(x,-29,4,4,4+a%3,"cracked_planks");fill(x-1,1,-25,x+1,3,-25,"");
            fill(x-2,9+a,-29,x+2,9+a,-28,"static_block");put(x,1,-32,"white_chair");
        }
        if(i==4)for(int k=1;k<=5;k++){
            int x=2*k,z=6*k;
            for(int u:new int[]{-4,4})fill(x+u,1,z,x+u,k+2,z,"quartz_pillar");
            fill(x-4,k+3,z,x+4,k+3,z,"quartz_block");put(x,k+2,z,"memory_glass");
        }
    }
    public static Plan dream(int i){
        Plan p=new Plan();
        if(i==3){
            p.fill(-17,0,-17,17,0,17,"black_concrete");
            for(int a:new int[]{-17,17}){
                p.fill(a,1,-17,a,8,17,"black_concrete");p.fill(-17,1,a,17,8,a,"black_concrete");
            }
            p.fill(-1,0,3,1,0,5,"iron_block");p.put(0,1,4,"beacon");
            p.put(0,1,2,"last_sign");return p;
        }
        if(i==2){Places.wonder(p);return p;}
        p.fill(-19,0,-19,19,0,19,i==0?"dream_moss":i==1?"silent_stone":"wonder_tile");
        if(i==0){
            p.room(0,10,5,5,5,"birch_planks");p.bed(2,11);p.put(-3,1,11,"white_chair");
            for(int k=0;k<6;k++)p.fill(k-6,6+k,4,6-k,6+k,16,"dream_petal");
            for(int z=-18;z<5;z++)p.fill(-1,0,z,1,0,z,"birch_planks");
            for(int x:new int[]{-12,12})for(int z=-12;z<18;z+=9){
                p.fill(x,1,z,x,6,z,"birch_log");
                for(int k=0;k<3;k++)p.fill(x-3+k,5+k,z-3+k,x+3-k,5+k,z+3-k,"dream_petal");
                for(int a=-6;a<=6;a+=3)p.put(x+a,1,z+2,"white_flower");
            }
        }else if(i==1){
            p.fill(-19,6,-19,19,6,19,"night_brick");
            for(int x=-18;x<=18;x+=6){
                int gap=(x/6%2==0?-11:10);
                if(x!=0)p.fill(x,1,-18,x,5,18,"night_brick");
                if(Math.abs(x)<18){
                    p.fill(x,1,gap,x,3,gap+2,"");p.fill(x,1,-3,x,3,-2,"");
                    p.put(x+1,5,9,"redstone_block");p.put(x+1,4,9,"redstone_lamp");
                    p.put(x+1,2,-10,"empty_frame");
                }
            }
            for(int z:new int[]{-18,18})p.fill(-18,1,z,18,5,z,"night_brick");
            p.fill(0,1,-17,0,1,17,"endless_carpet");p.put(0,1,-6,"");p.put(0,5,-4,"fluorescent_light");
        }
        Places.dream(p,i);
        return p;
    }
    void buildScene(int i,String decor){
        int start=START[i];
        switch(i){
            case 0 -> {
                fill(-30,0,-12,30,0,75,"white_grass");
                for(int z=1;z<43;z++){if(z%3==0)put(z%2==0?2:-2,1,z,"white_flower");put(0,0,z,"birch_planks");}
                room(0,48,5,6,5,"old_wallpaper");fill(-5,7,42,5,7,54,"artificial_sky");
                put(-3,1,48,"forgotten_wood");use(-3,2,48,"old_phone","phone");
                use(0,3,53,"wall_clock","clock");box(4,49,1);box(12,60,8);
                for(int n=0;n<4;n++)put(9+n,1,12,n<2?"blood_plate":"steak_block");
                fill(-12,1,61,-4,2,65,"quartz_block");fill(-11,1,62,-5,2,64,"");
                for(int z=0;z<68;z+=11)fill(-8,1,z,-8,6,z,"oak_fence");
                fill(-12,1,8,-10,2,10,"cobblestone");
                for(int x:new int[]{9,15})fill(x,1,29,x,5,29,"iron_bars");
                fill(9,6,29,15,6,29,"red_sandstone");fill(11,3,29,11,5,29,"chain");put(11,2,29,"oak_slab");
                fill(16,0,30,18,0,61,"gray_concrete");
            }
            case 1 -> {
                fill(-22,0,-4,22,0,30,"silent_stone");room(0,13,22,17,7,"old_wallpaper");
                fill(-1,1,-4,1,3,-4,"old_wallpaper");fill(0,1,1,0,1,24,"endless_carpet");
                for(int x:new int[]{-3,3})fill(x,1,-3,x,5,27,"old_wallpaper");
                for(int z=0;z<29;z+=4)put(0,5,z,"fluorescent_light");
                room(-8,9,5,5,5,"old_wallpaper");room(8,9,5,5,5,"old_wallpaper");
                fill(3,1,8,3,3,10,"");fill(-3,1,9,-3,3,9,"");
                for(int y=1;y<=3;y++)use(-3,y,9,"forgotten_wood","key");
                room(10,24,6,6,5,"old_wallpaper");fill(3,1,23,4,3,25,"");
                fill(9,1,18,11,3,18,"old_wallpaper");
                for(int k=0;k<9;k++)use(7+k%3*3,1,21+k/3*3,"school_desk","desk"+k);
                put(10,1,29,"school_desk");box(2,5,2);box(9,9,3);
                for(int x=15;x<22;x+=3)fill(x,1,1,x,2,10,"bookshelf");
                for(int z=18;z<28;z+=3)fill(-21,0,z,-14,0,z,"white_concrete");
                put(-9,1,23,"cross");bed(-18,2);
                fill(-3,1,19,-3,3,21,"");fill(3,1,2,3,3,3,"");
            }
            case 2 -> {
                for(int c=0;c<=80;c+=40){
                    int r=c==0?12:c==40?10:15;
                    for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)if(x*x+z*z<=r*r)fill(c+x,-2, z,c+x,0,z,"white_grass");
                }
                fill(6,0,-1,74,0,1,"forgotten_wood");
                for(int z:new int[]{-2,2})for(int x:new int[]{10,48})fill(x,1,z,x+22,1,z,"oak_fence");
                use(-4,1,2,"lectern","sign");box(3,4,4);box(39,4,5);box(84,7,9);
                fill(-7,1,5,-7,16,5,"iron_bars");fill(-9,14,5,-5,14,5,"iron_bars");
                fill(34,1,-6,34,4,-6,"oak_log");fill(34,5,-7,44,5,-5,"forgotten_wood");
                room(40,6,2,2,3,"forgotten_wood");box(39,4,5);
                room(80,0,3,4,4,"dirt");use(78,2,-4,"empty_frame","socket");
                use(82,1,2,"chest","chest");put(82,2,3,"memory_glass");
            }
            case 3 -> {
                fill(-40,0,-40,40,0,40,"red_sandstone");arch(37);
                for(int z=6;z<=33;z++){put(0,0,z,"forgotten_wood");if(z%4==0)put(2,1,z,"fracture");}
                room(0,0,4,4,4,decor);fill(-1,1,4,1,3,4,"");bed(-3,0);bed(3,-2);
                put(0,1,0,"forgotten_wood");use(0,2,0,"music_box","box");box(18,19,6);
                fill(6,0,2,21,0,14,"silent_stone");fill(7,0,3,20,0,13,"water");fill(7,-1,3,20,-1,13,"silent_stone");
                fill(-21,1,-21,-19,16,-19,"static_block");fill(-24,17,-24,-16,17,-16,"forgotten_wood");
                put(20,1,-20,"question");put(22,1,-20,"exclamation");put(24,1,-20,"dot");
                for(int k=0;k<10;k++)fill(-20,k+1,10+k,-18,k+1,10+k,"red_sandstone");
                fill(-20,11,19,-18,12,19,"memory_glass");
            }
            default -> {
                fill(-64,0,-64,64,0,64,i==4?"white_concrete":"white_grass");
                room(0,0,5,5,5,i==4?"quartz_block":decor);
                fill(-1,2,5,1,3,5,"memory_glass");bed(-4,2);box(4,4,7);box(7,7,10);
                put(0,1,0,"forgotten_wood");use(0,2,0,"lectern","book");use(2,1,0,"white_chair","chair");
                if(i==5)bed(4,-4);
            }
        }
        interiors(i);annex(i);
        var old=new HashMap<>(cells);var saved=new HashMap<>(actions);
        Places.expand(this,i);
        saved.forEach((q,a)->{cells.put(q,old.get(q));actions.put(q,a);});
        cells.forEach((q,n)->{if(!old.containsKey(q))additions.put(q,n);});
        if(i<5){P m=MEM[i];use(m.x,m.y,m.z,"picture","memory");}
        gate(0,i==3?37:start-3,1,3,"sea_lantern","back");
    }
}
