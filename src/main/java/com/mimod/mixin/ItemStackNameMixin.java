package com.mimod.mixin;

import com.mimod.item.CraftRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El nombre del objeto toma el color de su rareza (poco común en adelante). */
@Mixin(ItemStack.class)
public abstract class ItemStackNameMixin {
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void mimod$rarityColor(CallbackInfoReturnable<Text> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (!self.contains(CraftRarity.COMPONENT) || CraftRarity.of(self) == CraftRarity.COMMON) return;
        cir.setReturnValue(cir.getReturnValue().copy().formatted(CraftRarity.of(self).color));
    }
}
