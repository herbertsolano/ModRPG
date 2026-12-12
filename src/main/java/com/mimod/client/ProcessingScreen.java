package com.mimod.client;

import com.mimod.machine.Processing.MachineScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Pantalla de las máquinas de procesado: llama, flecha de progreso y depósito de gas (si la máquina lo usa). */
public class ProcessingScreen extends HandledScreen<MachineScreenHandler> {
    private static final Identifier FLAME = Identifier.ofVanilla("container/furnace/lit_progress");
    private static final Identifier ARROW = Identifier.ofVanilla("container/furnace/burn_progress");

    public ProcessingScreen(MachineScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        GuiDraw.container(ctx, handler, x, y, backgroundWidth, backgroundHeight);
        int flame = MathHelper.ceil(handler.burn() * 13) + 1;
        if (handler.burn() > 0)
            ctx.drawGuiTexture(FLAME, 14, 14, 0, 14 - flame, x + MachineScreenHandler.FUEL_X + 1, y + 36 + 14 - flame, 14, flame);
        int arrow = MathHelper.ceil(handler.progress() * 24);
        ctx.drawGuiTexture(ARROW, 24, 16, 0, 0, x + 79, y + 34, arrow, 16);
        if (handler.process.gas != null) {
            int gx = x + MachineScreenHandler.GAS_X - 14, top = y + 17, h = 52;
            ctx.fill(gx, top, gx + 6, top + h, 0xFF333333);
            int filled = Math.round(handler.gas() * h);
            ctx.fill(gx, top + h - filled, gx + 6, top + h, handler.process.gas.equals("oxygen") ? 0xFF60C0FF : 0xFFA0F040);
        }
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        super.drawForeground(ctx, mouseX, mouseY);
        if (handler.process.gas != null)
            ctx.drawText(textRenderer, Text.translatable("machine.mimod.gas." + handler.process.gas), 28, 56, 0x404040, false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
    }
}
