package com.gitst.bloodsky.cinematic;

import net.minecraftforge.fml.ModList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.Map;

/** Optional server adapter. Do not resolve the library until a registered scene is requested. */
public final class CutsceneBridge {
    private CutsceneBridge(){}
    private static Class<?> manager() throws ClassNotFoundException {
        return Class.forName("net.thewinnt.cutscenes.CutsceneManager");
    }
    public static boolean available(){return ModList.get().isLoaded("cutscene_api");}
    public static boolean start(ResourceLocation scene,Vec3 origin,Vec3 rotation,Vec3 pathRotation,ServerPlayer player){
        if(!available())return false;
        try{
            var api=manager();
            if(!((Map<?,?>)api.getField("REGISTRY").get(null)).containsKey(scene))return false;
            api.getMethod("startCutscene",ResourceLocation.class,Vec3.class,Vec3.class,Vec3.class,ServerPlayer.class)
                .invoke(null,scene,origin,rotation,pathRotation,player);
            return true;
        }catch(ReflectiveOperationException|LinkageError ex){return false;}
    }
    public static boolean stop(ServerPlayer player){
        if(!available())return false;
        try{manager().getMethod("stopCutscene",ServerPlayer.class).invoke(null,player);return true;}
        catch(ReflectiveOperationException|LinkageError ex){return false;}
    }
}
