package com.gitst.bloodsky.item;

import com.gitst.bloodsky.BloodSky;
import com.gitst.bloodsky.block.ModBlocks;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    // =========================================================
    // ITEM REGISTER
    // =========================================================

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BloodSky.MODID);

    // =========================================================
    // ITEMS
    // =========================================================

    // Item consumível principal
    public static final RegistryObject<Item> GLITCH =
            ITEMS.register("glitch",
                    () -> new Item(new Item.Properties()
                            .food(new FoodProperties.Builder()
                                    .alwaysEat()
                                    .nutrition(1)
                                    .saturationMod(2f)
                                    .build())));

    // Material orgânico
    public static final RegistryObject<Item> BLOOD =
            ITEMS.register("blood",
                    () -> new Item(new Item.Properties()));

    // =========================================================
    // BLOCK ITEMS
    // =========================================================

    public static final RegistryObject<Item> FRACTURE_ITEM =
            ITEMS.register("fracture",
                    () -> new BlockItem(
                            ModBlocks.FRACTURE.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> FRACTURE_PORTAL_ITEM =
            ITEMS.register("fracture_portal",
                    () -> new BlockItem(
                            ModBlocks.FRACTURE_PORTAL.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> QUESTION_ITEM =
            ITEMS.register("question",
                    () -> new BlockItem(
                            ModBlocks.QUESTION.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> EXCLAMATION_ITEM =
            ITEMS.register("exclamation",
                    () -> new BlockItem(
                            ModBlocks.EXCLAMATION.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> CROSS_ITEM =
            ITEMS.register("cross",
                    () -> new BlockItem(
                            ModBlocks.CROSS.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> DOT_ITEM =
            ITEMS.register("dot",
                    () -> new BlockItem(
                            ModBlocks.DOT.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> BLOOD_PLATE_ITEM =
            ITEMS.register("blood_plate",
                    () -> new BlockItem(
                            ModBlocks.BLOOD_PLATE.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> GLITCH_PORTAL_ITEM =
            ITEMS.register("glitch_portal",
                    () -> new BlockItem(
                            ModBlocks.GLITCH_PORTAL.get(),
                            new Item.Properties()));

    public static final RegistryObject<Item> STEAK_BLOCK_ITEM =
            ITEMS.register("steak_block",
                    () -> new BlockItem(
                            ModBlocks.STEAK_BLOCK.get(),
                            new Item.Properties()));

    // =========================================================
    // REGISTER
    // =========================================================

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}