package com.mimod.gem;

import com.mimod.block.ShapedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Encantador rúnico: abre la pantalla para elegir encantamiento. */
public class RunicEnchanterBlock extends ShapedBlock {
    public RunicEnchanterBlock(Settings settings) {
        super(settings, createCuboidShape(0, 0, 0, 16, 12, 16));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, p) ->
                    new EnchanterScreenHandler(syncId, inventory, ScreenHandlerContext.create(world, pos)),
                    Text.translatable("block.mimod.runic_enchanter")));
        }
        return ActionResult.success(world.isClient);
    }
}
