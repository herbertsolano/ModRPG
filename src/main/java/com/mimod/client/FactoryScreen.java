package com.mimod.client;

import com.mimod.machine.FactoryScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Horno factoría: la llama sobre el combustible y el avance de cada columna entre su entrada y su salida. */
public class FactoryScreen extends StationScreen<FactoryScreenHandler> {
    public FactoryScreen(FactoryScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title, 176, 176);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.flame(ctx, x + FactoryScreenHandler.FUEL_X + 1, y + FactoryScreenHandler.FUEL_Y - 17, handler.burn());
        int top = y + FactoryScreenHandler.INPUT_Y + 19, h = FactoryScreenHandler.OUTPUT_Y - FactoryScreenHandler.INPUT_Y - 22;
        for (int i = 0; i < handler.tier.slots; i++) {
            int bar = x + handler.columnX(i) + 6;
            ctx.fill(bar, top, bar + 4, top + h, Ui.WELL);
            ctx.fill(bar, top, bar + 4, top + Math.round(handler.progress(i) * h), Ui.BRASS);
        }
    }
}
