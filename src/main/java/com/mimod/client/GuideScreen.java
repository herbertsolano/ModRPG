package com.mimod.client;

import com.mimod.quest.Guide;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Guía del aventurero: capítulos a la izquierda y texto a la derecha. */
public class GuideScreen extends MenuScreen {
    private static final int SIDEBAR = 112;
    /** Hueco para el nombre del capítulo en la lista (lo revisa la prueba de arranque). */
    public static final int NAME_WIDTH = SIDEBAR - 24;
    /** Capítulo abierto; se recuerda al volver a abrir el libro. */
    public static int selected;
    private final int done;
    private Rows text;
    private List<OrderedText> lines = List.of();

    public GuideScreen(int done) {
        super(Tab.GUIDE);
        this.done = done;
    }

    @Override
    protected void build() {
        rows(new Rows(left(), top(), SIDEBAR, bottom() - top(), 15, Guide.CHAPTERS::size, this::chapter).choose(i -> i == selected, this::select));
        int tx = left() + SIDEBAR + 8;
        text = rows(new Rows(tx, top() + 14, right() - tx, bottom() - top() - 14, 11, () -> lines.size(),
                (ctx, i, x, y, w, mx) -> ctx.drawText(textRenderer, lines.get(i), x, y, Ui.TEXT, false)).plain());
        select(selected);
    }

    private void select(int chapter) {
        selected = chapter;
        text.scroll.pos = 0;
        Guide.Chapter c = Guide.CHAPTERS.get(chapter);
        Object[] keys = c.keys().stream().map(k -> Text.keybind("key.mimod." + k).formatted(Formatting.YELLOW)).toArray();
        int width = text.getWidth() - Scroll.WIDTH - 3;
        lines = new ArrayList<>(textRenderer.wrapLines(Text.translatable(c.key() + ".text", keys), width));
        if (c.id().equals("start")) for (Guide.FirstStep step : Guide.FirstStep.values()) {
            boolean ok = step.in(done);
            lines.addAll(textRenderer.wrapLines(Text.literal(ok ? "✔ " : "☐ ").append(Text.translatable(step.key())).formatted(ok ? Formatting.GREEN : Formatting.WHITE), width));
        }
    }

    private void chapter(DrawContext ctx, int i, int x, int y, int w, int mx) {
        Guide.Chapter c = Guide.CHAPTERS.get(i);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 4, y + 1, 0);
        ctx.getMatrices().scale(0.7F, 0.7F, 1);
        ctx.drawItem(new ItemStack(Registries.ITEM.get(Identifier.of(c.icon()))), 0, 0);
        ctx.getMatrices().pop();
        Ui.text(ctx, Text.translatable(c.key()), x + 20, y + 3, i == selected ? Ui.BRASS : Ui.TEXT);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.text(ctx, Text.translatable(Guide.CHAPTERS.get(selected).key()), text.getX(), top() + 1, Ui.BRASS);
    }
}
