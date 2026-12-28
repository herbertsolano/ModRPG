package com.mimod.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Posición del panel del inventario (se mueve al abrir el libro de recetas). */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int mimod$getX();

    @Accessor("y")
    int mimod$getY();

    @Accessor("backgroundWidth")
    int mimod$getBackgroundWidth();

    @Accessor("focusedSlot")
    Slot mimod$getFocusedSlot();
}
