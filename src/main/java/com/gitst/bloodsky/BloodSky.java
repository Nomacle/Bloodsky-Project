package com.gitst.bloodsky;
import com.gitst.bloodsky.entity.Actor;
import com.gitst.bloodsky.network.Link;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
@Mod(BloodSky.MODID)
public class BloodSky {
    public static final String MODID="bloodsky";
    public BloodSky(FMLJavaModLoadingContext ctx){
        var bus=ctx.getModEventBus();
        software.bernie.geckolib.GeckoLib.initialize();
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->com.gitst.bloodsky.client.Veins::register);
        Content.register(bus);
        Actor.register(bus);
        ctx.registerConfig(ModConfig.Type.SERVER,Config.SERVER);
        ctx.registerConfig(ModConfig.Type.CLIENT,Config.CLIENT);
        Link.init();
    }
}
