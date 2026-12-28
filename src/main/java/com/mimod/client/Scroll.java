package com.mimod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Desplazamiento vertical en píxeles (a saltos de {@code step}) con barra arrastrable. */
public final class Scroll {
    public static final int WIDTH = 3;
    public int pos;
    private final int step;
    private int x, y, view, content, grab = -1;

    public Scroll(int step) {
        this.step = step;
    }

    public int max() {
        return Math.max(0, content - view);
    }

    /** Coloca la barra (alto {@code view}) y recorta la posición al contenido actual. */
    public void fit(int x, int y, int view, int content) {
        this.x = x;
        this.y = y;
        this.view = view;
        this.content = content;
        to(pos);
    }

    private void to(int target) {
        pos = MathHelper.clamp(Math.round(target / (float) step) * step, 0, max());
    }

    public boolean wheel(double vertical, int by) {
        to(pos - (int) (vertical * by));
        return true;
    }

    /** Desplaza lo justo para que se vea de {@code from} a {@code to}. */
    public void show(int from, int to) {
        to(Math.min(from, Math.max(pos, to - view)));
    }

    public boolean over(double mx, double my) {
        return max() > 0 && mx >= x - 1 && mx <= x + WIDTH && my >= y && my < y + view;
    }

    /** Clic en la barra: la pastilla sigue al ratón hasta soltar el botón. */
    public boolean grab(double mx, double my) {
        if (!over(mx, my)) return false;
        int[] thumb = UiLayout.thumb(view, view, content, pos);
        int inside = (int) my - y - thumb[0];
        grab = inside >= 0 && inside < thumb[1] ? inside : thumb[1] / 2;
        return true;
    }

    public void draw(DrawContext ctx, int mx, int my) {
        if (max() == 0) return;
        if (GLFW.glfwGetMouseButton(MinecraftClient.getInstance().getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) grab = -1;
        if (grab >= 0) to(UiLayout.scrolled(view, view, content, my - y - grab));
        int[] thumb = UiLayout.thumb(view, view, content, pos);
        ctx.fill(x, y, x + WIDTH, y + view, Ui.WELL);
        ctx.fill(x, y + thumb[0], x + WIDTH, y + thumb[0] + thumb[1], grab >= 0 || over(mx, my) ? Ui.BRASS : Ui.LINE);
    }
}
