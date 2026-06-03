package com.gitst.bloodsky;

import com.gitst.bloodsky.block.ModBlocks;
import com.gitst.bloodsky.creative.ModCreativeTabs;
import com.gitst.bloodsky.item.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

@Mod(BloodSky.MODID)
public class BloodSky {

    public static final String MODID = "bloodsky";

    private static final Logger LOGGER = LogUtils.getLogger();

    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public BloodSky(FMLJavaModLoadingContext context) {

        IEventBus modEventBus = context.getModEventBus();

        modEventBus.addListener(this::commonSetup);

        // =====================================================
        // REGISTROS DO MOD
        // =====================================================

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);

        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    // =========================================================
    // COMMON SETUP
    // =========================================================

    private void commonSetup(final FMLCommonSetupEvent event) {

        LOGGER.info("BloodSky carregado.");

        if (Config.logDirtBlock) {
            LOGGER.info("DIRT BLOCK >> {}",
                    ForgeRegistries.BLOCKS.getKey(Blocks.DIRT));
        }

        LOGGER.info(Config.magicNumberIntroduction + Config.magicNumber);

        Config.items.forEach(item ->
                LOGGER.info("ITEM >> {}", item));
    }

    // =========================================================
    // SERVER EVENTS
    // =========================================================

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("Servidor iniciando.");
    }

    // =========================================================
    // CLIENT EVENTS
    // =========================================================

    @Mod.EventBusSubscriber(
            modid = MODID,
            bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT
    )
    public static class ClientModEvents {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {

            LOGGER.info("Cliente iniciado.");
            LOGGER.info("Jogador: {}",
                    Minecraft.getInstance().getUser().getName());
        }
    }
}