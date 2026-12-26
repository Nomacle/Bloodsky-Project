package com.gitst.bloodsky.block;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

public class Prop extends Block {
    public static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN=BlockStateProperties.OPEN;
    public static final IntegerProperty FILLED=IntegerProperty.create("filled",0,5);
    public final String kind;
    public static Block create(String id){
        if(id.startsWith("crack_"))return new Crack();
        Properties p=Properties.of();
        switch(id){
            case "cracked_dirt","withered_grass","fractured_stone","cracked_planks","dark_trunk","pale_leaves","dream_moss","dream_petal","night_brick","wonder_tile" -> p.strength(1).noLootTable();
            case "fracture","dot" -> p.instabreak().noLootTable();
            case "white_flower" -> p.noCollission().noOcclusion().instabreak();
            case "blood_plate","steak_block","old_wallpaper","white_grass","forgotten_wood","endless_carpet" -> p.strength(1);
            case "memory_glass","silent_stone","red_sandstone" -> p.strength(1.5f).requiresCorrectToolForDrops();
            default -> p.strength(2.2f,8).noLootTable();
        }
        if(id.equals("artificial_sky"))p.lightLevel(s->10);
        if(id.equals("fluorescent_light"))p.lightLevel(s->12);
        if(id.equals("last_sign"))return new Prop(p.noOcclusion().lightLevel(s->6),id);
        if(id.equals("dream_petal"))p.lightLevel(s->7);
        if(id.endsWith("_gate"))return new Gate(p.noCollission().noOcclusion().lightLevel(s->s.getValue(OPEN)?9:2),id);
        if(id.equals("glitch_portal")||id.equals("cross"))p.noCollission().noOcclusion();
        if(id.equals("memory_glass"))p.noOcclusion();
        if(id.equals("memory_core"))return new Core(p,id);
        if(id.equals("cloud_step")||id.equals("wall_clock")||id.equals("glitch_portal"))return new Step(p.noOcclusion(),id);
        return switch(id){
            case "old_phone","white_chair","school_desk","music_box","empty_frame" -> new Furniture(p.noOcclusion(),id);
            case "endless_carpet","fluorescent_light","glitch_portal","white_flower" -> new Prop(p.noOcclusion(),id);
            default -> new Block(p);
        };
    }
    Prop(Properties p,String id){super(p);kind=id;}
    @Override public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){
        boolean side=s.hasProperty(FACE)&&s.getValue(FACE).getAxis()==Direction.Axis.X;
        return switch(kind){
            case "cloud_step" -> box(0,0,0,16,s.getValue(OPEN)?16:8,16);
            case "glitch_portal","meadow_gate","interior_gate","archive_gate","red_gate","null_gate" -> side?box(7,0,0,9,16,16):box(0,0,7,16,16,9);
            case "last_sign" -> box(0,0,6,16,16,10);
            case "wall_clock" -> box(0,0,7,16,16,10);
            case "white_flower" -> box(4,0,4,12,14,12);
            case "fluorescent_light" -> box(0,14,4,16,16,12);
            case "endless_carpet" -> box(0,0,0,16,1,16);
            case "school_desk" -> side?box(2,0,0,14,14,16):box(0,0,2,16,14,14);
            case "old_phone" -> side?box(3,0,1,13,8,15):box(1,0,3,15,8,13);
            case "music_box" -> side?box(4,0,3,12,8,13):box(3,0,4,13,8,12);
            case "white_chair" -> Shapes.or(box(2,0,2,14,9,14),switch(s.getValue(FACE)){
                case SOUTH -> box(2,9,2,14,16,4);
                case EAST -> box(2,9,2,4,16,14);
                case WEST -> box(12,9,2,14,16,14);
                default -> box(2,9,12,14,16,14);
            });
            case "empty_frame" -> Shapes.or(box(0,0,0,16,2,16),box(0,14,0,16,16,16),
                    side?box(0,2,0,16,14,2):box(0,2,0,2,14,16),side?box(0,2,14,16,14,16):box(14,2,0,16,14,16));
            default -> Shapes.block();
        };
    }
    static class Step extends Prop {
        Step(Properties p,String n){super(p,n);registerDefaultState(defaultBlockState().setValue(OPEN,false));}
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(OPEN);}
    }
    static class Furniture extends Step {
        Furniture(Properties p,String n){super(p,n);registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));}
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(FACE);}
        public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACE,c.getHorizontalDirection().getOpposite());}
        public BlockState rotate(BlockState state,Rotation r){return state.setValue(FACE,r.rotate(state.getValue(FACE)));}
    }
    // Linked tiles form one continuous surface on generated doors. Hand-placed doors carry their own frame.
    static final class Gate extends Furniture {
        static final BooleanProperty LINKED=BooleanProperty.create("linked");
        Gate(Properties p,String n){super(p,n);registerDefaultState(defaultBlockState().setValue(LINKED,true));}
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(LINKED);}
        public BlockState getStateForPlacement(BlockPlaceContext c){return super.getStateForPlacement(c).setValue(LINKED,false);}
    }
    static class Core extends Prop {
        Core(Properties p,String n){super(p,n);registerDefaultState(defaultBlockState().setValue(FILLED,0));}
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FILLED);}
    }
}
