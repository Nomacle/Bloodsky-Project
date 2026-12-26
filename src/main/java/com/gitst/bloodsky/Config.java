package com.gitst.bloodsky;
import net.minecraftforge.common.ForgeConfigSpec;
public final class Config {
    static final ForgeConfigSpec.Builder s=new ForgeConfigSpec.Builder(), c=new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.DoubleValue intensity=s.defineInRange("intensity",1.,0.,1.), dreams=s.defineInRange("dreamChance",.08,0.,1.);
    public static final ForgeConfigSpec.DoubleValue shadowDelay=s.defineInRange("shadowIntervalScale",1.,.25,4.);
    public static final ForgeConfigSpec.IntValue shadowLimit=s.defineInRange("maxShadows",48,1,128);
    public static final ForgeConfigSpec.IntValue cooldown=s.defineInRange("intervalSeconds",100,30,86400);
    public static final ForgeConfigSpec.ConfigValue<String> owner=s.comment("Dedicated campaign leader UUID. Empty = first participant").define("leader","");
    public static final ForgeConfigSpec.BooleanValue pulse=c.define("collapseOscillation",true), still=c.define("reduceMotion",false), mute=c.define("disableCries",false), captions=c.define("clueCaptions",true), lite=c.define("lightEffects",false);
    public static final ForgeConfigSpec.DoubleValue visual=c.defineInRange("visualIntensity",.8,0.,1.);
    public static final ForgeConfigSpec.DoubleValue music=c.defineInRange("music",.65,0.,1.), sound=c.defineInRange("effects",.7,0.,1.);
    public static final ForgeConfigSpec.IntValue particles=c.defineInRange("particleQuality",2,0,3);
    public static final ForgeConfigSpec.DoubleValue camera=c.defineInRange("cameraIntensity",.35,0.,1.);
    static final ForgeConfigSpec SERVER=s.build(), CLIENT=c.build();
}
