package com.gitst.bloodsky.cinematic;

import java.util.List;
import java.util.Map;
import java.util.EnumMap;

/** Presentation only. The campaign is committed before the server emits a cue. */
public final class Sequence {
    public enum Ending { PURIFIED, COLLAPSE, FORGET, REMEMBER, STAY, OTHER }
    public enum State { IDLE, RUNNING, RESTORING }
    public record Camera(double x,double y,double z,double yaw,double pitch,double fov){
        public Camera interpolate(Camera b,double t){
            double u=Math.max(0,Math.min(1,t));u=u*u*(3-2*u);
            return new Camera(x+(b.x-x)*u,y+(b.y-y)*u,z+(b.z-z)*u,
                yaw+Math.IEEEremainder(b.yaw-yaw,360)*u,pitch+(b.pitch-pitch)*u,fov+(b.fov-fov)*u);
        }
    }
    public record Key(int tick,Camera camera){}
    public record Track(List<Key> path,boolean hideHud,boolean lockInput,boolean skippable,
                        String music,Map<Integer,String> captions,int fadeTicks){
        public Track{
            path=List.copyOf(path);captions=Map.copyOf(captions);
            if(path.size()<2||path.get(0).tick!=0||fadeTicks<0)throw new IllegalArgumentException("Timeline");
            for(int i=1;i<path.size();i++)if(path.get(i).tick<=path.get(i-1).tick)throw new IllegalArgumentException("Key order");
        }
        public int duration(){return path.get(path.size()-1).tick;}
        public Camera sample(int t){
            for(int i=1;i<path.size();i++){
                var a=path.get(i-1);var b=path.get(i);
                if(t<=b.tick)return a.camera.interpolate(b.camera,(t-a.tick)/(double)(b.tick-a.tick));
            }
            return path.get(path.size()-1).camera;
        }
    }
    public interface Output {
        void capture();
        void begin(boolean hideHud,boolean lockInput,String music);
        void frame(Camera at,String subtitle,double fade);
        void restore();
    }
    private final Map<Ending,Track> tracks=new EnumMap<>(Ending.class);
    private Output output;
    private Track active;
    private int age;
    public State state(){return active!=null?State.RUNNING:output!=null?State.RESTORING:State.IDLE;}
    public void register(Ending id,Track track){tracks.put(id,track);}
    public boolean start(Ending id,Output sink){
        cancel();
        var track=tracks.get(id);
        if(track==null||sink==null)return false;
        sink.capture();output=sink;active=track;age=0;
        try{sink.begin(track.hideHud,track.lockInput,track.music);return true;}
        catch(RuntimeException e){cancel();throw e;}
    }
    public void step(boolean enter){
        if(active==null)return;
        if((enter&&active.skippable)||age>active.duration()){cancel();return;}
        try{
            double fade=active.fadeTicks==0?0:1-Math.min(1,Math.min(age,active.duration()-age)/(double)active.fadeTicks);
            output.frame(active.sample(age),active.captions.get(age),fade);age++;
        }catch(RuntimeException e){cancel();throw e;}
    }
    public void cancel(){
        if(active==null)return;
        active=null;
        try{output.restore();}finally{output=null;}
    }
}
