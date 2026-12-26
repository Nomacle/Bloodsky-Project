package com.gitst.bloodsky.client;

import com.gitst.bloodsky.Content;
import com.gitst.bloodsky.campaign.Blight;
import com.google.common.collect.BiMap;
import com.mojang.serialization.Codec;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.renderer.texture.atlas.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.*;
import net.minecraftforge.client.model.data.*;
import net.minecraftforge.client.event.ModelEvent;
import java.util.*;
import static com.gitst.bloodsky.client.Client.*;

/** Atlas work is confined to resource loading. Section workers only see immutable snapshots. */
public final class Veins implements SpriteSource {
    static final SpriteSourceType TYPE=new SpriteSourceType(Codec.unit(Veins::new));
    static final ModelProperty<Integer> GRADE=new ModelProperty<>();
    static final String PREFIX="veins/";
    @SuppressWarnings("unchecked")
    public static void register(){
        // Forge 47 has no sprite source registration event. Match the unique type table without mapped field names.
        try{
            for(var f:SpriteSources.class.getDeclaredFields())if(f.getType()==BiMap.class&&f.trySetAccessible()){
                var types=(BiMap<ResourceLocation,SpriteSourceType>)f.get(null);
                if(types.containsValue(SpriteSources.DIRECTORY)){types.putIfAbsent(Content.id("veins"),TYPE);return;}
            }
        }catch(ReflectiveOperationException|RuntimeException e){com.mojang.logging.LogUtils.getLogger().warn("BloodSky sprite source",e);}
        com.mojang.logging.LogUtils.getLogger().warn("BloodSky: unavailable atlas type table, keeping base materials");
    }
    public SpriteSourceType type(){return TYPE;}
    static ResourceLocation key(String path,int grade){return Content.id(PREFIX+grade+"/"+path);}
    public void run(ResourceManager manager,Output out){
        long pixels=0;
        var files=new TreeMap<>(manager.listResources("textures/block",id->id.getNamespace().equals("minecraft")&&id.getPath().endsWith(".png")));
        for(var e:files.entrySet()){
            var resource=e.getValue();
            String s=e.getKey().getPath(),path=s.substring(9,s.length()-4);
            long area;
            try(var in=new java.io.DataInputStream(resource.open())){
                in.skipNBytes(16);area=(long)in.readInt()*in.readInt();
            }catch(Exception ex){continue;}
            if(area<1||area>262144||pixels+area>3200000)continue;
            pixels+=area;
            for(int i=1;i<=5;i++){
                int level=i;var name=key(path,level);
                out.add(name,()->{
                    var sprite=SpriteLoader.loadSprite(name,resource);if(sprite==null)return null;
                    var im=sprite.getOriginalImage();int w=sprite.width(),h=sprite.height();
                    int seed=path.hashCode();
                    for(int y=0;y<im.getHeight();y++)for(int x=0;x<im.getWidth();x++){
                        double u=((x%w)+.5)/w,v=((y%h)+.5)/h;
                        im.setPixelRGBA(x,y,Blight.ink(im.getPixelRGBA(x,y),level,u,v,seed));
                    }
                    return sprite;
                });
            }
        }
    }
    record Frame(int day,int seed){}
    static volatile Frame frame=new Frame(0,0);
    static volatile Map<ResourceLocation,TextureAtlasSprite[]> tiles=Map.of();
    static final ArrayDeque<SectionPos> dirty=new ArrayDeque<>();
    static void bind(TextureAtlas atlas){
        var map=new HashMap<ResourceLocation,TextureAtlasSprite[]>();
        for(var id:atlas.getTextureLocations())if(id.getNamespace().equals("minecraft")&&id.getPath().startsWith("block/")){
            var set=new TextureAtlasSprite[6];
            for(int i=1;i<=5;i++){
                var k=key(id.getPath(),i);var tile=atlas.getSprite(k);
                if(tile.contents().name().equals(k))set[i]=tile;
            }
            if(set[1]!=null)map.put(id,set);
        }
        tiles=Map.copyOf(map);dirty.clear();frame=new Frame(0,0);
    }
    static void bake(ModelEvent.ModifyBakingResult event){
        var shared=new IdentityHashMap<BakedModel,Wrapped>();
        event.getModels().replaceAll((id,model)->id instanceof ModelResourceLocation loc&&loc.getNamespace().equals("minecraft")
            &&!loc.getVariant().equals("inventory")&&model!=null&&!model.isCustomRenderer()?shared.computeIfAbsent(model,Wrapped::new):model);
    }
    static void tick(int day){
        int seed=day<4||view==null?0:view.campaign().hashCode();
        if(day<4)day=0;
        if(frame.day!=day||frame.seed!=seed){
            frame=new Frame(day,seed);dirty.clear();
            if(mc.player!=null&&mc.level!=null&&mc.level.dimension()==net.minecraft.world.level.Level.OVERWORLD){
                int radius=Math.min(33,mc.options.getEffectiveRenderDistance()+1);
                int x=mc.player.getBlockX()>>4,z=mc.player.getBlockZ()>>4;
                for(int r=0;r<=radius;r++)for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++){
                    if(Math.max(Math.abs(a),Math.abs(b))!=r)continue;
                    var chunk=mc.level.getChunkSource().getChunkNow(x+a,z+b);if(chunk==null)continue;
                    for(int j=0;j<chunk.getSectionsCount();j++)if(!chunk.getSection(j).hasOnlyAir())
                        dirty.add(SectionPos.of(x+a,chunk.getSectionYFromSectionIndex(j),z+b));
                }
            }
        }
        for(int i=0;i<96&&!dirty.isEmpty();i++){
            var p=dirty.removeFirst();mc.levelRenderer.setSectionDirty(p.x(),p.y(),p.z());
        }
    }
    static final class Wrapped extends BakedModelWrapper<BakedModel>{
        final Map<BakedQuad,BakedQuad[]> cache=Collections.synchronizedMap(new WeakHashMap<>());
        Wrapped(BakedModel model){super(model);}
        public ModelData getModelData(BlockAndTintGetter world,BlockPos pos,BlockState state,ModelData incoming){
            var base=super.getModelData(world,pos,state,incoming);var f=frame;
            if(f.day==0||mc.level==null||mc.level.dimension()!=net.minecraft.world.level.Level.OVERWORLD)return base;
            int grade=Blight.grade(f.day,f.seed,pos.getX(),pos.getY(),pos.getZ(),net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(state.getBlock()));
            return grade==0?base:base.derive().with(GRADE,grade).build();
        }
        public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource rng,ModelData data,RenderType pass){
            var src=super.getQuads(state,side,rng,data,pass);Integer level=data.get(GRADE);
            if(level==null||src.isEmpty())return src;
            var result=new ArrayList<BakedQuad>(src.size());
            for(var quad:src)result.add(convert(quad,level));
            return result;
        }
        BakedQuad convert(BakedQuad q,int level){
            var src=q.getSprite();var set=tiles.get(src.contents().name());
            if(set==null||set[level]==null)return q;
            var dst=set[level];var byGrade=cache.computeIfAbsent(q,k->new BakedQuad[6]);
            synchronized(byGrade){
                if(byGrade[level]!=null&&byGrade[level].getSprite()==dst)return byGrade[level];
                int[] copy=q.getVertices().clone();int stride=copy.length/4;if(stride<6)return q;
                for(int j=0;j<4;j++){
                    int i=j*stride+4;
                    float u=(Float.intBitsToFloat(copy[i])-src.getU0())/(src.getU1()-src.getU0());
                    float v=(Float.intBitsToFloat(copy[i+1])-src.getV0())/(src.getV1()-src.getV0());
                    copy[i]=Float.floatToRawIntBits(dst.getU(u*16));copy[i+1]=Float.floatToRawIntBits(dst.getV(v*16));
                }
                return byGrade[level]=new BakedQuad(copy,q.getTintIndex(),q.getDirection(),dst,q.isShade(),q.hasAmbientOcclusion());
            }
        }
    }
}
