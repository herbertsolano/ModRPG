package com.mimod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** Base de las pantallas con ranuras: ventana, ranuras, títulos y descripciones. Cada una solo pinta lo suyo en {@link #draw}. */
abstract class StationScreen<T extends ScreenHandler> extends HandledScreen<T> {
    static final int HEAD = 15;
    /** Hueco de la cabecera reservado para botones o buscador. */
    protected int tools;

    protected StationScreen(T handler, PlayerInventory inventory, Text title, int w, int h) {
        super(handler, inventory, title);
        backgroundWidth = w;
        backgroundHeight = h;
    }

    /** Medidores y rótulos, por encima de las ranuras y por debajo de los objetos. */
    protected void draw(DrawContext ctx, int mx, int my) {}

    protected boolean over(int left, int top, int w, int h, int mx, int my) {
        return mx >= x + left && mx < x + left + w && my >= y + top && my < y + top + h;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mx, int my) {
        Ui.window(ctx, x, y, backgroundWidth, backgroundHeight, HEAD);
        Ui.header(ctx, x, y, backgroundWidth - tools, HEAD, ItemStack.EMPTY, title, null);
        for (Slot slot : handler.slots) if (slot.isEnabled()) Ui.slot(ctx, x + slot.x, y + slot.y);
        Ui.text(ctx, playerInventoryTitle, x + 8 + (backgroundWidth - 176) / 2, y + backgroundHeight - 93, Ui.MUTED);
        draw(ctx, mx, my);
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mx, int my) {}

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        if (!Ui.showTip(ctx, mx, my)) drawMouseoverTooltip(ctx, mx, my);
    }
}
