package com.gitst.bloodsky.campaign;

import static java.lang.Math.*;

/** Side streets and stage scenery. Existing puzzle cells belong to Plan, never to this layer. */
final class Places {
    static void tree(Plan p,int x,int y,int z,String leaves){
        p.fill(x,y,z,x,y+5,z,"birch_log");
        for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++)for(int h=3;h<=7;h++){
            if((a!=0||b!=0||h>=6)&&a*a+b*b+(h-5)*(h-5)*1.65<=8)p.put(x+a,y+h,z+b,leaves);
        }
    }
    static void door(Plan p,int x,int z){
        p.put(x,1,z,"oak_lower");p.put(x,2,z,"oak_upper");p.put(x,3,z,"forgotten_wood");
        for(int s:new int[]{-1,1})p.fill(x+s,1,z,x+s,3,z,"forgotten_wood");
    }
    static void cottage(Plan p,int x,int z){
        p.room(x,z,4,4,4,"birch_planks");
        for(int k=0;k<6;k++){
            for(int s:new int[]{-1,1})p.fill(x+s*(5-k),5+k,z-5,x+s*(5-k),5+k,z+5,"dark_oak_planks");
            if(k>0)for(int b:new int[]{-4,4})p.fill(x-5+k,5+k,z+b,x+5-k,5+k,z+b,"birch_planks");
        }
        p.fill(x+2,5,z+2,x+2,10,z+2,"bricks");p.put(x,7,z-4,"memory_glass");
        p.put(x-2,1,z+2,"school_desk");p.put(x-2,2,z+2,"old_phone");p.put(x-2,1,z+1,"white_chair");
        p.bed(x+2,z+1);door(p,x,z-4);
        for(int f=-3;f<=3;f++)if(abs(f)>1){p.put(x+f,1,z-5,"white_flower");p.put(x+f,1,z-6,"oak_fence");}
    }
    static void library(Plan p,int x){
        p.fill(x-7,0,13,x+7,0,27,"spruce_planks");
        p.room(x,20,7,7,7,"forgotten_wood");
        for(int z=16;z<=25;z+=3)for(int s:new int[]{-1,1}){
            int a=x+s*2,b=x+s*5;
            p.fill(min(a,b),1,z,max(a,b),4,z,"bookshelf");
            p.fill(b,1,z,b,6,z,"dark_oak_log");p.put(a,5,z,"lantern");
            p.put(a,2,z-1,"picture");
        }
        p.fill(x-1,1,14,x+1,1,25,"endless_carpet");p.put(x,4,26,"wall_clock");
        p.put(x,1,25,"lectern");p.put(x-2,1,24,"white_chair");
        p.fill(x-1,7,14,x+1,7,26,"memory_glass");
    }
    static void temple(Plan p,int x,int z){
        for(int h=1;h<=6;h++)p.fill(x-12+h,h,z-12+h,x+12-h,h,z+12-h,"red_sandstone");
        for(int h=1;h<=6;h++)p.fill(x-2,h,z+12-h,x+2,h,z+12-h,"polished_blackstone");
        for(int k=-6;k<=6;k+=4)for(int s:new int[]{-1,1}){
            p.fill(x+k,7,z+s*5,x+k,17,z+s*5,"polished_basalt");
            p.put(x+k,16,z+s*4,"shroomlight");
        }
        p.fill(x-7,18,z-6,x+7,19,z+6,"red_nether_bricks");
        for(int h=0;h<5;h++)p.fill(x-6+h,20+h,z-5+h,x+6-h,20+h,z+5-h,"red_sandstone");
        p.fill(x-1,7,z-1,x+1,7,z+1,"blackstone");p.put(x,8,z,"lantern");
        for(int a:new int[]{-8,8}){
            p.fill(x+a,5,z-7,x+a+1,25,z-6,"nether_bricks");
            p.fill(x+a-1,24,z-8,x+a+2,24,z-5,"red_sandstone");p.put(x+a,26,z-6,"shroomlight");
        }
    }
    static void expand(Plan p,int i){
        switch(i){
            case 0 -> {
                for(int z=-11;z<=74;z++)for(int x=-30;x<=30;x++){
                    if(abs(x)<=2||abs(z-48)<7&&abs(x)<6)continue;
                    int h=0;while(h<9&&"white_grass".equals(p.cells.get(new Plan.P(x,h+1,z))))h++;
                    if("white_grass".equals(p.cells.get(new Plan.P(x,h,z))))p.put(x,h,z,"grass_block");
                }
                cottage(p,10,64);cottage(p,-11,23);
                for(int k=0;k<=11;k++)for(int s:new int[]{-1,1})p.put(s*k,0,(s<0?18:59)+(int)round(sin(k*.5)),"coarse_dirt");
                for(int x:new int[]{-23,22})for(int z:new int[]{12,32,52,69}){
                    int h=0;while(p.cells.containsKey(new Plan.P(x,h+1,z)))h++;
                    tree(p,x,1+h,z,"birch_leaves");
                }
            }
            case 1 -> {
                for(int x=-18;x<=18;x+=9){
                    door(p,x,36);p.put(x,3,45,"wall_clock");p.put(x+2,1,43,"white_chair");
                    p.fill(x+3,1,38,x+3,3,40,"bookshelf");p.put(x-3,2,39,"picture");
                    p.fill(x-2,0,37,x+2,0,45,"dark_oak_planks");
                    p.put(x-1,2,35,"lever_wall");p.put(x-1,2,36,"redstone_lamp");
                    p.fill(x-2,5,39,x+2,5,39,"fluorescent_light");
                }
                for(int z=32;z<=45;z+=4)for(int x:new int[]{-21,21})p.put(x,3,z,"wall_clock");
            }
            case 2 -> {library(p,18);library(p,61);
                for(int x:new int[]{0,40,80}){p.fill(x-5,1,-8,x+5,4,-8,"bookshelf");p.put(x,3,-7,"wall_clock");}
            }
            case 3 -> {temple(p,19,-10);temple(p,-20,-5);
                for(int z=6;z<32;z+=6)for(int s:new int[]{-1,1}){
                    p.fill(s*4,1,z,s*4,6,z,"red_nether_bricks");p.put(s*4,7,z,"shroomlight");
                }
            }
            case 4 -> {
                for(int k=0;k<5;k++){
                    int z=5+7*k,r=11+2*k;
                    for(int s:new int[]{-1,1}){
                        p.fill(s*r,1,z,s*r,12+k*2,z,"black_concrete");
                        p.fill(s*r-1,1,z,s*r+1,1,z,"polished_blackstone");
                        p.put(s*r,11+k*2,z-1,"sea_lantern");
                    }
                    p.fill(-r,13+k*2,z,r,13+k*2,z,"black_concrete");
                    p.put(k*2,12+k*2,z,"end_rod");
                }
                for(int z=-10;z<=-6;z++)p.fill(-1,0,z,1,0,z,"polished_blackstone");
                for(int x:new int[]{-6,6})p.fill(x,1,-5,x,7,-5,"black_concrete");
                p.fill(-6,8,-5,6,8,-5,"black_concrete");
            }
        }
    }
    static void dream(Plan p,int i){
        if(i==0){
            for(int s:new int[]{-1,1}){
                for(int x=6;x<=18;x++)for(int z=-18;z<18;z++){
                    int h=(int)max(0,.23*(x-7)+sin(z*.4));if(h>0)p.fill(s*x,1,z,s*x,h,z,"dream_moss");
                }
                for(int z=-1;z<=1;z++)p.put(s*5,1,z,"white_chair");
            }
            p.fill(-10,1,-13,-3,6,-5,"");cottage(p,-7,-9);
            for(int s:new int[]{-1,1}){
                for(int z=-4;z<5;z++){p.put(4*s,0,z,"moss_block");p.put(4*s,1,z,z%2==0?"poppy":"azure_bluet");}
                p.put(s*3,1,8,"school_desk");p.put(s*3,2,8,s==1?"old_phone":"picture");
            }
            p.use(2,1,-2,"chest","gift0");p.use(-2,1,7,"chest","gift4");
            for(int x:new int[]{4,9})p.fill(x,1,4,x,5,4,"oak_fence");
            p.fill(4,6,4,9,6,4,"oak_log");p.fill(6,3,4,6,5,4,"chain");p.put(6,2,4,"oak_slab");
        }else if(i==1){
            for(int x:new int[]{-15,-9,9,15})for(int z:new int[]{-9,1,12}){
                p.fill(x-2,1,z,x+2,5,z,"night_brick");door(p,x,z);
                p.put(x-1,3,z+2,"wall_clock");p.put(x+1,1,z+3,"white_chair");p.put(x,5,z+4,"fluorescent_light");
            }
            p.use(-2,1,-1,"wall_clock","gift2");p.use(3,2,7,"picture","gift3");
            p.put(3,1,7,"night_brick");p.put(3,3,7,"night_brick");
            p.put(-2,3,5,"redstone_lamp");p.put(-2,3,4,"lever_wall");
            for(int z=-12;z<=12;z+=6)for(int x:new int[]{-5,5})p.put(x,2,z,"picture");
        }
    }
    static void isle(Plan p,int x,int y,int z,int r){
        for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)if(a*a+b*b<=r*r+1){
            int deep=(int)((r-Math.hypot(a,b))*.74);
            p.fill(x+a,y-deep,z+b,x+a,y,z+b,"dream_moss");
            if((a+b)%4==0)p.put(x+a,y,z+b,"wonder_tile");
        }
    }
    static void wonder(Plan p){
        isle(p,0,0,0,9);
        p.use(-4,1,0,"dream_petal","gift1");
        for(int s:new int[]{-1,1}){
            isle(p,10*s,3,-12,5);
            for(int n=0;n<10;n++){
                int x=s*(3+n),h=Math.min(3,n/3),z=-5-n;
                p.fill(x-1,h,z,x+1,h,z+1,n%3==0?"quartz_block":"wonder_tile");
            }
            for(int i=0;i<7;i++){
                int x=s*(7+i),z=-12+(int)Math.round(2*Math.sin(i));
                p.put(x,3,z,"moss_block");p.put(x,4,z,i%2==0?"blue_orchid":"allium");
                p.put(x,7+i%3,z,"amethyst_block");
            }
            p.fill(s*10,4,-16,s*10,10,-16,"quartz_pillar");
            p.fill(s*10-1,11,-16,s*10+1,11,-16,"sea_lantern");
            p.put(s*10,12,-16,"white_chair");
        }
        // Put the prizes down last, so scenery never erases a use action.

        for(int s:new int[]{-1,1}){
            isle(p,17*s,0,0,7);isle(p,12*s,3,15,7);
            for(int x=7;x<=12;x++)p.fill(s*x,0,-1,s*x,0,1,"birch_planks");
            for(int k=0;k<=9;k++)p.fill(16*s-1,min(3,k/2),4+k,16*s+1,min(3,k/2),4+k,"wonder_tile");
            tree(p,20*s,1,1,s==1?"pink_wool":"light_blue_wool");
            for(int a:new int[]{5,14}){
                int x=a*s,z=a==5?3:-3;
                p.fill(x,1,z,x,7,z,"lime_terracotta");
                for(int j=-3;j<=3;j++)for(int k=-3;k<=3;k++)if(j*j+k*k<11)p.put(x+j,8+(abs(k)+abs(j)>2?1:0),z+k,j*j+k*k<3?"yellow_concrete":"dream_petal");
            }
            for(int k=0;k<5;k++)p.fill(12*s-k,16+k,15-k,12*s+k,16+k,15+k,"crimson_planks");
            for(int a:new int[]{-3,3})p.fill(12*s+a,21,12,12*s+a,25,18,"birch_planks");
            p.fill(12*s-3,21,12,12*s+3,25,12,"birch_planks");p.fill(12*s-1,22,12,12*s+1,23,12,"memory_glass");
            p.fill(12*s-4,26,11,12*s+4,26,19,"wonder_tile");
        }
        for(int k=0;k<11;k++)p.fill(-1,k,6+k,1,k,6+k,"wonder_tile");
        p.fill(-4,10,16,4,10,21,"dream_moss");
        for(int x=-6;x<=6;x++)for(int y=-6;y<=6;y++){
            int r=x*x+y*y;
            if(r<40)p.put(x,16+y,21,r>=29?"dark_oak_planks":"quartz_block");
            if((x==0&&y>=0||x==y&&x<0)&&r<26)p.put(x,16+y,20,"black_concrete");
        }
        for(int k=0;k<12;k++){
            double a=k*Math.PI/6;p.put((int)round(5*Math.sin(a)),16+(int)round(5*Math.cos(a)),20,"gold_block");
            p.put((int)round(12*Math.sin(a)),10+k%4,(int)round(12*Math.cos(a)),"sea_lantern");
        }
        p.use(0,11,18,"chest","gift5");
        // The side routes share the same persistent claim as the central prize.
        for(int side:new int[]{-1,1})p.use(12*side,4,15,"chest","gift5");
    }
}
