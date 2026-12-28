package com.mimod.storage;

import com.mimod.block.FacingBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Terminal de almacenamiento: muestra y gestiona todos los contenedores conectados. */
public class StorageTerminalBlock extends FacingBlock {
    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    public StorageTerminalBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient) Storage.open(player, world, pos, false);
        return ActionResult.success(world.isClient);
    }
}
