package com.mimod.mixin;

import com.mimod.world.Seasons;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Invierno: en los biomas templados nieva en vez de llover. Colores de la estación para hierba y hojas (solo los pide el cliente). */
@Mixin(Biome.class)
public abstract class SeasonBiomeMixin {
    @Inject(method = "getPrecipitation", at = @At("RETURN"), cancellable = true)
    private void mimod$winterSnow(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (cir.getReturnValue() == Biome.Precipitation.RAIN && Seasons.snows((Biome) (Object) this)) cir.setReturnValue(Biome.Precipitation.SNOW);
    }

    @Inject(method = "canSetSnow", at = @At("RETURN"), cancellable = true)
    private void mimod$snowSettles(WorldView world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && world instanceof ServerWorld server && Seasons.snows((Biome) (Object) this) && Seasons.settles(server, pos)) cir.setReturnValue(true);
    }

    @Inject(method = "getGrassColorAt", at = @At("RETURN"), cancellable = true)
    private void mimod$seasonGrass(double x, double z, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Seasons.tint((Biome) (Object) this, cir.getReturnValueI(), false));
    }

    @Inject(method = "getFoliageColor", at = @At("RETURN"), cancellable = true)
    private void mimod$seasonFoliage(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Seasons.tint((Biome) (Object) this, cir.getReturnValueI(), true));
    }
}
