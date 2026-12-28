package com.mimod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Base de las ventanas sin ranuras: marco, cabecera, pestañas, descripciones y teclas. Cada pantalla solo coloca y pinta lo suyo. */
abstract class MenuScreen extends Screen {
    private final Tab tab;
    private final ItemStack icon;
    private final int maxW, maxH;
    protected int x, y, w, h;

    /** Ventana de una pestaña. */
    protected MenuScreen(Tab tab) {
        this(tab, 396, 240);
    }

    protected MenuScreen(Tab tab, int maxW, int maxH) {
        this(tab, tab.title, tab.icon, maxW, maxH);
    }

    /** Diálogo suelto si {@code tab} es null. */
    protected MenuScreen(Tab tab, Text title, ItemStack icon, int maxW, int maxH) {
        super(title);
        this.tab = tab;
        this.icon = icon;
        this.maxW = maxW;
        this.maxH = maxH;
    }

    /** Coloca los controles: ya se conocen x, y, w y h. */
    protected abstract void build();

    /** Dibuja por encima de los controles. */
    protected void draw(DrawContext ctx, int mx, int my) {}

    /** Dato a la derecha de la cabecera. */
    protected Text summary() {
        return null;
    }

    protected int left() { return x + UiLayout.PAD; }
    protected int right() { return x + w - UiLayout.PAD; }
    protected int top() { return y + UiLayout.HEAD + UiLayout.PAD; }
    protected int bottom() { return y + h - UiLayout.PAD; }

    protected Rows rows(Rows rows) {
        return addDrawableChild(rows);
    }

    protected Ui.Button button(int x, int y, int w, int h, Text text, Runnable press) {
        return addDrawableChild(new Ui.Button(x, y, w, h, text, press));
    }

    @Override
    protected final void init() {
        int[] area = UiLayout.window(width, height, maxW, maxH, tab != null);
        x = area[0];
        y = area[1];
        w = area[2];
        h = area[3];
        if (tab != null) Tab.rail(this::addDrawableChild, tab, x, height);
        build();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        Ui.window(ctx, x, y, w, h, UiLayout.HEAD);
        Ui.header(ctx, x, y, w, UiLayout.HEAD, icon, title, summary());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        draw(ctx, mx, my);
        Ui.showTip(ctx, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Ui.Field.release(this, mx, my);
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (Ui.Field.typing(this, key, scan, modifiers) || ItemGrid.lookUp(this, key, scan) || super.keyPressed(key, scan, modifiers)
                || Tab.press(tab, this, key, scan)) return true;
        if (!client.options.inventoryKey.matchesKey(key, scan)) return false;
        close();
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
