package com.mimod.mixin;

import com.mimod.entity.BigCreatures;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los proyectiles de una criatura grande atraviesan sus propias partes (si no, chocan al salir y la frenan). */
@Mixin(ProjectileEntity.class)
public abstract class OwnPartsProjectileMixin {
    @Inject(method = "canHit(Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void mimod$skipOwnParts(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        Entity owner = ((ProjectileEntity) (Object) this).getOwner();
        if (owner != null && entity instanceof BigCreatures.Part part && part.owner() == owner) cir.setReturnValue(false);
    }
}
