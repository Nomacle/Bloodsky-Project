package com.gitst.bloodsky.campaign;

import java.util.*;
import java.util.random.RandomGenerator;
import java.util.function.IntPredicate;

/** Persistent player timeline. All times are active server ticks. The Forge adapter owns temporary effects. */
public final class EventDirector {
    public enum Category { AMBIENT,ENTITY,STRUCTURE,SOUND,SKY,DREAM,DIMENSION,CORRUPTION,STORY,ENDING }
    public enum State { IDLE,WAITING,STARTING,ACTIVE,ENDING,COOLDOWN,COMPLETED,FAILED }
    public record Rule(int index,String id,Category group,int day,int weight,int priority,int duration,int cooldown,int global,int limit,int worlds){}
    public record Context(long now,int day,long left,int corruption,int phase,int stones,int routes,int dim,int nearby,
                          boolean site,boolean night,boolean creative,boolean blocked,double intensity){}
    public record Entry(int day,long hour,String id,String dimension,String result,String reason,long next,long pos){}
    public record Report(int seen,int pages,int insights,int relics,int sites,int extension,String[] history,String debug){}
    public static final int WALK=29,VILLAGE=30,CALL=31,FALSE=32,STILL=33,MARCH=34,LAST=35,PALE=36,VISITOR=37,
        ARRIVAL=38,DREAM=39,TRANSIT=40,CHAPTER=41,FINALE=42;
    public static final List<Rule> RULES;
    static {
        var rules=new ArrayList<Rule>();
        int[] days={3,4,2,2,3,3,3,3,3,4,4,3,3,2,1,5,5,5,6,7,5,6,8,9,10,10,11,12,1};
        for(int i=0;i<29;i++){
            var cat=switch(i){
                case 0,1,2,3,7,8,9,13,14,24->Category.SOUND;
                case 4,15,17,22,23,25,27->Category.SKY;
                case 6,19->Category.ENTITY;
                case 11,16,18,21->Category.DIMENSION;
                case 28->Category.STORY;
                default->Category.AMBIENT;
            };
            int worlds=switch(i){case 16->8;case 18->18;case 4,6,9,15,17,19,22,23,25,27,28->1;default->63;};
            rules.add(new Rule(i,Story.EVENTS[i],cat,days[i],i==28||i==14?0:i<15?9:i<23?5:2,i==28?100:10+i/6,
                i==0?360:Story.SECONDS[i]*20,i<15?7200:18000,i>=15?1500:650,i==28?1:30,worlds));
        }
        String[] ids="walker silent_village the_call false_memory stillness procession last_day silhouette visitor arrival dream passage chapter collapse".split(" ");
        int[] start={5,7,8,10,12,16,19,2,2,1,1,1,1,20},time={480,300,500,400,130,570,420,240,400,1,600,1,1,200};
        Category[] types={Category.ENTITY,Category.AMBIENT,Category.SOUND,Category.STRUCTURE,Category.CORRUPTION,Category.ENTITY,
            Category.SKY,Category.ENTITY,Category.ENTITY,Category.STRUCTURE,Category.DREAM,Category.DIMENSION,Category.STORY,Category.ENDING};
        for(int k=0;k<ids.length;k++){
            int i=29+k;
            rules.add(new Rule(i,ids[k],types[k],start[k],i>=PALE?0:i==LAST?60:20,i>=ARRIVAL?100:i==LAST?65:30,time[k],
                i==PALE?200:i==VISITOR?1700:i==LAST?1200:i==MARCH?3800:6500,i==PALE?80:i==LAST?240:780,
                i==CALL?5:i==LAST?12:256,i==CALL||i==VISITOR||i>=ARRIVAL?63:1));
        }
        RULES=List.copyOf(rules);
    }
    public record Pending(int index,long expires,long pos,String reason){}
    public List<Pending> queue=new ArrayList<>();
    public List<Entry> log=new ArrayList<>();
    public Map<String,Long> cooldowns=new HashMap<>();
    public Map<String,Integer> counts=new HashMap<>();
    public State state=State.IDLE;
    public int active=-1,tension;
    public long until,quiet,probe,visitors,shadows,last,pos,region;
    public String dimension="",cause="",failure="";
    public static int cap(int day,long left){
        return day<2?0:day<5?1:day<10?2:day<15?3:day<19?4:day==19?(left<=3600?8:6):0;
    }
    public int shadowBand;
    public static int interval(int day,long left,RandomGenerator rng){
        return switch(cap(day,left)){
            case 1->rng.nextInt(120,241);case 2->rng.nextInt(60,121);
            case 3->rng.nextInt(30,61);case 4->rng.nextInt(15,36);
            case 6->rng.nextInt(5,16);case 8->rng.nextInt(3,9);
            default->0;
        };
    }
    public boolean attempt(long now,int day,long left,double scale,RandomGenerator rng){
        int band=cap(day,left);
        if(band==0)return false;
        if(band==shadowBand&&now<shadows)return false;
        shadowBand=band;
        shadows=now+Math.max(1,Math.round(interval(day,left,rng)*scale))*20;
        return true;
    }
    public static boolean suitable(double distance,double dot,boolean solid,boolean clear){
        return solid&&clear&&distance>=10&&distance<=15.95&&dot<.52;
    }
    public static int room(int day,long left,int near,int area,int players){
        int cap=cap(day,left);return Math.max(0,Math.min(cap-near,Math.min(36,cap+Math.max(0,players-1)*Math.max(1,cap/2))-area));
    }
    public void update(Context c){
        int desired=5+c.day*2+c.corruption/5+c.stones*2+c.routes+(c.night?6:0)+(c.site?6:0)+(c.dim>0?5:0)+Math.min(12,c.nearby*2);
        if(c.now<quiet)desired-=32;
        if(c.now-last>1800)desired+=9;
        tension=Math.max(0,Math.min(100,tension+Math.max(-4,Math.min(3,desired-tension))));
        if(active<0&&c.now>=quiet&&state!=State.WAITING)state=State.IDLE;
        else if(active<0&&state!=State.WAITING)state=State.COOLDOWN;
    }
    public boolean eligible(int i,Context c){
        if(i<0||i>=RULES.size()||c.dim<0||c.dim>5||c.blocked||c.day>=20)return false;
        var r=RULES.get(i);
        return c.day>=r.day&&(r.worlds&(1<<c.dim))!=0&&c.now>=cooldowns.getOrDefault(r.id,0L)&&
            counts.getOrDefault(r.id,0)<r.limit&&(i!=LAST||c.day==19)&&(i!=MARCH||tension>=50)&&
            (i<15||i>=28||c.phase>=3)&&(i<23||i>=28||c.phase>=4);
    }
    public int select(Context c,RandomGenerator rng,IntPredicate matches){
        if(active>=0||c.now<quiet||c.blocked||c.phase<2||c.intensity<=0)return -1;
        double chance=Math.min(.9,(.13+tension*.005+(c.day==19?.24:0))*c.intensity*(c.creative?.7:1));
        if(rng.nextDouble()>=chance)return -1;
        int best=-1,sum=0;
        for(var r:RULES){
            if(r.weight==0||!eligible(r.index,c)||!matches.test(r.index))continue;
            int weight=r.weight+(r.index>=WALK?tension/12:0);
            if(!log.isEmpty()&&log.get(log.size()-1).id.equals(r.id))continue;
            if(rng.nextInt(sum+=weight)<weight)best=r.index;
        }
        return best;
    }
    public boolean offer(int i,long now,long target,String why){
        if(i<0||i>=ARRIVAL||active==i||queue.stream().anyMatch(p->p.index==i)||queue.size()>=4)return false;
        queue.add(new Pending(i,now+100,target,why));
        queue.sort(Comparator.comparingInt((Pending p)->-RULES.get(p.index).priority));
        if(active<0)state=State.WAITING;
        return true;
    }
    public boolean begin(long now,String world){
        queue.removeIf(p->p.expires<now);
        if(active>=0||queue.isEmpty()){if(active<0&&state==State.WAITING)state=State.IDLE;return false;}
        Pending p=queue.remove(0);active=p.index;pos=p.pos;cause=p.reason;dimension=world;
        until=now+RULES.get(active).duration;state=State.STARTING;return true;
    }
    public void note(int i,int day,long hour,String world,String result,String reason,long at){
        if(i<0||i>=RULES.size())return;
        String id=RULES.get(i).id;
        log.add(new Entry(day,Math.floorMod(hour,24000),id,world,result,reason,cooldowns.getOrDefault(id,0L),at));
        while(log.size()>32)log.remove(0);
    }
    public void started(long now,int day,long hour){
        if(state!=State.STARTING||active<0)return;
        var r=RULES.get(active);state=State.ACTIVE;last=now;
        counts.merge(r.id,1,Integer::sum);cooldowns.put(r.id,now+(day==19&&active==PALE?110:r.cooldown));
        note(active,day,hour,dimension,"ACTIVE",cause,pos);
    }
    public void finish(long now,int day,long hour,String why,boolean fail){
        if(active<0&&!queue.isEmpty()){
            for(var pending:queue)if(pending!=null&&pending.index>=0&&pending.index<ARRIVAL)
                note(pending.index,day,hour,dimension,"FAILED",why,pending.pos);
            quiet=Math.max(quiet,now+80);
        }
        queue.clear();
        if(active<0){state=now<quiet?State.COOLDOWN:State.IDLE;return;}
        var r=RULES.get(active);state=State.ENDING;
        long delay=fail?80:day==19?Math.min(240,r.global):r.global;
        quiet=Math.max(quiet,now+delay);if(fail){failure=r.id+" / "+why;cooldowns.put(r.id,now+400);}
        state=fail?State.FAILED:State.COMPLETED;
        note(active,day,hour,dimension,state.name(),why,pos);active=-1;until=0;
        tension=Math.max(0,tension-(fail?2:15));last=now;
    }
    public void recover(long now,int day){
        if(queue==null)queue=new ArrayList<>();if(log==null)log=new ArrayList<>();
        if(cooldowns==null)cooldowns=new HashMap<>();if(counts==null)counts=new HashMap<>();
        if(active>=ARRIVAL||active< -1)active=-1;
        if(dimension==null)dimension="";
        log.removeIf(e->e==null||e.id==null||e.result==null);
        while(log.size()>32)log.remove(0);
        if(active>=0||!queue.isEmpty())finish(now,day,0,"reload",true);
        if(active<0&&state!=State.FAILED)state=now<quiet?State.COOLDOWN:State.IDLE;
        tension=Math.max(0,Math.min(tension,100));
    }
    public Report report(Story.Person v,boolean tech,long now,int pending,int ready){
        var recent=new LinkedHashSet<String>();
        for(int i=log.size()-1;i>=0&&recent.size()<5;i--){
            var e=log.get(i);if(e.result.equals("ACTIVE")||e.result.equals("SEEN"))recent.add(e.id);
        }
        return new Report(v.encounters,v.chapters,v.insights,v.relics,v.seenSites,v.limit()-600,recent.toArray(String[]::new),
            tech?diagnostic(now,pending,ready):"");
    }
    public String diagnostic(long now,int pending,int ready){
        return (active<0?"—":RULES.get(active).id)+" / "+state+" · T "+tension+" · Δ "+Math.max(0,until-now)+" · CD "+Math.max(0,quiet-now)+
            " · Q "+queue.size()+" · P "+Integer.bitCount(pending)+" / "+Integer.bitCount(ready&31)+" · "+failure;
    }
}
