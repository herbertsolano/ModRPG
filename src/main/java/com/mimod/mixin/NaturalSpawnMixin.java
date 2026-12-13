package com.mimod.mixin;

import com.mimod.world.GuardianTorch;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sin monstruos naturales cerca de una antorcha guardiana. */
@Mixin(MobEntity.class)
public abstract class NaturalSpawnMixin {
    @Inject(method = "canSpawn(Lnet/minecraft/world/WorldAccess;Lnet/minecraft/entity/SpawnReason;)Z", at = @At("HEAD"), cancellable = true)
    private void mimod$guardianTorch(WorldAccess world, SpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
        if (GuardianTorch.blocks((MobEntity) (Object) this, world, reason)) cir.setReturnValue(false);
    }
}
