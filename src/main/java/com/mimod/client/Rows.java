package com.mimod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;

/** Lista de filas con rueda, barra arrastrable, elección con el ratón y con las flechas. */
public final class Rows extends ClickableWidget {
    /** Pinta la fila {@code i} en (x, y) con ancho {@code w}; {@code mx} = x del ratón si está encima, -1 si no. */
    @FunctionalInterface
    public interface Painter {
        void paint(DrawContext ctx, int i, int x, int y, int w, int mx);
    }

    public final Scroll scroll = new Scroll(1);
    private final int rowH;
    private final IntSupplier count;
    private final Painter painter;
    private IntPredicate picked = i -> false;
    private IntConsumer click;
    private boolean cards = true;

    public Rows(int x, int y, int w, int h, int rowH, IntSupplier count, Painter painter) {
        super(x, y, w, h, Text.empty());
        this.rowH = rowH;
        this.count = count;
        this.painter = painter;
    }

    /** Filas que se pueden pulsar; {@code picked} marca las elegidas. */
    public Rows choose(IntPredicate picked, IntConsumer click) {
        this.picked = picked;
        this.click = click;
        return this;
    }

    /** Sin tarjeta detrás de cada fila (texto corrido). */
    public Rows plain() {
        cards = false;
        return this;
    }

    private int at(double mx, double my) {
        if (!isMouseOver(mx, my) || scroll.over(mx, my)) return -1;
        int i = (int) (my - getY() + scroll.pos) / rowH;
        return i < count.getAsInt() ? i : -1;
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mx, int my, float delta) {
        int n = count.getAsInt(), hover = at(mx, my);
        scroll.fit(getRight() - Scroll.WIDTH, getY(), height, n * rowH);
        int w = scroll.max() > 0 ? width - Scroll.WIDTH - 2 : width;
        ctx.enableScissor(getX(), getY(), getRight(), getBottom());
        for (int i = scroll.pos / rowH; i < n && i * rowH < scroll.pos + height; i++) {
            int y = getY() + i * rowH - scroll.pos;
            if (cards) Ui.card(ctx, getX(), y, w, rowH - 2, i == hover && click != null, picked.test(i));
            painter.paint(ctx, i, getX(), y, w, i == hover ? mx : -1);
        }
        ctx.disableScissor();
        scroll.draw(ctx, mx, my);
        if (isFocused() && MinecraftClient.getInstance().getNavigationType().isKeyboard()) ctx.drawBorder(getX() - 1, getY() - 1, width + 2, height + 2, Ui.BRASS);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !isMouseOver(mx, my)) return false;
        if (scroll.grab(mx, my)) return true;
        int i = at(mx, my);
        if (i < 0 || click == null) return false;
        playDownSound(MinecraftClient.getInstance().getSoundManager());
        click.accept(i);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        return scroll.wheel(vertical, rowH);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != GLFW.GLFW_KEY_UP && key != GLFW.GLFW_KEY_DOWN) return false;
        int by = key == GLFW.GLFW_KEY_UP ? -1 : 1, n = count.getAsInt(), now = 0;
        while (now < n && !picked.test(now)) now++;
        if (click == null || now == n) return scroll.wheel(-by, rowH);
        int next = Math.clamp(now + by, 0, n - 1);
        if (next != now) click.accept(next);
        scroll.show(next * rowH, next * rowH + rowH);
        return true;
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
