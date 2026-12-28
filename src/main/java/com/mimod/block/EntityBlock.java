package com.mimod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

import java.util.function.BiFunction;

/** Bloque con modelo normal que guarda datos en su entidad de bloque. */
public class EntityBlock extends BlockWithEntity {
    private final VoxelShape shape;
    private final BiFunction<BlockPos, BlockState, BlockEntity> entity;

    public EntityBlock(Settings settings, BiFunction<BlockPos, BlockState, BlockEntity> entity) {
        this(settings, VoxelShapes.fullCube(), entity);
    }

    public EntityBlock(Settings settings, VoxelShape shape, BiFunction<BlockPos, BlockState, BlockEntity> entity) {
        super(settings);
        this.shape = shape;
        this.entity = entity;
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return MapCodec.unit(this);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return entity.apply(pos, state);
    }
}
