package com.gitst.bloodsky.creative;

import com.gitst.bloodsky.BloodSky;
import com.gitst.bloodsky.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {

    // =========================================================
    // CREATIVE TAB REGISTER
    // =========================================================

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BloodSky.MODID);

    // =========================================================
    // BLOODSKY TAB
    // =========================================================

    public static final RegistryObject<CreativeModeTab> BLOODSKY_TAB =
            CREATIVE_MODE_TABS.register("bloodsky_tab",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.bloodsky_tab"))
                            .withTabsBefore(CreativeModeTabs.COMBAT)
                            .icon(() -> ModItems.GLITCH.get().getDefaultInstance())
                            .displayItems((parameters, output) -> {

                                // Itens
                                output.accept(ModItems.GLITCH.get());
                                output.accept(ModItems.BLOOD.get());

                                // Blocos
                                output.accept(ModItems.GLITCH_PORTAL_ITEM.get());
                                output.accept(ModItems.FRACTURE_PORTAL_ITEM.get());

                                output.accept(ModItems.DOT_ITEM.get());
                                output.accept(ModItems.EXCLAMATION_ITEM.get());
                                output.accept(ModItems.QUESTION_ITEM.get());

                                output.accept(ModItems.CROSS_ITEM.get());
                                output.accept(ModItems.FRACTURE_ITEM.get());

                                output.accept(ModItems.BLOOD_PLATE_ITEM.get());
                                output.accept(ModItems.STEAK_BLOCK_ITEM.get());

                            })
                            .build());

    // =========================================================
    // REGISTER
    // =========================================================

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}