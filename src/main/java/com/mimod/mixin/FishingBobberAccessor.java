package com.mimod.mixin;

import net.minecraft.entity.projectile.FishingBobberEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Espera del corcho (la caña mejorada la acorta, como Atracción). */
@Mixin(FishingBobberEntity.class)
public interface FishingBobberAccessor {
    @Accessor("waitTimeReductionTicks")
    int mimod$getWaitTimeReductionTicks();

    @Mutable
    @Accessor("waitTimeReductionTicks")
    void mimod$setWaitTimeReductionTicks(int ticks);
}
