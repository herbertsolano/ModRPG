package com.mimod.mixin;

import net.minecraft.screen.AnvilScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Yunque sin «¡Demasiado caro!»: el límite de 40 niveles pasa a no existir (el coste sigue subiendo). */
@Mixin(AnvilScreenHandler.class)
public class AnvilNoLimitMixin {
    @ModifyConstant(method = "updateResult", constant = @Constant(intValue = 40))
    private int mimod$noLimit(int original) {
        return Integer.MAX_VALUE;
    }

    @ModifyConstant(method = "updateResult", constant = @Constant(intValue = 39))
    private int mimod$noRenameCap(int original) {
        return Integer.MAX_VALUE - 1;
    }
}
