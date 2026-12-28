package com.mimod.machine;

import com.mimod.block.FacingEntityBlock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.function.BiFunction;

/** Máquina con fuego: mira al jugador, se enciende al trabajar, echa humo y suelta lo que tenía al romperla. */
public class FuelMachineBlock extends FacingEntityBlock {
    public static final BooleanProperty LIT = AbstractFurnaceBlock.LIT;

    public FuelMachineBlock(Settings settings, BiFunction<BlockPos, BlockState, BlockEntity> entity) {
        super(settings, entity);
        setDefaultState(getDefaultState().with(LIT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : (w, pos, now, entity) -> FuelMachineEntity.tick(w, pos, now, (FuelMachineEntity) entity);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof FuelMachineEntity machine) player.openHandledScreen(machine);
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        ItemScatterer.onStateReplaced(state, newState, world, pos);
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT)) return;
        if (random.nextDouble() < 0.1) {
            world.playSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 1.0F, 1.0F, false);
        }
        Direction facing = state.get(FACING);
        double side = random.nextDouble() * 0.6 - 0.3, y = pos.getY() + random.nextDouble() * 6.0 / 16.0;
        double x = pos.getX() + 0.5 + facing.getOffsetX() * 0.52 + (facing.getAxis() == Direction.Axis.Z ? side : 0);
        double z = pos.getZ() + 0.5 + facing.getOffsetZ() * 0.52 + (facing.getAxis() == Direction.Axis.X ? side : 0);
        world.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
        world.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0, 0);
    }
}
