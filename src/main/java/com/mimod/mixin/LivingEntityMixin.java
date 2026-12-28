package com.mimod.mixin;

import com.mimod.item.SpecialGear;
import com.mimod.item.totem.DeathTotemItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Tras armadura y encantamientos. */
    @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
    private void mimod$specialGear(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(SpecialGear.damage((LivingEntity) (Object) this, source, cir.getReturnValueF()));
    }

    /** Los tótems del mod (en la mano) salvan antes que el de inmortalidad. */
    @Inject(method = "tryUseTotem", at = @At("HEAD"), cancellable = true)
    private void mimod$modTotems(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (DeathTotemItem.tryUse((LivingEntity) (Object) this, source)) cir.setReturnValue(true);
    }
}
