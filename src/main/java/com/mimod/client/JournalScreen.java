package com.mimod.client;

import com.mimod.rpg.Bestiary;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.Comparator;
import java.util.List;

/** Diario del explorador: a la izquierda las criaturas derrotadas; a la derecha la elegida en 3D, con su vida, botín y biomas. */
public class JournalScreen extends MenuScreen {
    /** Criatura abierta; se recuerda al volver. */
    public static int selected;
    private List<Page> pages = List.of();

    private record Page(EntityType<?> type, Bestiary.Entry entry) {}

    private LivingEntity model;

    public JournalScreen() {
        super(Tab.JOURNAL);
    }

    @Override
    protected Text summary() {
        return pages.isEmpty() ? null : Text.translatable("ui.mimod.creatures", pages.size());
    }

    @Override
    protected void build() {
        pages = Bestiary.entries(client.player).entrySet().stream().map(e -> new Page(Registries.ENTITY_TYPE.get(Identifier.of(e.getKey())), e.getValue()))
                .sorted(Comparator.comparing(p -> p.type().getName().getString())).toList();
        if (pages.isEmpty()) return;
        rows(new Rows(left(), top(), Math.min(138, w * 2 / 5), bottom() - top(), 20, pages::size, this::row).choose(i -> i == selected, this::select));
        select(Math.clamp(selected, 0, pages.size() - 1));
    }

    private void select(int i) {
        selected = i;
        Entity entity = pages.get(i).type().create(client.world);
        model = entity instanceof LivingEntity living ? living : null;
    }

    private void row(DrawContext ctx, int i, int x, int y, int w, int mx) {
        Page page = pages.get(i);
        Text kills = Text.literal(String.valueOf(page.entry().kills()));
        int numbers = textRenderer.getWidth(kills);
        ctx.drawItem(LookHud.egg(page.type()), x + 4, y + 1);
        if (!Ui.fit(ctx, page.type().getName(), x + 23, y + 5, w - 32 - numbers, i == selected ? Ui.BRASS : Ui.TEXT) && mx >= 0) Ui.tip(page.type().getName());
        Ui.right(ctx, kills, x + w - 5, y + 5, Ui.MUTED);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        if (pages.isEmpty()) {
            Ui.center(ctx, Text.translatable("screen.mimod.journal_empty"), x + w / 2, y + h / 2 - 4, Ui.MUTED);
            return;
        }
        Page page = pages.get(selected);
        Bestiary.Entry e = page.entry();
        int px = left() + Math.min(138, w * 2 / 5) + 8, pw = right() - px, modelH = bottom() - top() - 118, ty = top() + modelH + 5;
        Ui.creature(ctx, model, px, top(), pw, modelH, mx, my);
        Ui.fit(ctx, page.type().getName(), px, ty, pw, Ui.BRASS);
        Ui.fit(ctx, Text.translatable("screen.mimod.journal_kills", e.kills()), px, ty + 12, pw, Ui.TEXT);
        Ui.fit(ctx, Text.translatable("screen.mimod.journal_health", Math.round(e.health()), Math.round(e.health()) / 2.0), px, ty + 22, pw, Ui.TEXT);
        Ui.text(ctx, Text.translatable("screen.mimod.journal_drops"), px, ty + 35, Ui.MUTED);
        if (e.drops().isEmpty()) Ui.fit(ctx, Text.translatable("screen.mimod.journal_nothing"), px, ty + 47, pw, Ui.OFF);
        for (int i = 0; i < Math.min(e.drops().size(), pw / 19); i++) {
            ItemStack stack = Registries.ITEM.get(Identifier.of(e.drops().get(i))).getDefaultStack();
            int sx = px + 1 + i * 19, sy = ty + 46;
            Ui.slot(ctx, sx, sy);
            ctx.drawItem(stack, sx, sy);
            if (mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16) Ui.tip(stack, null);
        }
        Ui.text(ctx, Text.translatable("screen.mimod.journal_biomes"), px, ty + 67, Ui.MUTED);
        int by = ty + 77;
        for (String biome : e.biomes()) if (!biome.isEmpty()) {
            Ui.fit(ctx, Text.translatable(Util.createTranslationKey("biome", Identifier.of(biome))), px, by, pw, Ui.TEXT);
            by += 9;
        }
    }
}
