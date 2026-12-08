package com.mimod.mixin;

import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** La pantalla del yunque ya no muestra «¡Demasiado caro!» con 40 niveles o más. */
@Mixin(AnvilScreen.class)
public class AnvilScreenNoLimitMixin {
    @ModifyConstant(method = "drawForeground", constant = @Constant(intValue = 40))
    private int mimod$noLimit(int original) {
        return Integer.MAX_VALUE;
    }
}
