package com.gitst.bloodsky.entity;

import com.gitst.bloodsky.*;
import com.gitst.bloodsky.campaign.Encounter;
import com.gitst.bloodsky.world.*;
import net.minecraft.core.*;
import net.minecraft.server.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import net.tslat.smartbrainlib.api.SmartBrainOwner;
import net.tslat.smartbrainlib.api.core.BrainActivityGroup;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.MoveToWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtils;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.tslat.smartbrainlib.api.core.SmartBrainProvider;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.api.core.sensor.vanilla.NearbyPlayersSensor;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import java.util.List;

public class Actor extends PathfinderMob implements GeoEntity,SmartBrainOwner<Actor> {
    final AnimatableInstanceCache cache=software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<Actor>(this,NAMES[kind]+"_movement",kind==12?2:4,LivingMotion::animate));
        if(kind==12)controllers.add(new AnimationController<Actor>(this,"extension",0,LivingMotion::reach));
    }
    @Override protected Brain.Provider<?> brainProvider(){return new SmartBrainProvider<>(this);}
    @Override public List<? extends ExtendedSensor<? extends Actor>> getSensors(){
        return List.of(new NearbyPlayersSensor<Actor>().setRadius(64,28));
    }
    @Override public BrainActivityGroup<Actor> getCoreTasks(){
        return BrainActivityGroup.coreTasks(new MoveToWalkTarget<Actor>().startCondition(a->a.kind==9&&a.motion()>=0));
    }
    private Player observer(ServerLevel w){
        var sensed=getBrain().getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of());
        Player selected=null;double nearest=10000;
        for(var p:sensed)if(p.isAlive()&&!p.isSpectator()&&p.level()==w&&distanceToSqr(p)<nearest){nearest=distanceToSqr(p);selected=p;}
        return selected!=null?selected:w.getNearestPlayer(this,100);
    }
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"bloodsky");
    public static final String[] NAMES="witness other shepherd forgotten tall_grass listener sleeper mother administrator silhouette mimic wanderer grinning_one conductor forgotten_echo".split(" ");
    public static final java.util.List<RegistryObject<EntityType<Actor>>> ALL=new java.util.ArrayList<>();
    static {
        float[] height={4.18f,2,6,2.1f,1.9f,1.9f,2,7,2,2f,2f,2.75f,2.82f,2.5f,2.4f};
        float[] width={.5f,.6f,1.5f,.6f,.4f,.8f,.6f,1.7f,.6f,.6f,.6f,.82f,.77f,.94f,.79f};
        for(int k=0;k<NAMES.length;k++){
            int i=k;String n=NAMES[i];
            ALL.add(TYPES.register(n,()->{
                var builder=EntityType.Builder.of(Actor::new,MobCategory.CREATURE)
                    .sized(width[i],height[i]).fireImmune().clientTrackingRange(9).updateInterval(i==1||i==10||i==12?1:3);
                if(i!=3&&i!=5)builder.noSave();
                return builder.build("bloodsky:"+n);
            }));
        }
    }
    public static final RegistryObject<EntityType<Actor>> FORGOTTEN=ALL.get(3),LISTENER=ALL.get(5);
    public static void register(IEventBus bus){TYPES.register(bus);bus.addListener(Actor::attributes);}
    static void attributes(EntityAttributeCreationEvent e){
        for(var t:ALL)e.put(t.get(),Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED,.2).add(Attributes.FOLLOW_RANGE,40).build());
    }
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> POSE=net.minecraft.network.syncher.SynchedEntityData.defineId(Actor.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    static final net.minecraft.network.syncher.EntityDataAccessor<java.util.Optional<java.util.UUID>> COPY=net.minecraft.network.syncher.SynchedEntityData.defineId(Actor.class,net.minecraft.network.syncher.EntityDataSerializers.OPTIONAL_UUID);
    public java.util.Optional<java.util.UUID> copy(){return entityData.get(COPY);}
    public boolean manual;
    private int activeTicks,attackDelay;
    private final Encounter.Smile smile=new Encounter.Smile();
    Vec3 lastPosition;
    public final int kind;
    private String generation="";
    private BlockPos home;
    private Vec3 target;
    private int cooldown,step,until,heard;
    private boolean redirect;
    private final com.gitst.bloodsky.campaign.Rhythm.Hearing hearing=new com.gitst.bloodsky.campaign.Rhythm.Hearing();
    private final com.gitst.bloodsky.campaign.Rhythm.Gaze gaze=new com.gitst.bloodsky.campaign.Rhythm.Gaze();
    protected void defineSynchedData(){super.defineSynchedData();entityData.define(POSE,0);entityData.define(COPY,java.util.Optional.empty());}
    public int motion(){return entityData.get(POSE);}
    private void pose(int value){if(value!=motion())entityData.set(POSE,value);}
    public int poseTicks,fadeTicks;
    private int before;
    @Override public void tick(){
        super.tick();
        if(!level().isClientSide&&watch!=null&&((kind==9&&Encounter.reached(distanceToSqr(watch)))||(kind==12&&distanceToSqr(watch)<=1)))discard();
        if(level().isClientSide){
            if(motion()!=before){poseTicks=0;before=motion();}
            poseTicks++;if(motion()<0)fadeTicks++;
        }
    }
    public boolean isPushable(){return kind==3||kind==5;}
    public boolean isPickable(){return isPushable();}
    public boolean canBeLeashed(Player p){return false;}
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.addAdditionalSaveData(tag);
        if(kind==12){tag.putInt("SmileAge",smile.age);tag.putInt("Contact",smile.contact);tag.putInt("SmilePhase",smile.phase);}
        tag.putBoolean("BloodSkyManual",manual);tag.putString("Campaign",generation);tag.putLong("Origin",(home==null?blockPosition():home).asLong());
    }
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(kind==12&&tag.contains("SmileAge")){smile.age=tag.getInt("SmileAge");smile.contact=tag.getInt("Contact");smile.phase=tag.getInt("SmilePhase");pose(smile.phase);}
        manual=tag.getBoolean("BloodSkyManual");generation=tag.getString("Campaign");if(tag.contains("Origin"))home=BlockPos.of(tag.getLong("Origin"));
    }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData group,net.minecraft.nbt.CompoundTag tag){
        manual=reason==MobSpawnType.COMMAND||reason==MobSpawnType.SPAWN_EGG||reason==MobSpawnType.DISPENSER;
        return super.finalizeSpawn(level,difficulty,reason,group,tag);
    }
    public Actor(EntityType<? extends Actor> type,Level w){
        super(type,w);kind=ForgeRegistries.ENTITY_TYPES.getKey(type)==null?-1:java.util.Arrays.asList(NAMES).indexOf(ForgeRegistries.ENTITY_TYPES.getKey(type).getPath());
        setInvulnerable(true);setPersistenceRequired();setCanPickUpLoot(false);
        setMaxUpStep(.65f);setCanFloatOnWater();
    }
    void setCanFloatOnWater(){getNavigation().setCanFloat(true);}
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="bloodsky")
    public static final class Population {
        private static final java.util.Map<MinecraftServer,java.util.Set<java.util.UUID>> shadows=new java.util.WeakHashMap<>(), smiles=new java.util.WeakHashMap<>();
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void enter(net.minecraftforge.event.entity.EntityJoinLevelEvent e){
            if(e.getLevel() instanceof ServerLevel w&&e.getEntity() instanceof Actor a&&(a.kind==9||a.kind==12)){
                var ids=(a.kind==9?shadows:smiles).computeIfAbsent(w.getServer(),s->new java.util.HashSet<>());
                if(ids.size()>=(a.kind==9?Config.shadowLimit.get():24)){e.setCanceled(true);return;}
                ids.add(a.getUUID());
            }
        }
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void exit(net.minecraftforge.event.entity.EntityLeaveLevelEvent e){
            if(e.getLevel() instanceof ServerLevel w&&e.getEntity() instanceof Actor a&&(a.kind==9||a.kind==12)){
                var ids=(a.kind==9?shadows:smiles).get(w.getServer());if(ids!=null)ids.remove(a.getUUID());
            }
        }
    }
    public static Actor appear(ServerLevel w,int i,Vec3 where,Vec3 goal){
        if(i==12&&w.dimension().location().equals(Content.id("nightmare"))&&
            w.getEntitiesOfClass(Actor.class,new AABB(where,where).inflate(64),e->e.kind==12).size()>=2)return null;
        if(i<0||i>=NAMES.length||!w.hasChunkAt(BlockPos.containing(where))||!w.getEntitiesOfClass(Actor.class,new AABB(where,where).inflate(i==9?3:i==12&&w.dimension().location().equals(Content.id("nightmare"))?4:22),a->a.kind==i).isEmpty())return null;
        if(w.getEntitiesOfClass(Actor.class,new AABB(where,where).inflate(72)).size()>=14)return null;
        Actor a=ALL.get(i).get().create(w);
        if(a==null)return null;
        a.moveTo(where.x,where.y,where.z,0,0);a.home=a.blockPosition();a.target=goal;
        if(!w.noCollision(a,a.getBoundingBox()))return null;
        return w.addFreshEntity(a)?a:null;
    }
    public static void mirror(ServerPlayer p,Vec3 where){
        var a=appear(p.serverLevel(),1,where,null);
        if(a!=null)a.entityData.set(COPY,java.util.Optional.of(p.getUUID()));
    }
    private boolean marching;
    private int stagger;
    private Vec3 march;
    public void depart(){
        if(kind==1||kind==9||kind==10||kind==12){discard();return;}
        if(motion()<0)return;
        navigation.stop();if(kind==9)BrainUtils.clearMemory(this,MemoryModuleType.WALK_TARGET);
        pose(-1);
    }
    public static Vec3 spot(ServerPlayer p,int min,int max,boolean side){
        var w=p.serverLevel();var rng=w.random;
        for(int k=0;k<16;k++){
            var v=p.position().add(new Vec3(0,0,min+rng.nextDouble()*(max-min)).yRot(rng.nextFloat()*6.28318f));
            var q=BlockPos.containing(v);
            if(!w.hasChunksAt(q.offset(-1,0,-1),q.offset(1,0,1)))continue;
            if(w.dimension()==Level.OVERWORLD)q=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            else q=q.atY(p.getBlockY());
            var pos=Vec3.atBottomCenterOf(q);
            if(Math.abs(q.getY()-p.getY())>7||!Passage.safe(w,q)||!w.isEmptyBlock(q.above(2)))continue;
            double dot=pos.subtract(p.position()).normalize().dot(p.getLookAngle());
            if(side&&(dot>.51||min==10&&!com.gitst.bloodsky.campaign.EventDirector.suitable(Math.sqrt(pos.subtract(p.position()).horizontalDistanceSqr()),dot,true,true)))continue;
            if(w.getEntitiesOfClass(Player.class,new AABB(q).inflate(6)).isEmpty()&&w.getEntitiesOfClass(Actor.class,new AABB(q).inflate(1.1)).isEmpty())return pos;
        }
        return null;
    }
    private static Vec3 paleSpot(ServerPlayer p,float angle,int index){
        var w=p.serverLevel();Vec3 fallback=null;
        for(int k=0;k<24;k++){
            double theta=angle+index*2.39996+(k<6?.16*k:k*2.39996);
            var at=p.position().add(new Vec3(0,0,10.6+w.random.nextDouble()*3.8).yRot((float)theta));
            var q=BlockPos.containing(at);
            if(!w.hasChunksAt(q.offset(-3,0,-3),q.offset(3,0,3)))continue;
            if(w.dimension()==Level.OVERWORLD)q=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            var pos=Vec3.atBottomCenterOf(q);
            if(Math.abs(q.getY()-p.getY())>5||!Passage.safe(w,q)||!w.isEmptyBlock(q.above())||
                !w.getEntitiesOfClass(Player.class,new AABB(q).inflate(5)).isEmpty()||
                !w.getEntitiesOfClass(Actor.class,new AABB(q).inflate(2)).isEmpty())continue;
            if(fallback==null)fallback=pos;
            for(var dir:Direction.Plane.HORIZONTAL)for(int n=1;n<=3;n++){
                var b=q.relative(dir,n);var state=w.getBlockState(b);
                if(state.is(net.minecraft.tags.BlockTags.LOGS)||state.is(net.minecraft.tags.BlockTags.PLANKS)||
                   state.is(net.minecraft.tags.BlockTags.DOORS)||w.getBlockState(b.below()).is(net.minecraft.world.level.block.Blocks.DIRT_PATH))return pos;
            }
            if(k>=5)return fallback;
        }
        return fallback;
    }
    public static Actor pale(ServerPlayer p,boolean march,float direction,int index){
        var w=p.serverLevel();var where=paleSpot(p,direction,index);if(where==null)return null;
        Actor a=ALL.get(9).get().create(w);if(a==null)return null;
        a.moveTo(where.x,where.y,where.z,p.getYRot()+180,0);a.home=a.blockPosition();a.marching=march;a.watch=p;
        a.march=new Vec3(0,0,16).yRot(direction);a.stagger=4*index+w.random.nextInt(12);
        return w.noCollision(a,a.getBoundingBox())&&w.addFreshEntity(a)?a:null;
    }
    public static Actor walker(ServerPlayer p){
        var pos=spot(p,23,34,true);if(pos==null)return null;
        var a=appear(p.serverLevel(),9,pos,null);
        if(a!=null){a.marching=true;a.march=new Vec3(16,0,0).yRot(-p.getYRot()*.0174533f);a.stagger=7;}
        return a;
    }
    private void approach(Player p){
        if(Encounter.reached(distanceToSqr(p))){discard();return;}
        int day=WorldBook.of(p.getServer()).calendar.day;
        getLookControl().setLookAt(p,12,8);
        if(tickCount<stagger+6)return;
        if(marching&&(tickCount>100||position().distanceToSqr(home.getCenter().add(march))<5))marching=false;
        if((tickCount-stagger-6)%(day>=15?6:10)!=0)return;
        var goal=marching?home.getCenter().add(march):p.position();
        if(!level().hasChunkAt(BlockPos.containing(goal)))return;
        float pace=marching?.84f:day>=19?1.48f:day>=15?1.27f:day>=10?1.11f:.93f;
        BrainUtils.setMemory(this,MemoryModuleType.WALK_TARGET,new WalkTarget(goal,pace,marching?1:2));
        if(navigation.isDone())navigation.moveTo(goal.x,goal.y,goal.z,pace);
        if(tickCount%97<10)sound((ServerLevel)level(),"pale_step");
    }
    public static Actor find(ServerPlayer p,int kind,int min,int max,boolean preferTree){
        var w=p.serverLevel();var rng=w.random;Vec3 reserve=null;
        for(int n=0;n<32;n++){
            double radius=min+rng.nextInt(max-min+1);
            double a=(n<18?p.getYRot()*Math.PI/180.+(rng.nextDouble()-.5)*1.85:rng.nextDouble()*Math.PI*2);
            Vec3 v=p.position().add(-Math.sin(a)*radius,0,Math.cos(a)*radius);
            var ref=BlockPos.containing(v);
            if(!w.hasChunksAt(ref.offset(-4,0,-4),ref.offset(4,0,4)))continue;
            var q=w.dimension()==Level.OVERWORLD?w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,ref):ref.atY(97);
            if(!Passage.safe(w,q)||Math.abs(q.getY()-p.getY())>18||!w.isEmptyBlock(q.above(2)))continue;
            var pos=Vec3.atBottomCenterOf(q);
            if(kind==12&&(Math.abs(q.getY()-p.getY())>5||p.getLookAngle().dot(pos.subtract(p.position()).normalize())>.75||
                w.clip(new ClipContext(p.getEyePosition(),pos.add(0,2.35,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()!=HitResult.Type.MISS))continue;
            if(preferTree){
                boolean tree=false;
                for(var check:BlockPos.betweenClosed(q.offset(-3,0,-3),q.offset(3,2,3)))if(w.getBlockState(check).is(net.minecraft.tags.BlockTags.LOGS)){tree=true;break;}
                if(!tree){if(reserve==null)reserve=pos;continue;}
            }
            var actor=appear(w,kind,pos,null);if(actor!=null){
                actor.watch=p;
                if(kind==1||kind==10)actor.entityData.set(COPY,java.util.Optional.of(p.getUUID()));
                if(kind==12){actor.setYRot(p.getYRot()+120);actor.yBodyRot=actor.getYRot();actor.setYHeadRot(actor.getYRot());}
                return actor;
            }
        }
        return reserve==null?null:appear(w,kind,reserve,null);
    }
    Vec3 shelter(ServerLevel w,Player p){
        var away=position().subtract(p.position()).multiply(1,0,1).normalize();
        for(int n=0;n<10;n++){
            Vec3 dir=away.yRot((n%2==0?1:-1)*(.35f+.21f*n));
            Vec3 spot=position().add(dir.scale(4+n/2));
            if(!w.hasChunkAt(BlockPos.containing(spot)))continue;
            if(w.clip(new ClipContext(p.getEyePosition(),spot.add(0,1,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()!=HitResult.Type.MISS)return dir;
        }
        return away;
    }
    public static Actor near(ServerPlayer p,int i,Vec3 aim){
        var w=p.serverLevel();Vec3 dir=p.getLookAngle().multiply(1,0,1).normalize().yRot(.48f);
        for(int range:i==0||i==7?new int[]{60,45,30}:i==4?new int[]{15,12}:new int[]{30,24}){
            var q=BlockPos.containing(p.position().add(dir.scale(range)));
            if(!w.hasChunkAt(q))continue;
            q=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            if(q.getY()<=w.getMinBuildHeight()||!w.getFluidState(q.below()).isEmpty())continue;
            if(i==1){mirror(p,Vec3.atBottomCenterOf(q));return null;}
            Actor a=appear(w,i,Vec3.atBottomCenterOf(q),aim);if(a!=null)return a;
        }
        return null;
    }
    public static void ensure(MinecraftServer s,WorldBook d){
        for(int i=1;i<=2;i++){
            if(!d.ready(i+5))continue;
            ServerLevel w=Works.level(s,i);
            BlockPos at=i==1?new BlockPos(-10,97,10):new BlockPos(40,97,1);
            if(w==null||w.players().isEmpty()||!w.hasChunkAt(at)||!w.getEntitiesOfClass(Actor.class,new AABB(at).inflate(18),a->a.isPushable()&&a.kind==(at.getX()<0?5:3)).isEmpty())continue;
            var a=(i==1?LISTENER:FORGOTTEN).get().create(w);
            if(a!=null){a.moveTo(at.getX()+.5,97,at.getZ()+.5,0,0);w.addFreshEntity(a);}
        }
    }
    protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(player.isCreative()&&player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){
            if(!level().isClientSide)discard();return InteractionResult.SUCCESS;
        }
        if(getType()!=FORGOTTEN.get())return InteractionResult.PASS;
        if(player instanceof ServerPlayer p){
            var d=WorldBook.of(p.server);
            if(p.distanceToSqr(this)>25)return InteractionResult.FAIL;
            if(d.person(p).preview&&Works.index(p.level())==2){d.puzzle(p).sampleSign=true;Game.say(p,"plate");d.cue(p,"page_turn");return InteractionResult.SUCCESS;}
            if(Works.index(p.level())!=2||!d.story.open(2)){Game.say(p,"eave");return InteractionResult.SUCCESS;}
            var held=p.getItemInHand(hand);var v=d.person(p);v.habit(d.story.now/24000,-1);
            int k=held.is(Items.CLOCK)?1:held.is(Items.EMERALD)&&held.getCount()>=3?2:held.is(Items.COMPASS)?4:0;
            if(k==0){Game.sign(d,p);Game.say(p,"plate");d.cue(p,"page_turn");}
            else if((v.trade&k)==0){
                if(k==4)Game.say(p,"eave");else {
                    if(!p.getInventory().add(Content.item(k==1?"glitch":"dot").getDefaultInstance())){Game.say(p,"full");return InteractionResult.FAIL;}
                    d.cue(p,"drawer");
                }
                held.shrink(k==2?3:1);v.trade|=k;d.setDirty();
            }
        }
        return InteractionResult.SUCCESS;
    }
    public static boolean wing(Vec3 p){return p.x<-3&&p.x>-13&&p.z>5&&p.z<14;}
    public static void noise(ServerLevel w,Vec3 q,int type){
        if(w.players().isEmpty())return;
        for(Actor a:w.getEntitiesOfClass(Actor.class,new AABB(q,q).inflate(16),a->a.kind==5)){
            if(a.distanceToSqr(q)>256||Works.index(w)==1&&!wing(q))continue;
            if(a.target!=null&&a.target.distanceToSqr(q)<.3&&a.hearing.life>120)continue;
            a.target=q;a.hearing.sound(type);
        }
    }
    private void investigate(ServerLevel w){
        int mode=hearing.step();pose(mode);
        if(mode==0){if(target!=null){navigation.stop();target=null;}return;}
        if(mode==1||target==null)return;
        if(mode==2)redirect=true;
        if((redirect||navigation.isDone())&&cooldown<=0){
            redirect=false;
            cooldown=12;BlockPos dest=BlockPos.containing(target);
            if(w.hasChunkAt(dest))navigation.moveTo(target.x,Works.index(w)==1?97:target.y,target.z,.52);
            if(tickCount>=heard){
                heard=tickCount+60;
                for(ServerPlayer p:w.players())if(p.distanceToSqr(this)<256)WorldBook.of(w.getServer()).send(p,"echoSound",hearing.timbre,blockPosition());
            }
        }
        if(Works.index(w)!=1||tickCount%4!=0)return;
        for(ServerPlayer p:w.players())if(wing(p.position())&&p.distanceToSqr(this)<1.5625&&!p.isSpectator()){
            var d=WorldBook.of(w.getServer());var v=d.person(p);
            if(!Anchor.equipped(p)&&v.immune<=d.story.now){v.immune=d.story.now+200;p.teleportTo(-1.5,97,9.5);d.cue(p,"wind");navigation.stop();target=null;hearing.life=0;break;}
        }
    }
    private void drift(Vec3 delta){
        if(delta.horizontalDistanceSqr()<.000001){getMoveControl().setWantedPosition(getX(),getY(),getZ(),0);return;}
        var q=position().add(delta.normalize().scale(1.1));
        if(!level().hasChunkAt(BlockPos.containing(q)))return;
        if(!level().isEmptyBlock(BlockPos.containing(q).below())||!level().isEmptyBlock(BlockPos.containing(q).below(2)))
            getMoveControl().setWantedPosition(q.x,getY(),q.z,Math.min(1.28,delta.horizontalDistance()/.20));
    }
    private void projection(ServerLevel w){
        if(motion()==-1){navigation.stop();if(++step>=(kind==10?20:40))discard();return;}
        if(kind!=12&&tickCount>LIFE[kind]){depart();return;}
        if(watch==null||!watch.isAlive()||watch.isSpectator()||watch.level()!=w||distanceToSqr(watch)>10000)watch=observer(w);
        if(kind==1||kind==10){
            if(copy().isEmpty()&&watch!=null)entityData.set(COPY,java.util.Optional.of(watch.getUUID()));
            if(copy().isPresent())watch=w.getPlayerByUUID(copy().get());
        }
        Player p=watch;
        if(kind==12){smile(w,p);return;}
        if(p==null){if(tickCount>80)discard();return;}
        if(kind==9){approach(p);return;}
        if(kind==1||kind==10){imitate(p);return;}
        
        if(kind>=10){if(pursue(w))return;living(w,p);return;}
        if(kind!=2&&kind!=1)getLookControl().setLookAt(p,18,12);
        switch(kind){
            case 0,4 -> {
                if(tickCount%4==0){
                    Vec3 focus=position().add(0,kind==0?3.6:.7,0).subtract(p.getEyePosition());
                    seeing=(kind!=4||focus.lengthSqr()<=64)&&focus.normalize().dot(p.getLookAngle())>(kind==0?.9848:.88)&&
                        w.clip(new ClipContext(p.getEyePosition(),p.getEyePosition().add(focus),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
                }
                gaze.step(seeing,kind==0?60:4);
                if(gaze.flight>0){
                    if(gaze.flight==1){pose(1);target=shelter(w,p);sound(w,kind==0?"breath":"step_echo");}
                    if(kind==0||gaze.flight>50)drift(target.scale(kind==0?.06:.12));
                    if(gaze.flight>=(kind==0?120:110))pose(-1);
                }
            }
            case 2 -> {
                if(target==null)target=position().add(p.getLookAngle().multiply(35,0,35));
                Vec3 dir=target.subtract(position()).multiply(1,0,1);
                if(dir.lengthSqr()<4){pose(-1);return;}
                drift(motion()==2?Vec3.ZERO:dir.normalize().scale(.119));setYRot((float)Math.toDegrees(Math.atan2(-dir.x,dir.z)));yBodyRot=getYRot();
                if(tickCount%240==100)pose(motion()==2?0:2);
                if(tickCount%160==40){sound(w,"shepherd_bell");
                    for(int n=1;n<9;n++)w.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,getX()+dir.normalize().x*n,getY()+.3,getZ()+dir.normalize().z*n,1,.04,.05,.04,0);
                }
            }
            case 6 -> {if(motion()==0&&distanceToSqr(p)<16){pose(1);until=tickCount+160;sound(w,"breath");}if(motion()==1&&tickCount>=until){pose(2);sound(w,"dream_wake");}}
            case 7 -> {if(tickCount==160||tickCount==240){sound(w,"mother_wood");pose(tickCount/80);}}
            case 8 -> {
                if(tickCount==20)for(var pos:BlockPos.betweenClosed(home.offset(-4,-2,-4),home.offset(4,3,4))){
                    if(w.hasChunkAt(pos)&&w.getBlockState(pos).is(Content.block("fracture"))){target=pos.getCenter();break;}
                }
                boolean crack=target!=null&&w.hasChunkAt(BlockPos.containing(target))&&w.getBlockState(BlockPos.containing(target)).is(Content.block("fracture"));
                pose(tickCount<80?0:tickCount<140?1:tickCount<180&&crack?2:crack?3:4);
                if(tickCount==140)sound(w,"static");if(tickCount==181)sound(w,"core_align");
            }
        }
    }
    private static final int[] LIFE={1200,640,800,0,1200,0,600,480,260,680,920,1800,860,620,680};
    private void imitate(Player p){
        if(!Encounter.copying(activeTicks++)){discard();return;}
        Vec3 delta=lastPosition==null?Vec3.ZERO:p.position().subtract(lastPosition);
        lastPosition=p.position();
        if(delta.lengthSqr()>2)delta=Vec3.ZERO;
        var direction=delta.multiply(1,0,1);
        var next=blockPosition().offset((int)Math.round(direction.x*4),0,(int)Math.round(direction.z*4));
        if(level().hasChunkAt(next)&&(!level().isEmptyBlock(next.below())||!level().isEmptyBlock(next.below(2)))){
            var v=getDeltaMovement();
            setDeltaMovement(direction.x,v.y,direction.z);
            if(onGround()&&delta.y>.23&&level().noCollision(this,getBoundingBox().move(0,.55,0)))jumpFromGround();
        }else if(onGround())setDeltaMovement(0,getDeltaMovement().y,0);
        setShiftKeyDown(p.isShiftKeyDown());setSprinting(p.isSprinting());
        if(p.swinging&&!swinging)swing(p.swingingArm==null?InteractionHand.MAIN_HAND:p.swingingArm);
        setYRot(p.getYRot());setXRot(p.getXRot());yBodyRot=p.yBodyRot;setYHeadRot(p.getYHeadRot());
        pose(p.isShiftKeyDown()?2:p.swinging||p.isUsingItem()?1:0);
    }
    private void smile(ServerLevel w,Player p){
        if(smile.age==2)for(var listener:w.players())if(listener.distanceToSqr(this)<=1600){
            var d=WorldBook.of(w.getServer());
            if(!d.history(listener).speak(w.getServer().overworld().getGameTime()))continue;
            d.setDirty();d.send(listener,"smile_voice",getId(),blockPosition());
            listener.sendSystemMessage(net.minecraft.network.chat.Component.translatable("ui.bloodsky.smileChat"));
        }
        boolean seen=p!=null&&p.getLookAngle().dot(getEyePosition().subtract(p.getEyePosition()).normalize())>.983&&p.hasLineOfSight(this);
        double distance=p==null?Double.MAX_VALUE:distanceToSqr(p);
        int previous=smile.phase,phase=smile.tick(seen,distance);
        if(phase<0){discard();return;}
        pose(phase);
        if(p!=null)getLookControl().setLookAt(p,22,12);
        if(phase==0||p==null){navigation.stop();return;}
        if(previous<Encounter.Smile.RUN&&phase==Encounter.Smile.RUN){
            var d=WorldBook.of(w.getServer());
            long now=w.getServer().overworld().getGameTime();
            for(var q:w.players())if(q.distanceToSqr(this)<256){
                var listener=d.session(q);
                if(now>=listener.smileCryAt){
                    listener.smileCryAt=now+160;
                    d.send(q,"smile_cry",getId(),blockPosition());
                }
            }
        }
        double pace=smile.pace(getId());
        if(previous!=phase||(smile.age+getId())%8==0)navigation.moveTo(p,pace);
        if(distance<6&&navigation.isDone()&&hasLineOfSight(p))getMoveControl().setWantedPosition(p.getX(),p.getY(),p.getZ(),pace);
    }
    private boolean pursue(ServerLevel w){
        var d=WorldBook.of(w.getServer());int day=d.calendar.day;
        if(kind!=11&&kind!=14||Encounter.hostility(day)==0||w.dimension()!=Level.OVERWORLD||
           w.getDifficulty()==Difficulty.PEACEFUL||d.story.cured||d.calendar.sealed)return false;
        if(tickCount<=1||tickCount%80==0){
            if(!aggressive)aggressive=random.nextInt(100)<Encounter.hostility(day);
        }
        if(!aggressive)return false;
        if(watch==null||watch.isCreative()||watch.isSpectator())watch=w.players().stream().filter(q->q.isAlive()&&!q.isCreative()&&!q.isSpectator())
            .min(java.util.Comparator.comparingDouble(q->distanceToSqr(q))).orElse(null);
        if(!(watch instanceof ServerPlayer victim)||victim.isCreative()||victim.isSpectator()||!victim.isAlive()||victim.level()!=w||distanceToSqr(victim)>1600){
            navigation.stop();pose(0);return false;
        }
        getLookControl().setLookAt(victim,22,14);
        boolean close=distanceToSqr(victim)<4.4&&hasLineOfSight(victim);
        if(attackDelay>0){
            if(--attackDelay==0){
                if(close&&!Anchor.equipped(victim))victim.hurt(damageSources().mobAttack(this),day>=15?4f:2f);
                cooldown=day>=19?24:day>=15?32:45;
            }
            return true;
        }
        if(close){
            navigation.stop();
            if(cooldown==0){pose(6);attackDelay=6;}
            else if(cooldown<19)pose(0);
        }else{
            pose(0);
            if(tickCount%8==1)navigation.moveTo(victim,day>=15?1.55:1.24);
        }
        return true;
    }
    private boolean aggressive;
    private void living(ServerLevel w,Player p){
        double dist=distanceToSqr(p);
        if(kind!=12)getLookControl().setLookAt(p,18,12);
        switch(kind){
            case 11 -> {
                var d=WorldBook.of(w.getServer());int i=d.story.count()%5;
                if(tickCount%80==1){
                    target=null;
                    if(w.dimension()==Level.OVERWORLD&&d.ready(i))target=d.center(i).offset(0,0,-6).getCenter();
                    else if(Works.index(w)>=0)target=new Vec3(0,97,com.gitst.bloodsky.campaign.Plan.START[Works.index(w)]);
                    if(target==null||target.subtract(position()).horizontalDistanceSqr()<25){navigation.stop();pose(1);return;}
                    var step=target.subtract(position()).multiply(1,0,1).normalize().scale(9);
                    var q=blockPosition().offset((int)step.x,0,(int)step.z);
                    if(!w.hasChunksAt(q.offset(-10,0,-10),q.offset(10,0,10))){navigation.stop();pose(1);return;}
                    if(w.dimension()==Level.OVERWORLD)q=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
                    if(Passage.safe(w,q)&&navigation.moveTo(q.getX()+.5,q.getY(),q.getZ()+.5,.48)){pose(2);sound(w,"clock_tick");}
                    else {navigation.stop();pose(1);}
                }
                if(tickCount%80==25){navigation.stop();pose(dist>196?1:target==null?0:2);}
                if(motion()!=1&&target!=null)getLookControl().setLookAt(target.x,getEyeY(),target.z,8,4);
            }
            case 13 -> {
                int t=tickCount%300;pose(t<48?0:t<140?1:t<183?2:t<232?3:4);
                if(t==149||t==198){
                    sound(w,t==149?"page_turn":"tower_bell");
                    for(int k=0;k<18;k++){
                        double a=k*Math.PI/9;
                        w.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,getX()+3*Math.cos(a),getY()+1.8+.5*Math.sin(3*a),getZ()+3*Math.sin(a),1,.01,.02,.01,.015);
                    }
                }
                if(t==260&&w.hasChunkAt(home))navigation.moveTo(home.getX()+1.5,home.getY(),home.getZ()+.5,.32);
            }
            case 14 -> {
                pose(tickCount<120?0:tickCount<250?1:tickCount<320?2:tickCount<380?3:tickCount<510?1:2);
                if(tickCount==120||tickCount==510)sound(w,"page_turn");
                if(tickCount%95==5&&motion()!=2){
                    var q=home.offset(random.nextInt(7)-3,0,random.nextInt(7)-3);
                    if(w.hasChunkAt(q)&&Passage.safe(w,q))navigation.moveTo(q.getX()+.5,q.getY(),q.getZ()+.5,.32);
                }
            }
        }
    }
    private Player watch;
    private boolean seeing;

    private void sound(ServerLevel w,String name){
        w.playSound(null,blockPosition(),Content.sounds.get(name).get(),net.minecraft.sounds.SoundSource.AMBIENT,.34f,1f);
    }
    @Override protected void customServerAiStep(){
        if(!(level() instanceof ServerLevel w))return;
        tickBrain(this);
        var data=WorldBook.of(w.getServer());
        if(generation.isEmpty())generation=data.campaign;
        else if(!generation.equals(data.campaign)){discard();return;}
        if(data.story.cured&&!manual&&!(kind==12&&w.dimension().location().equals(Content.id("nightmare"))||kind==13&&w.dimension().location().equals(Content.id("wonderland")))||data.calendar.sealed||data.calendar.pending){
            if(kind==5){navigation.stop();target=null;hearing.life=0;pose(0);return;}
            if(kind==9||kind==1||kind==10||kind==12){discard();return;}
            if(kind==11||kind==14)navigation.stop();
            if(kind!=3&&kind!=6){pose(-1);if(++step>=40)discard();return;}
        }
        if(home==null)home=blockPosition();
        if(cooldown>0)cooldown--;
        if(kind==3){
            if(tickCount%8==0)watch=w.getNearestPlayer(this,6);
            if(watch!=null&&!watch.isRemoved()&&watch.level()==w){
                getLookControl().setLookAt(watch,3,3);navigation.stop();
                if(motion()==0)sound(w,"page_turn");pose(1);
            }else{
                pose(0);
                if(tickCount%120==0){
                    var pos=home.offset(random.nextInt(5)-2,0,random.nextInt(5)-2);
                    if(w.hasChunkAt(pos)&&w.getBlockState(pos.below()).isFaceSturdy(w,pos.below(),Direction.UP)&&w.isEmptyBlock(pos))navigation.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,.6);
                }
            }
        }else if(kind==5)investigate(w);else projection(w);
    }
}
