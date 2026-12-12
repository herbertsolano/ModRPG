package com.mimod.mixin;

import com.mimod.world.Graves;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Al morir, el inventario va a una tumba en vez de al suelo. */
@Mixin(PlayerEntity.class)
public abstract class PlayerDropMixin {
    @Inject(method = "dropInventory", at = @At("HEAD"), cancellable = true)
    private void mimod$bury(CallbackInfo ci) {
        if (Graves.bury((PlayerEntity) (Object) this)) ci.cancel();
    }
}
