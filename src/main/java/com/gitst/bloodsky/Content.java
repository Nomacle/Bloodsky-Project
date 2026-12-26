package com.gitst.bloodsky;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import com.gitst.bloodsky.block.Prop;

public final class Content {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"bloodsky");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"bloodsky");
    static final DeferredRegister<SoundEvent> AUDIO=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,"bloodsky");
    static final DeferredRegister<CreativeModeTab> TAB=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"bloodsky");
    public static final Map<String,RegistryObject<Block>> blocks=new LinkedHashMap<>();
    public static final Map<String,RegistryObject<Item>> items=new LinkedHashMap<>();
    public static final Map<String,RegistryObject<SoundEvent>> sounds=new LinkedHashMap<>();
    public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("bloodsky",path);}
    public static Item item(String path){return items.get(path).get();}
    public static Block block(String path){return blocks.get(path).get();}
    public static void register(IEventBus bus){
        for(String n:"glitch_portal fracture dot question exclamation cross blood_plate steak_block memory_glass silent_stone white_grass forgotten_wood artificial_sky fluorescent_light old_wallpaper endless_carpet red_sandstone static_block empty_frame memory_core cloud_step old_phone school_desk music_box white_chair white_flower wall_clock picture meadow_gate interior_gate archive_gate red_gate null_gate cracked_dirt withered_grass fractured_stone cracked_planks dark_trunk pale_leaves dream_moss dream_petal night_brick wonder_tile last_sign crack_1 crack_2 crack_3".split(" ")){
            blocks.put(n,BLOCKS.register(n,()->Prop.create(n)));
            items.put(n,ITEMS.register(n,()->new BlockItem(block(n),new Item.Properties())));
        }
        for(String n:"smile_voice smile_cry pale_step pale_breath book_open page_turn book_close step_echo knock wall_mining door_creak breath distant_cry wind static phone_ring clock_tick desk_hum drawer shepherd_bell tower_bell listener_repeat mother_wood portal_open portal_cross portal_return stone_take memory_found music_box chair_slide dream_wake core_align music.yesterday music.yesterday_resolved music.someone_else music.sixteen_thirty music.fluorescent music.no_signal music.familiar_places music.it_remembers music.mother music.red_horizon music.everything_we_lost music.home music.until_next_time music.empty_music".split(" "))
            sounds.put(n,AUDIO.register(n,()->SoundEvent.createVariableRangeEvent(id(n))));
        for(String n:"glitch blood bloodsky_book hour_stone echo_stone name_stone distance_stone absence_stone memory_fragment broken_clock false_compass old_key cassette_tape recorder camera anchor reality_anchor last_memory blank_sign disc_meadow disc_archive disc_home oneiric_petal stopped_watch forgotten_photo dream_key disc_lost".split(" "))
            items.put(n,ITEMS.register(n,()->switch(n){
                case "glitch" -> new Item(new Item.Properties().food(new FoodProperties.Builder().alwaysEat().nutrition(1).saturationMod(2f).build()));
                case "reality_anchor" -> new com.gitst.bloodsky.world.Anchor();
                case "blood" -> new Item(new Item.Properties());
                case "disc_meadow" -> disc(5,"sixteen_thirty",96);
                case "disc_archive" -> disc(8,"it_remembers",110);
                case "disc_home" -> disc(11,"home",80);
                case "disc_lost" -> disc(9,"familiar_places",84);
                default -> new Item(new Item.Properties().stacksTo(1));
            }));
        int[] shells={0x171622,0x766674,0xb5a286,0x716558,0x668641,0x4c4c57,0xcac8be,0x763b35,0xeeeae1,0xfffdf6,0xb3aa99,0x504439,0x17151c,0x74293c,0x717e88};
        int[] marks={0xffedc3,0xc3918d,0x734f30,0xdbbb81,0xc6ca82,0xab9182,0x8297ad,0xe4af64,0x211928,0xc7d0dc,0x484642,0xfcb553,0xede5c8,0xf5c572,0xe2e2d4};
        for(int k=0;k<shells.length;k++){
            int i=k;String n=com.gitst.bloodsky.entity.Actor.NAMES[i]+"_spawn_egg";
            items.put(n,ITEMS.register(n,()->new net.minecraftforge.common.ForgeSpawnEggItem(com.gitst.bloodsky.entity.Actor.ALL.get(i),shells[i],marks[i],new Item.Properties())));
        }
        TAB.register("bloodsky_tab",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.bloodsky_tab"))
            .icon(()->new ItemStack(item("glitch"))).withTabsBefore(CreativeModeTabs.COMBAT)
            .displayItems((params,out)->items.keySet().stream().sorted(Comparator.comparingInt(Content::category))
                .forEach(n->out.accept(item(n)))).build());
        TAB.register("entities_portals",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.bloodsky_entities"))
            .icon(()->new ItemStack(item("witness_spawn_egg"))).displayItems((params,out)->{
                for(String n:com.gitst.bloodsky.entity.Actor.NAMES)out.accept(item(n+"_spawn_egg"));
                for(String n:"glitch_portal meadow_gate interior_gate archive_gate red_gate null_gate memory_core cloud_step bloodsky_book hour_stone echo_stone name_stone distance_stone absence_stone old_phone wall_clock school_desk blank_sign empty_frame old_key music_box white_chair picture cassette_tape recorder camera white_flower glitch blood".split(" "))out.accept(item(n));
            }).build());
        BLOCKS.register(bus);ITEMS.register(bus);AUDIO.register(bus);TAB.register(bus);
    }
    static int category(String n){
        if(n.endsWith("_spawn_egg"))return 8;
        if(n.startsWith("disc_"))return 7;
        if(n.endsWith("_stone")&&!blocks.containsKey(n))return 1;
        if(n.endsWith("_gate")||n.equals("glitch_portal"))return 2;
        if(n.startsWith("crack_"))return 6;
        if(Set.of("old_phone","wall_clock","school_desk","music_box","white_chair","picture","memory_core","empty_frame").contains(n))return 3;
        if(n.startsWith("dream_")||n.equals("wonder_tile")||n.equals("night_brick"))return 5;
        return blocks.containsKey(n)?4:0;
    }
    static Item disc(int n,String track,int seconds){return new RecordItem(n,sounds.get("music."+track),new Item.Properties().stacksTo(1).rarity(Rarity.RARE),seconds*20);}
}
