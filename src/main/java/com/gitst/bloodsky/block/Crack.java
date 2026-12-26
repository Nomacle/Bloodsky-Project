package com.gitst.bloodsky.block;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

final class Crack extends Block {
    static final DirectionProperty NORMAL=BlockStateProperties.FACING;
    Crack(){
        super(Properties.of().instabreak().noOcclusion().noCollission().noLootTable());
        registerDefaultState(defaultBlockState().setValue(NORMAL,Direction.UP));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> s){s.add(NORMAL);}
    public BlockState getStateForPlacement(BlockPlaceContext c){
        var state=defaultBlockState().setValue(NORMAL,c.getClickedFace());
        return state.canSurvive(c.getLevel(),c.getClickedPos())?state:null;
    }
    public boolean canSurvive(BlockState s,LevelReader w,BlockPos p){
        var normal=s.getValue(NORMAL);var anchor=p.relative(normal.getOpposite());
        return w.getBlockState(anchor).isFaceSturdy(w,anchor,normal);
    }
    public BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor w,BlockPos p,BlockPos q){
        return d==s.getValue(NORMAL).getOpposite()&&!s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    public BlockState rotate(BlockState s,Rotation r){return s.setValue(NORMAL,r.rotate(s.getValue(NORMAL)));}
    public BlockState mirror(BlockState s,Mirror m){return s.setValue(NORMAL,m.mirror(s.getValue(NORMAL)));}
    public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){
        return switch(s.getValue(NORMAL)){
            case UP->box(0,0,0,16,1,16);case DOWN->box(0,15,0,16,16,16);
            case NORTH->box(0,0,15,16,16,16);case SOUTH->box(0,0,0,16,16,1);
            case EAST->box(0,0,0,1,16,16);case WEST->box(15,0,0,16,16,16);
        };
    }
}
