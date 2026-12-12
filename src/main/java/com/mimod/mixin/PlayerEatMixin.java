package com.mimod.mixin;

import com.mimod.farm.Diet;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Repetir la misma comida alimenta menos ({@link Diet}). */
@Mixin(PlayerEntity.class)
public abstract class PlayerEatMixin {
    @Inject(method = "eatFood", at = @At("HEAD"), cancellable = true)
    private void mimod$diet(World world, ItemStack stack, FoodComponent food, CallbackInfoReturnable<ItemStack> cir) {
        if (Diet.busy || world.isClient) return;
        PlayerEntity self = (PlayerEntity) (Object) this;
        FoodComponent scaled = Diet.eaten(self, stack, food);
        Diet.busy = true;
        try {
            cir.setReturnValue(self.eatFood(world, stack, scaled));
        } finally {
            Diet.busy = false;
        }
    }
}
