package com.mimod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;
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

    /** Datos que sueltan algo distinto de su inventario al romper el bloque. */
    public interface Contents {
        List<ItemStack> contents();
    }

    /** Si guarda una ventana, el clic derecho la abre. */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof NamedScreenHandlerFactory window)) return super.onUse(state, world, pos, player, hit);
        if (!world.isClient) player.openHandledScreen(window);
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!(world.getBlockEntity(pos) instanceof Contents data)) ItemScatterer.onStateReplaced(state, newState, world, pos);
        else if (!state.isOf(newState.getBlock())) data.contents().forEach(s -> ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), s));
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
