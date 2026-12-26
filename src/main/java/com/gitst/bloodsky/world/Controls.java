package com.gitst.bloodsky.world;

import com.gitst.bloodsky.campaign.*;
import com.gitst.bloodsky.event.Director;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import static net.minecraft.commands.Commands.*;
import static com.gitst.bloodsky.world.Diagnostics.*;

final class Controls {
    static ServerPlayer player(CommandContext<CommandSourceStack> c)throws CommandSyntaxException{return c.getSource().getPlayerOrException();}
    static WorldBook data(CommandContext<CommandSourceStack> c){return WorldBook.of(c.getSource().getServer());}
    static int rejected(ServerPlayer p,String reason){Game.say(p,reason);return 0;}
    static boolean allowed(ServerPlayer p,WorldBook d){
        return !d.calendar.sealed&&!d.calendar.pending&&!Dreams.inside(p)&&!d.rooms.containsKey(p.getUUID());
    }
    static int detail(CommandContext<CommandSourceStack> c)throws CommandSyntaxException{
        var p=player(c);var d=data(c);p.sendSystemMessage(msg("reading",d.calendar.day,d.story.phase,d.story.count(),
            d.person(p).director.diagnostic(d.story.now,d.arrivals.pending(d.ready),d.ready)));return 1;
    }
    static int update(CommandContext<CommandSourceStack> c,int step,int portal,int stone)throws CommandSyntaxException{
        var p=player(c);var d=data(c);var s=d.story;
        if(!allowed(p,d)||d.person(p).preview||d.session(p).travel>=0||s.ending>0||s.cured)return denied(p);
        boolean old=Milestones.granted(s,stone);
        int before=s.count();
        if(stone>=0){
            if(old){
                Game.restore(p,Story.STONES[stone]);
                p.sendSystemMessage(msg("alreadyStone",s.phase,s.count()));return 1;
            }
            if(!Milestones.give(s,stone))return rejected(p,"progressOrder");
        }else if(!Milestones.reach(s,step))return rejected(p,"progressOrder");
        if(s.count()>before||s.cured)d.adjustedProgress=true;
        d.supplied|=s.stones&~((1<<before)-1);
        if(s.count()>before)Honors.stones(d,p);
        if(s.cured)Game.settle(d,p.server);
        var v=d.person(p);v.intro=true;if(s.phase>=2)v.raised=true;
        Game.restore(p,"bloodsky_book");
        if(s.phase>=3)d.arrivals.requested|=1;
        if(s.phase>=4){
            int mask=(1<<Math.min(5,Math.max(s.phase-3,portal+1)))-1;
            d.arrivals.requested|=mask;d.previews|=mask;d.prepared&=~mask;
        }
        for(int i=before;i<s.count();i++)Game.restore(p,Story.STONES[i]);
        if(s.phase==10)Game.scene(d,p,"resolved");
        else Game.scene(d,p,before<s.count()?"stone_take":"sync");
        p.sendSystemMessage(msg("updated",s.phase,s.count()));return 1;
    }
    static int unlock(CommandContext<CommandSourceStack> c,int i)throws CommandSyntaxException{
        return update(c,Math.max(data(c).story.phase,4+i),i,-1);
    }
    static int chapter(CommandContext<CommandSourceStack> c,int flag)throws CommandSyntaxException{
        var p=player(c);var d=data(c);if(!allowed(p,d))return denied(p);
        var v=d.person(p);v.chapters|=flag;d.setDirty();d.cue(p,"sync");Game.say(p,"chapterUnlocked");return 1;
    }
    static int repair(CommandContext<CommandSourceStack> c)throws CommandSyntaxException{
        var d=data(c);var p=player(c);if(!allowed(p,d))return denied(p);
        d.story.repair();
        for(int i=0;i<5;i++){
            if(d.gates[i]==0)d.ready&=~(1<<i);
            if(d.story.open(i)){d.arrivals.requested|=1<<i;d.previews|=1<<i;}
            d.retry[i]=0;
        }
        if(d.person(p).nightmare>=0&&!Dreams.inside(p))d.person(p).nightmare=-1;
        Director.stop(d,p,"repair",false);d.sync(p.server,"sync");return detail(c);
    }
    static int event(CommandContext<CommandSourceStack> c,int index,boolean halt)throws CommandSyntaxException{
        var d=data(c);var p=player(c);if(!allowed(p,d))return denied(p);
        var a=d.person(p).director;
        boolean done=halt?(index<0||a.active==index||a.queue.stream().anyMatch(q->q.index()==index))&&Director.stop(d,p,"command",false)
            :Director.stage(d,p,index,p.blockPosition());
        if(!done){Game.say(p,"noEvent");return 0;}
        return detail(c);
    }
    static void install(LiteralArgumentBuilder<CommandSourceStack> root,LiteralArgumentBuilder<CommandSourceStack> events){
        Rewards.install(root);
        var fire=literal("trigger");var stop=literal("stop").executes(c->event(c,-1,true));
        for(var r:EventDirector.RULES)if(r.index()<EventDirector.ARRIVAL){
            fire.then(literal(r.id()).executes(c->event(c,r.index(),false)));
            stop.then(literal(r.id()).executes(c->event(c,r.index(),true)));
            events.then(literal(r.id()).executes(c->event(c,r.index(),false)));
        }
        events.then(fire).then(stop).then(literal("status").executes(Controls::detail))
            .then(literal("list").executes(c->list(c.getSource(),String.join(", ",EventDirector.RULES.stream().map(EventDirector.Rule::id).toList()))));
        for(boolean on:new boolean[]{true,false})root.then(literal("debug").then(literal(on?"on":"off").executes(c->{
            var p=player(c);var d=data(c);d.session(p).debug=on;d.cue(p,"sync");Game.say(p,on?"debugOn":"debugOff");return 1;
        })));
        root.then(literal("day").then(literal("get").executes(Controls::detail))
            .then(literal("set").then(argument("day",IntegerArgumentType.integer(1,20)).executes(Diagnostics::skip))));
        root.then(literal("corruption").then(literal("get").executes(c->{
            var p=player(c);var d=data(c);int override=d.session(p).visual;
            p.sendSystemMessage(msg("stage",override<0?d.calendar.visual():override));return 1;
        })).then(literal("set").then(argument("percent",IntegerArgumentType.integer(0,20)).executes(c->{
            var p=player(c);var d=data(c);if(!allowed(p,d))return denied(p);
            d.session(p).visual=IntegerArgumentType.getInteger(c,"percent");d.cue(p,"visual");return 1;
        }))));
        var stones=literal("stone");var portal=literal("portal");var worlds=literal("dimension");var chapters=literal("chapter");
        var objectives=literal("complete");
        for(int j=0;j<5;j++){
            int i=j;String id=Story.STONES[i];
            for(String key:new String[]{id,id.replace("_stone","")})stones.then(literal(key).executes(c->update(c,0,-1,i)));
            objectives.then(literal(id).executes(c->update(c,0,-1,i)));
            portal.then(literal(""+(i+1)).executes(c->unlock(c,i)));
            for(String key:new java.util.LinkedHashSet<>(java.util.List.of(IDS[i],Story.WORLDS[i])))worlds.then(literal(key).executes(c->unlock(c,i)));
            chapters.then(literal(IDS[i]).executes(c->chapter(c,1<<i)));
        }
        portal.then(literal("all").executes(c->unlock(c,4)));worlds.then(literal("all").executes(c->unlock(c,4)));
        chapters.then(literal("bestiary").executes(c->chapter(c,32))).then(literal("dreams").executes(c->chapter(c,64)))
            .then(literal("all").executes(c->chapter(c,127)));
        stones.then(literal("all").executes(c->{
            int result=update(c,9,4,-1);if(result==1)for(String id:Story.STONES)Game.restore(player(c),id);return result;
        }));
        root.then(literal("give").then(stones)).then(literal("unlock").then(portal).then(worlds).then(chapters));
        objectives.then(literal("ritual").executes(c->update(c,10,-1,-1))).then(literal("first_gate").executes(c->unlock(c,0)));
        root.then(literal("progress").then(literal("get").executes(Controls::detail))
            .then(literal("set").then(argument("step",IntegerArgumentType.integer(1,10)).executes(c->update(c,IntegerArgumentType.getInteger(c,"step"),-1,-1))))
            .then(literal("advance").executes(c->update(c,data(c).story.phase+1,-1,-1)))
            .then(objectives).then(literal("repair").executes(Controls::repair)));
    }
}
