package com.mimod.mixin;

import com.mimod.world.Seasons;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Los cultivos crecen más o menos según la estación. */
@Mixin(CropBlock.class)
public abstract class SeasonCropMixin {
    /** El crecimiento extra no pide otro extra. */
    @Unique
    private static boolean mimod$extra;

    @Shadow
    protected abstract void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random);

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void mimod$winter(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        if (Seasons.stunted(world, pos)) ci.cancel();
    }

    @Inject(method = "randomTick", at = @At("TAIL"))
    private void mimod$warmSeasons(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        if (mimod$extra || !Seasons.growsExtra(world)) return;
        BlockState now = world.getBlockState(pos);
        if (now.getBlock() != (Object) this) return;
        mimod$extra = true;
        try {
            randomTick(now, world, pos, random);
        } finally {
            mimod$extra = false;
        }
    }
}
