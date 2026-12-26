package com.gitst.bloodsky.world;

import com.gitst.bloodsky.campaign.Legacy;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import static net.minecraft.commands.Commands.*;

final class Rewards {
    static void install(LiteralArgumentBuilder<CommandSourceStack> root){
        var adv=literal("advancement");
        for(String action:List.of("grant","revoke")){
            var node=literal(action);
            for(String id:Legacy.IDS)node.then(target(literal(id),action,id));
            node.then(target(literal("all"),action,"all"));
            adv.then(node);
        }
        for(String action:List.of("list","repair","diagnose"))adv.then(target(literal(action),action,""));
        var test=literal("test");
        for(boolean enabled:new boolean[]{true,false})test.then(literal(enabled?"on":"off").executes(c->{
            var p=c.getSource().getPlayerOrException();
            WorldBook.of(p.server).session(p).testHonors=enabled;
            Game.say(p,enabled?"honorsOn":"honorsOff");
            return 1;
        }));
        root.then(adv.then(test));
        var amulet=literal("amulet");
        for(String action:List.of("give","status","diagnose","reset")){
            var node=literal(action).then(argument("player",EntityArgument.player()).executes(c->
                amulet(c.getSource(),EntityArgument.getPlayer(c,"player"),action)));
            amulet.then(action.equals("reset")?literal("cooldown").then(node):node);
        }
        root.then(amulet);
    }
    static LiteralArgumentBuilder<CommandSourceStack> target(LiteralArgumentBuilder<CommandSourceStack> node,String op,String id){
        return node.executes(c->run(c.getSource(),c.getSource().getPlayerOrException(),op,id))
            .then(argument("players",EntityArgument.players()).executes(c->{
                int processed=0;
                for(var p:EntityArgument.getPlayers(c,"players"))processed+=run(c.getSource(),p,op,id);
                return processed;
            }));
    }
    static int run(CommandSourceStack src,ServerPlayer p,String op,String id){
        var d=WorldBook.of(p.server);var h=d.history(p);String name=p.getScoreboardName();
        if(op.equals("list")||op.equals("diagnose")){
            List<String> info=new ArrayList<>();int ready=0,done=0;
            for(String key:Legacy.IDS){
                var a=Honors.find(p,key);
                boolean ok=a!=null&&a.getCriteria().containsKey("seen");
                boolean got=ok&&p.getAdvancements().getOrStartProgress(a).isDone();
                if(ok)ready++;if(got)done++;
                if(op.equals("list")||!ok||!got&&h.facts.contains(key))
                    info.add((!ok?"!":got?"+":h.revoked.contains(key)?"×":h.facts.contains(key)?"*":"-")+key);
            }
            src.sendSuccess(()->Component.literal(name+"  "+String.join("  ",info)),false);
            return report(src,"tree",name,ready,done,h.facts.size(),d.story.phase,d.story.cured,d.adjustedProgress);
        }
        if(op.equals("repair")){
            int count=Honors.repair(d,p,true);Anchor.deliver(d,p);
            return report(src,"repaired",name,count);
        }
        int changes=0;boolean grant=op.equals("grant");
        for(String key:id.equals("all")?Legacy.IDS:List.of(id)){
            if(grant)h.revoked.remove(key);else h.revoked.add(key);
            if(Honors.change(p,key,grant))changes++;
        }
        d.setDirty();p.getAdvancements().flushDirty(p);
        return report(src,"changed",name,op,changes);
    }
    static int amulet(CommandSourceStack src,ServerPlayer p,String op){
        var d=WorldBook.of(p.server);var h=d.history(p);long time=Anchor.now(p);String name=p.getScoreboardName();
        if(op.equals("give")){
            if(!Anchor.insert(p)){src.sendFailure(Component.translatable("ui.bloodsky.full"));return 0;}
            return report(src,"testItem",name);
        }
        if(op.equals("reset")){h.rescueAt=h.returnAt=0;d.setDirty();Anchor.refresh(d,p,true);}
        boolean active=Anchor.equipped(p);
        if(op.equals("diagnose"))report(src,"attribute",name,
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getModifier(Anchor.HEALTH)!=null,
            p.getMaxHealth(),p.getInventory().getFreeSlot()>=0,d.story.cured);
        return report(src,"amulet",name,active,h.delivered,h.pending(),Math.max(0,h.returnAt-time+19)/20,Math.max(0,h.rescueAt-time+19)/20);
    }
    static int report(CommandSourceStack src,String key,Object... values){
        src.sendSuccess(()->Component.translatable("anchor.bloodsky."+key,values),false);return 1;
    }
}
