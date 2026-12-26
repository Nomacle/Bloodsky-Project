package com.gitst.bloodsky.network;

import com.google.gson.Gson;
import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.world.Game;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Link {
    public record Request(int action,int arg){}
    public record View(int phase,int stones,int memories,int ending,boolean intro,boolean raised,boolean leader,
        int familiar,int page,int route,long elapsed,long[] gates,int ready,String cue,int arg,long position,int moon,int desk,boolean closed,boolean signed,int day,long left,int decay,boolean pending,boolean sealed,int dream,int dreamTicks,boolean answered,boolean note,int stage,int discovered,int observed,boolean preview,boolean ringing,boolean clock,int collapse,String campaign,String folder,com.gitst.bloodsky.campaign.EventDirector.Report report){}
    static final Gson json=new Gson();
    public record Tint(int id,java.util.UUID uuid,boolean dark){}
    public record Motion(int id,java.util.UUID uuid,int gesture,int duration){}
    public static Consumer<Motion> animate;
    public static void move(ServerPlayer player,int gesture,int duration){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->player),new Motion(player.getId(),player.getUUID(),gesture,duration));
    }
    public static Consumer<Tint> tint;
    public static Consumer<View> show;
    static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(Content.id("journal"),()->"6","6"::equals,"6"::equals);
    public record Charge(boolean equipped,int recall,int rescue){}
    public static Consumer<Charge> display;
    public static void anchor(ServerPlayer p,boolean worn,int recall,int rescue){
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new Charge(worn,recall,rescue));
    }
    public static void init(){
        CHANNEL.messageBuilder(Charge.class,4,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->{b.writeBoolean(m.equipped);b.writeVarInt(m.recall);b.writeVarInt(m.rescue);})
            .decoder(b->new Charge(b.readBoolean(),b.readVarInt(),b.readVarInt()))
            .consumerMainThread((p,c)->{if(display!=null)display.accept(p);}).add();
        CHANNEL.messageBuilder(Motion.class,3,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((t,b)->{b.writeVarInt(t.id);b.writeUUID(t.uuid);b.writeByte(t.gesture);b.writeVarInt(t.duration);})
            .decoder(b->new Motion(b.readVarInt(),b.readUUID(),b.readByte(),b.readVarInt()))
            .consumerMainThread((p,c)->{if(animate!=null)animate.accept(p);}).add();
        CHANNEL.messageBuilder(Tint.class,2,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((t,b)->{b.writeVarInt(t.id());b.writeUUID(t.uuid());b.writeBoolean(t.dark());})
            .decoder(b->new Tint(b.readVarInt(),b.readUUID(),b.readBoolean()))
            .consumerMainThread((p,c)->{if(tint!=null)tint.accept(p);}).add();
        CHANNEL.messageBuilder(Request.class,0,NetworkDirection.PLAY_TO_SERVER)
            .encoder((p,b)->{b.writeByte(p.action);b.writeByte(p.arg);})
            .decoder(b->new Request(b.readByte(),b.readByte()))
            .consumerMainThread((p,c)->{
                ServerPlayer s=c.get().getSender();
                if(s!=null&&s.isAlive()&&p.action>=0&&p.action<=18&&p.arg>=0&&p.arg<64)Game.request(s,p.action,p.arg);
            }).add();
        CHANNEL.messageBuilder(View.class,1,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((p,b)->b.writeUtf(json.toJson(p),8192))
            .decoder(b->json.fromJson(b.readUtf(8192),View.class))
            .consumerMainThread((p,c)->{if(show!=null)show.accept(p);}).add();
    }
    public static void mark(net.minecraft.world.entity.Mob m,ServerPlayer viewer,boolean dark){
        var msg=new Tint(m.getId(),m.getUUID(),dark);
        if(viewer==null)CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(()->m),msg);
        else CHANNEL.send(PacketDistributor.PLAYER.with(()->viewer),msg);
    }
    public static void send(ServerPlayer p,View view){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),view);}
    public static void ask(int action,int arg){CHANNEL.sendToServer(new Request(action,arg));}
}
