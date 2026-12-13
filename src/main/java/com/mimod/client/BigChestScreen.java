package com.mimod.client;

import com.mimod.storage.BigChests.BigChestHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** Pantalla de los cofres grandes, dibujada sin textura (sirve para cualquier ancho). */
public class BigChestScreen extends HandledScreen<BigChestHandler> {
    public BigChestScreen(BigChestHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = BigChestHandler.width(handler.cols);
        backgroundHeight = 114 + handler.rows * 18;
        playerInventoryTitleX = 8 + (backgroundWidth - 176) / 2;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        ctx.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFF555555);
        ctx.fill(x + 1, y + 1, x + backgroundWidth - 1, y + backgroundHeight - 1, 0xFFFFFFFF);
        ctx.fill(x + 2, y + 2, x + backgroundWidth - 1, y + backgroundHeight - 1, 0xFF555555);
        ctx.fill(x + 2, y + 2, x + backgroundWidth - 2, y + backgroundHeight - 2, 0xFFC6C6C6);
        for (Slot slot : handler.slots) {
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            ctx.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
            ctx.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
    }
}
