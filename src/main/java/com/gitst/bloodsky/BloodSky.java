package com.gitst.bloodsky;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(BloodSky.MODID)
public class BloodSky {

    public static final String MODID = "bloodsky";

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Blocks

    public static final RegistryObject<Block> FRACTURE =
            BLOCKS.register("fracture",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)));

    public static final RegistryObject<Block> QUESTION =
            BLOCKS.register("question",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_LIGHT_BLUE)));

    public static final RegistryObject<Block> EXCLAMATION =
            BLOCKS.register("exclamation",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)));

    public static final RegistryObject<Block> CROSS =
            BLOCKS.register("cross",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)));

    public static final RegistryObject<Block> DOT =
            BLOCKS.register("dot",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)));

    public static final RegistryObject<Block> BLOOD_PLATE =
            BLOCKS.register("blood_plate",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)));

    // Block Items

    public static final RegistryObject<Item> FRACTURE_ITEM =
            ITEMS.register("fracture",
                    () -> new BlockItem(FRACTURE.get(), new Item.Properties()));

    public static final RegistryObject<Item> QUESTION_ITEM =
            ITEMS.register("question",
                    () -> new BlockItem(QUESTION.get(), new Item.Properties()));

    public static final RegistryObject<Item> EXCLAMATION_ITEM =
            ITEMS.register("exclamation",
                    () -> new BlockItem(EXCLAMATION.get(), new Item.Properties()));

    public static final RegistryObject<Item> CROSS_ITEM =
            ITEMS.register("cross",
                    () -> new BlockItem(CROSS.get(), new Item.Properties()));

    public static final RegistryObject<Item> DOT_ITEM =
            ITEMS.register("dot",
                    () -> new BlockItem(DOT.get(), new Item.Properties()));

    public static final RegistryObject<Item> BLOOD_PLATE_ITEM =
            ITEMS.register("blood_plate",
                    () -> new BlockItem(BLOOD_PLATE.get(), new Item.Properties()));

    // Item Glitch

    public static final RegistryObject<Item> GLITCH =
            ITEMS.register("glitch",
                    () -> new Item(new Item.Properties()
                            .food(new FoodProperties.Builder()
                                    .alwaysEat()
                                    .nutrition(1)
                                    .saturationMod(2f)
                                    .build())));

    // Creative Tab

    public static final RegistryObject<CreativeModeTab> BLOODSKY_TAB =
            CREATIVE_MODE_TABS.register("bloodsky_tab",
                    () -> CreativeModeTab.builder()
                            .title(net.minecraft.network.chat.Component.translatable("itemGroup.bloodsky_tab"))
                            .withTabsBefore(CreativeModeTabs.COMBAT)
                            .icon(() -> GLITCH.get().getDefaultInstance())
                            .displayItems((parameters, output) -> {

                                output.accept(GLITCH.get());

                                output.accept(FRACTURE_ITEM.get());
                                output.accept(QUESTION_ITEM.get());
                                output.accept(EXCLAMATION_ITEM.get());
                                output.accept(CROSS_ITEM.get());
                                output.accept(DOT_ITEM.get());
                                output.accept(BLOOD_PLATE_ITEM.get());

                            })
                            .build());

    public BloodSky(FMLJavaModLoadingContext context) {

        IEventBus modEventBus = context.getModEventBus();

        modEventBus.addListener(this::commonSetup);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);

        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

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

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("Servidor iniciando.");
    }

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