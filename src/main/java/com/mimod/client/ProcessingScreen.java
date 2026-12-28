package com.mimod.client;

import com.mimod.machine.Processing.MachineScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Máquinas de procesado: llama, avance y, en las que lo usan, el depósito de gas. */
public class ProcessingScreen extends StationScreen<MachineScreenHandler> {
    private static final int TANK_X = MachineScreenHandler.GAS_X - 14, TANK_Y = 18, TANK_H = 50;

    public ProcessingScreen(MachineScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title, 176, 166);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.flame(ctx, x + MachineScreenHandler.FUEL_X + 1, y + MachineScreenHandler.FUEL_Y - 17, handler.burn());
        Ui.arrow(ctx, x + 83, y + MachineScreenHandler.OUTPUT_Y + 4, handler.progress());
        String gas = handler.process.gas;
        if (gas == null) return;
        Ui.tank(ctx, x + TANK_X, y + TANK_Y, 6, TANK_H, handler.gas(), gas.equals("oxygen") ? Ui.MANA : Ui.GOOD);
        if (over(TANK_X, TANK_Y, 6, TANK_H, mx, my)) Ui.tip(Text.translatable("machine.mimod.gas." + gas).append(" " + Math.round(handler.gas() * 100) + " %"));
    }
}
