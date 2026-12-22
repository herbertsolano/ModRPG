package com.mimod.client;

import com.mimod.quest.Guide;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** Guía del aventurero: capítulos a la izquierda y texto a la derecha (rueda para bajar). */
public class GuideScreen extends Screen {
    private static final int SIDEBAR = 112, ROW = 15, LINE = 11;
    /** Hueco para el nombre del capítulo en la lista (lo revisa la prueba de arranque). */
    public static final int NAME_WIDTH = SIDEBAR - 24;
    /** Capítulo abierto; se recuerda al volver a abrir el libro. */
    public static int selected;
    private final int done;
    private int left, top, panelW, panelH, scroll;
    private List<OrderedText> lines = List.of();

    public GuideScreen(int done) {
        super(Text.translatable("item.mimod.guide_book"));
        this.done = done;
    }

    @Override
    protected void init() {
        panelW = Math.min(width - 16, 380);
        panelH = Math.min(height - 16, 224);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        select(selected);
    }

    private void select(int chapter) {
        selected = chapter;
        scroll = 0;
        Guide.Chapter c = Guide.CHAPTERS.get(chapter);
        Object[] keys = c.keys().stream().map(k -> Text.keybind("key.mimod." + k).formatted(Formatting.YELLOW)).toArray();
        List<Text> paragraphs = new ArrayList<>();
        paragraphs.add(Text.translatable(c.key() + ".text", keys));
        if (c.id().equals("start")) for (Guide.FirstStep step : Guide.FirstStep.values()) {
            boolean ok = step.in(done);
            paragraphs.add(Text.literal(ok ? "✔ " : "☐ ").append(Text.translatable(step.key())).formatted(ok ? Formatting.GREEN : Formatting.WHITE));
        }
        lines = new ArrayList<>();
        for (Text p : paragraphs) lines.addAll(textRenderer.wrapLines(p, panelW - SIDEBAR - 18));
    }

    private int textTop() { return top + 38; }
    private int textBottom() { return top + panelH - 6; }
    private int maxScroll() { return Math.max(0, lines.size() * LINE - (textBottom() - textTop())); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(left, top, left + panelW, top + panelH, 0xE0201810);
        ctx.drawBorder(left, top, panelW, panelH, 0xFF8A6A3A);
        ctx.drawTextWithShadow(textRenderer, title.copy().formatted(Formatting.GOLD, Formatting.BOLD), left + 8, top + 7, 0xFFFFFF);
        for (int i = 0; i < Guide.CHAPTERS.size(); i++) {
            Guide.Chapter c = Guide.CHAPTERS.get(i);
            int x = left + 4, y = top + 22 + i * ROW;
            if (i == selected) ctx.fill(x, y, x + SIDEBAR - 6, y + ROW - 1, 0x80C08A3A);
            else if (over(i, mouseX, mouseY)) ctx.fill(x, y, x + SIDEBAR - 6, y + ROW - 1, 0x40FFFFFF);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(x + 2, y + 1, 0);
            ctx.getMatrices().scale(0.75F, 0.75F, 1);
            ctx.drawItem(new ItemStack(Registries.ITEM.get(Identifier.of(c.icon()))), 0, 0);
            ctx.getMatrices().pop();
            ctx.drawTextWithShadow(textRenderer, Text.translatable(c.key()), x + 17, y + 3, 0xFFFFFF);
        }
        int x = left + SIDEBAR + 6;
        ctx.fill(left + SIDEBAR, top + 20, left + SIDEBAR + 1, top + panelH - 6, 0xFF8A6A3A);
        ctx.drawTextWithShadow(textRenderer, Text.translatable(Guide.CHAPTERS.get(selected).key()), x, top + 23, 0xFFD24A);
        ctx.enableScissor(x, textTop(), left + panelW - 4, textBottom());
        for (int i = 0; i < lines.size(); i++) ctx.drawTextWithShadow(textRenderer, lines.get(i), x, textTop() + i * LINE - scroll, 0xE8E0D0);
        ctx.disableScissor();
        if (maxScroll() > 0) {
            int track = textBottom() - textTop(), bar = Math.max(12, track * track / (lines.size() * LINE));
            int y = textTop() + (track - bar) * scroll / maxScroll();
            ctx.fill(left + panelW - 4, y, left + panelW - 2, y + bar, 0xFF8A6A3A);
        }
    }

    private boolean over(int chapter, double mouseX, double mouseY) {
        int y = top + 22 + chapter * ROW;
        return mouseX >= left + 4 && mouseX < left + SIDEBAR - 2 && mouseY >= y && mouseY < y + ROW - 1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < Guide.CHAPTERS.size(); i++) if (over(i, mouseX, mouseY)) {
            select(i);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = MathHelper.clamp(scroll - (int) (vertical * LINE * 2), 0, maxScroll());
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
