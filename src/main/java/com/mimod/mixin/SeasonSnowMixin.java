package com.mimod.mixin;

import com.mimod.world.Seasons;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SnowBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Al acabar el invierno la nieve se derrite capa a capa. */
@Mixin(SnowBlock.class)
public abstract class SeasonSnowMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void mimod$melt(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        if (!Seasons.melts(world, pos)) return;
        int layers = state.get(SnowBlock.LAYERS);
        if (layers > 1) world.setBlockState(pos, state.with(SnowBlock.LAYERS, layers - 1), Block.NOTIFY_ALL);
        else world.removeBlock(pos, false);
        ci.cancel();
    }
}
