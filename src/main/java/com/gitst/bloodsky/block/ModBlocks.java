package com.gitst.bloodsky.block;

import com.gitst.bloodsky.BloodSky;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {

    // =========================================================
    // BLOCK REGISTER
    // =========================================================

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, BloodSky.MODID);

    // =========================================================
    // BLOCKS
    // =========================================================

    // Fracture - rachadura na realidade
    public static final RegistryObject<Block> FRACTURE =
            BLOCKS.register("fracture",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .instabreak()
                            .noLootTable()));

    // Fracture Portal - rachadura utilizada como portal
    public static final RegistryObject<Block> FRACTURE_PORTAL =
            BLOCKS.register("fracture_portal",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .noCollission()));

    // ? - bloco misterioso relacionado ao céu
    public static final RegistryObject<Block> QUESTION =
            BLOCKS.register("question",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_LIGHT_BLUE)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()));

    // ! - bloco do céu vermelho corrompido
    public static final RegistryObject<Block> EXCLAMATION =
            BLOCKS.register("exclamation",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()));

    // Cross - usado em estruturas anômalas
    public static final RegistryObject<Block> CROSS =
            BLOCKS.register("cross",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .noCollission()));

    // . - vazio
    public static final RegistryObject<Block> DOT =
            BLOCKS.register("dot",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)
                            .instabreak()
                            .noLootTable()));

    // Material orgânico vivo
    public static final RegistryObject<Block> BLOOD_PLATE =
            BLOCKS.register("blood_plate",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)
                            .strength(1.0F)));

    // Portal relacionado às falhas da realidade
    public static final RegistryObject<Block> GLITCH_PORTAL =
            BLOCKS.register("glitch_portal",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .noCollission()));

    // Bloco de carne viva
    public static final RegistryObject<Block> STEAK_BLOCK =
            BLOCKS.register("steak_block",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)
                            .strength(1.0F)));

    // =========================================================
    // REGISTER
    // =========================================================

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}