package com.mimod.mixin;

import com.mimod.backpack.Backpacks;
import com.mimod.item.OreBagItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bolsa de minerales (al principio) y mochila excelente: lo que no cabe en el inventario (al recoger objetos, /give…) entra en ella. */
@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin {
    @Shadow @Final public PlayerEntity player;

    @Inject(method = "insertStack(ILnet/minecraft/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void mimod$fillOreBag(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot == -1 && !player.getWorld().isClient && OreBagItem.collect(player, stack)) cir.setReturnValue(true);
    }

    @Inject(method = "insertStack(ILnet/minecraft/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void mimod$fillBackpacks(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot == -1 && !stack.isEmpty() && !player.getWorld().isClient && Backpacks.autoPickup(player, stack)) {
            cir.setReturnValue(true);
        }
    }
}
