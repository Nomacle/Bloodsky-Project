package com.gitst.bloodsky.world;

import com.gitst.bloodsky.campaign.Story;
import com.gitst.bloodsky.entity.Actor;
import com.gitst.bloodsky.event.Director;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static net.minecraft.commands.Commands.*;

@Mod.EventBusSubscriber(modid="bloodsky")
public final class Diagnostics {
    static final String[] IDS={"meadow","interior","archive","red","null","dream","nightmare","wonderland","overworld"};
    static Component msg(String key,Object... args){return Component.translatable("ui.bloodsky."+key,args);}
    static int list(CommandSourceStack src,String text){src.sendSuccess(()->Component.literal(text),false);return 1;}
    static int locate(CommandSourceStack src,int id)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var d=WorldBook.of(src.getServer());var p=src.getPlayerOrException();
        if(id<0)id=d.story.count()==5?0:d.story.count();
        if(!d.ready(id)||d.gates[id]==0){
            p.sendSystemMessage(msg(Works.wanted(d,id)?"preparing":"absent"));return 0;
        }
        d.checking.put(p.getUUID(),id);
        d.session(p).nextCheck=src.getServer().getTickCount()+400;
        p.sendSystemMessage(msg("checking"));return 1;
    }
    static void check(net.minecraft.server.MinecraftServer server,WorldBook d){
        if(d.checking.isEmpty()||server.getTickCount()%5!=0)return;
        var it=d.checking.entrySet().iterator();var entry=it.next();
        var p=server.getPlayerList().getPlayer(entry.getKey());int id=entry.getValue();
        if(p==null||!p.hasPermissions(2)){it.remove();return;}
        if(d.session(p).nextCheck<server.getTickCount()){it.remove();p.sendSystemMessage(msg("unknownSite"));return;}
        var w=server.overworld();
        if(!Works.survey(w,d,id))return;
        it.remove();
        if(!Works.validated(d,w,id)){p.sendSystemMessage(msg("unknownSite"));Works.release(d,w);return;}
        var center=d.center(id);var gate=center.offset(id==0?-3:0,1,2);
        var line=Component.translatable("ui.bloodsky.coords",IDS[id],gate.toShortString(),Component.literal("minecraft:overworld"));
        var safe=Passage.landing(w,center.offset(0,1,-4));
        if(safe!=null){
            String tp="/execute in minecraft:overworld run tp @s "+(safe.getX()+.5)+" "+safe.getY()+" "+(safe.getZ()+.5);
            line.withStyle(x->x.withUnderlined(true).withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,tp)));
        }
        p.sendSystemMessage(line);Works.release(d,w);
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e){
        var root=literal("bloodsky").requires(src->src.hasPermission(2));
        root.then(literal("help").executes(ctx->{
            for(int i=0;i<14;i++){int j=i;ctx.getSource().sendSuccess(()->msg("help"+j),false);}return 1;
        }));
        root.then(literal("status").executes(ctx->{
            var d=WorldBook.of(ctx.getSource().getServer());var s=d.story;
            int stage=ctx.getSource().getEntity() instanceof ServerPlayer p&&d.session(p).visual>=0?d.session(p).visual:d.calendar.visual();
            var routes=new java.util.ArrayList<String>();for(int i=0;i<5;i++)if(s.open(i))routes.add(IDS[i]);
            ctx.getSource().sendSuccess(()->msg("diag12",d.calendar.day,stage,s.phase,s.count(),String.join(", ",routes),Integer.bitCount(d.ready&31),msg(s.cured?"healed":d.calendar.sealed?"shutdown":"uncured")),false);return 1;
        }));
        var reset=literal("reset");
        for(var part:new String[]{"world","instance"})reset.then(literal(part).then(literal("confirm").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
            if(part.equals("world"))Finale.restart(d,p.server);else d.cue(p,"instanceReset");
            return 1;
        })));
        root.then(reset);
        var actors=literal("appear");var routes=literal("visit");var events=literal("event");
        var spawn=literal("spawn");var debug=literal("debug");var test=literal("spawn");
        root.then(literal("entity").then(literal("list").executes(c->list(c.getSource(),String.join(", ",Actor.NAMES)))));
        for(int j=0;j<=Actor.NAMES.length;j++){
            int i=j==Actor.NAMES.length?9:j;String name=j==Actor.NAMES.length?"vulto":Actor.NAMES[i];
            actors.then(literal(name).executes(c->invoke(c,i,false)));
            spawn.then(literal(name).executes(c->invoke(c,i,false)).then(argument("quantity",IntegerArgumentType.integer(1,20)).executes(c->{
                var p=c.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
                if(!Controls.allowed(p,d))return denied(p);
                int want=IntegerArgumentType.getInteger(c,"quantity");
                int got=0;
                if(i==9)got=Director.manualGroup(d,p,want);
                else for(int n=0;n<want;n++){var spawned=Actor.find(p,i,9,31,false);if(spawned==null)break;spawned.manual=true;got++;}
                p.sendSystemMessage(msg("spawnCount",got,want,name));return got;
            })));
            test.then(literal(name).executes(c->invoke(c,i,true)));
        }
        debug.then(test);
        debug.then(literal("structures").executes(ctx->{
            var d=WorldBook.of(ctx.getSource().getServer());
            for(int i=0;i<5;i++){
                var text=msg("structureInfo",IDS[i],com.gitst.bloodsky.campaign.Arrivals.EARLY[i]+1,(d.arrivals.rolled>>i)&1,
                    (d.arrivals.pending(d.ready)>>i)&1,d.ready(i)?1:0,d.story.open(i)?1:0,d.search[i],d.surveying==i?1:0);
                ctx.getSource().sendSuccess(()->text,false);
            }return 1;
        }));
        debug.then(literal("corruption").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
            var q=p.blockPosition().below();int day=d.session(p).visual<0?d.calendar.visual():d.session(p).visual;
            if(p.level()!=p.server.overworld())day=0;
            int material=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(p.level().getBlockState(q).getBlock());
            int grade=com.gitst.bloodsky.campaign.Blight.grade(day,d.campaign.hashCode(),q.getX(),q.getY(),q.getZ(),material);
            p.sendSystemMessage(msg("corruptionInfo",d.calendar.day,day,q.toShortString(),grade));return 1;
        }));
        root.then(spawn).then(debug);
        for(int j=0;j<Story.WORLDS.length;j++){
            int i=j;routes.then(literal(Story.WORLDS[i]).executes(ctx->{
                var p=ctx.getSource().getPlayerOrException();if(WorldBook.of(p.server).calendar.sealed)return Controls.rejected(p,"commandSealed");
                Passage.previewCommand(WorldBook.of(p.server),p,i);return 1;
            }));
        }
        Controls.install(root,events);
        root.then(actors).then(routes).then(events);
        var dream=literal("dream");
        var dims=literal("dimension");
        var locate=literal("locate");
        var portal=literal("portal");var prepare=literal("prepare");var release=literal("release");
        var byPortal=literal("portal").executes(ctx->locate(ctx.getSource(),-1));
        var byStructure=literal("structure");
        portal.then(literal("status").executes(ctx->{
            var d=WorldBook.of(ctx.getSource().getServer());
            for(int k=0;k<5;k++){int i=k;ctx.getSource().sendSuccess(()->msg("portalState",IDS[i],msg(d.ready(i)?"built":Works.wanted(d,i)?"preparing":"absent"),msg(d.ready(i+5)?"built":"absent"),msg(d.story.open(i)?"unlocked":"locked")),false);}
            return 1;
        }));
        dims.then(literal("list").executes(ctx->list(ctx.getSource(),String.join(", ",IDS))));
        for(int type=0;type<3;type++){
            int k=type;
            for(String key:k==0?new String[]{"normal","dream"}:new String[]{IDS[k+5]}){
                dream.then(literal(key).executes(c->session(c,k,30))
                    .then(argument("seconds",IntegerArgumentType.integer(5,600)).executes(c->session(c,k,IntegerArgumentType.getInteger(c,"seconds")))));
            }
        }
        dream.then(literal("stop").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();Dreams.wake(WorldBook.of(p.server),p);return 1;
        }));
        for(int n=0;n<IDS.length;n++){
            int i=n;String name=IDS[i];dims.then(literal(name).executes(ctx->visit(ctx,i)));
            if(i<5){
                for(String alias:new java.util.LinkedHashSet<>(java.util.List.of(name,Story.WORLDS[i],com.gitst.bloodsky.campaign.Plan.gateName(i)))){
                    byStructure.then(literal(alias).executes(ctx->locate(ctx.getSource(),i)));
                    byPortal.then(literal(alias).executes(ctx->locate(ctx.getSource(),i)));
                }
                locate.then(literal(name).executes(ctx->locate(ctx.getSource(),i)));
                release.then(literal(name).executes(ctx->{
                    var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
                    if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
                    d.prepared&=~(1<<i);d.setDirty();Game.say(p,"released");return 1;
                }));
                prepare.then(literal(name).executes(ctx->{
                    var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
                    if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
                    d.prepared|=1<<i;d.previews|=1<<i;d.setDirty();
                    p.sendSystemMessage(msg(d.ready(i)&&d.ready(i+5)?"built":"preparing"));return 1;
                }));
            }
        }
        root.then(portal.then(prepare).then(release));locate.then(byPortal).then(byStructure);
        root.then(locate).then(dims).then(dream.then(argument("id",IntegerArgumentType.integer(0,5)).executes(ctx->session(ctx,IntegerArgumentType.getInteger(ctx,"id")%3,30))));
        root.then(literal("return").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
            if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
            Dreams.cancel(d,p);d.session(p).preview=-1;Passage.back(d,p);return 1;
        }));
        root.then(literal("corruption").then(literal("auto").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
            if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
            d.session(p).visual=-1;d.cue(p,"visual");return 1;
        })).then(argument("percent",IntegerArgumentType.integer(0,20)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
            d.session(p).visual=IntegerArgumentType.getInteger(ctx,"percent");d.cue(p,"visual");return 1;
        })));
        root.then(literal("skip").then(literal("day").then(argument("day",IntegerArgumentType.integer(1,20)).executes(Diagnostics::skip))));
        root.then(literal("day").then(argument("day",IntegerArgumentType.integer(1,20)).executes(Diagnostics::skip)));
        root.then(literal("locate").then(argument("route",IntegerArgumentType.integer(1,5)).executes(ctx->{
            return locate(ctx.getSource(),IntegerArgumentType.getInteger(ctx,"route")-1);
        })));
        e.getDispatcher().register(root);
    }
    static int skip(CommandContext<CommandSourceStack> ctx)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
        int day=IntegerArgumentType.getInteger(ctx,"day");
        if(day==d.calendar.day&&!d.calendar.sealed)return Controls.detail(ctx);
        if(d.story.cured||d.story.phase==0||!d.calendar.skip(day,d.story.now,p.server.overworld().getDayTime()))return Controls.rejected(p,"commandDay");
        d.adjustedClock=true;Honors.days(d,p);
        for(var q:p.server.getPlayerList().getPlayers())Director.stop(d,q,"calendar",false);
        for(var t:d.sessions.values())t.visual=-1;d.eject=d.calendar.sealed;
        if(day>=3&&d.story.phase<3)d.story.advance(3);else if(day==2&&d.story.phase==1)d.story.advance(2);
        d.arrivals.poll(day,()->p.server.overworld().random.nextBoolean());d.sync(p.server,"dawn");return 1;
    }
    static int session(CommandContext<CommandSourceStack> ctx,int type,int seconds)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
        if(!Controls.allowed(p,d)||d.person(p).preview||d.session(p).travel>=0)return denied(p);
        Dreams.begin(d,p,type);
        var job=d.rooms.get(p.getUUID());if(job==null)return Controls.rejected(p,"commandDream");
        job.duration=seconds*20;job.command=true;return 1;
    }
    static int visit(CommandContext<CommandSourceStack> ctx,int i)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
        if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
        if(Dreams.inside(p))Dreams.wake(d,p);
        if(i<5||i==8)if(Works.index(p.level())>=0)Passage.back(d,p);
        Dreams.cancel(d,p);d.session(p).preview=-1;
        if(i<5)Passage.previewCommand(d,p,i);else if(i<8)Dreams.trial(d,p,i-5);else if(p.level()!=p.server.overworld()){
            var q=Passage.home(p,p.server.overworld().getSharedSpawnPos());if(q!=null)Passage.jump(d,p,p.server.overworld(),q,p.getYRot(),0);
        }
        return 1;
    }
    static int invoke(CommandContext<CommandSourceStack> ctx,int i,boolean debug)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var p=ctx.getSource().getPlayerOrException();var d=WorldBook.of(p.server);
        if(d.calendar.sealed)return Controls.rejected(p,"commandSealed");
        int count=p.serverLevel().getEntitiesOfClass(Actor.class,p.getBoundingBox().inflate(72),a->a.kind==i).size();
        if(debug)p.sendSystemMessage(msg("spawnInfo",Actor.NAMES[i],d.calendar.day,count,i==9?Integer.toString(com.gitst.bloodsky.campaign.EventDirector.cap(d.calendar.day,d.calendar.left())):"—",
            i==9?Math.max(0,d.person(p).director.shadows-d.story.now):Math.max(0,d.person(p).director.visitors-d.story.now)));
        var entity=i==9?(count>=20?null:Actor.pale(p,false,0,0)):Actor.find(p,i,i==12?16:7,i==12?30:17,false);
        if(entity==null){Game.say(p,count>0?"localLimit":"spawnSpace");return 0;}
        entity.manual=true;p.sendSystemMessage(msg("spawned",Actor.NAMES[i],entity.blockPosition().toShortString()));return 1;
    }
    static int denied(ServerPlayer p){Game.say(p,"blockedtest");return 0;}
}
