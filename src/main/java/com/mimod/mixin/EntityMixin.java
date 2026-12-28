package com.mimod.mixin;

import com.mimod.item.SpecialGear;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Botas del Warden: sin vibraciones para el sculk/Warden y sin sonido de pasos. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "occludeVibrationSignals", at = @At("HEAD"), cancellable = true)
    private void mimod$silentVibrations(CallbackInfoReturnable<Boolean> cir) {
        if (SpecialGear.silentSteps((Entity) (Object) this)) cir.setReturnValue(true);
    }

    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void mimod$silentSteps(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (SpecialGear.silentSteps((Entity) (Object) this)) ci.cancel();
    }
}
