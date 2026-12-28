package com.mimod.mixin;

import com.mimod.item.DragonSwordItem;
import com.mimod.item.VoidArmorItem;
import com.mimod.item.WardenArmorItem;
import com.mimod.item.WardenSwordItem;
import com.mimod.item.totem.DeathTotemItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Tras armadura y encantamientos: bonus de las espadas del dragón/Warden y reducciones de las armaduras del vacío/Warden. */
    @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
    private void mimod$voidArmor(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        float dealt = WardenSwordItem.boostDamage(self, source, DragonSwordItem.boostDamage(self, source, cir.getReturnValueF()));
        cir.setReturnValue(WardenArmorItem.reduceWardenDamage(self, source, VoidArmorItem.reduceDamage(self, source, dealt)));
    }

    /** Los tótems del mod (en la mano) salvan antes que el de inmortalidad. */
    @Inject(method = "tryUseTotem", at = @At("HEAD"), cancellable = true)
    private void mimod$modTotems(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (DeathTotemItem.tryUse((LivingEntity) (Object) this, source)) cir.setReturnValue(true);
    }
}
