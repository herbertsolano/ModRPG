package com.mimod.client;

import com.mimod.magic.Magic;
import com.mimod.magic.Magic.School;
import com.mimod.magic.Magic.Spell;
import com.mimod.magic.Magic.Tier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Grimorio (H): hechizos por escuela y rango; clic en uno aprendido lo pone o lo quita. A la derecha, los equipados. */
public class GrimoireScreen extends MenuScreen {
    static List<Integer> known = List.of(), equipped = List.of();
    private static School school = School.FIRE;
    private static Tier tier = Tier.LOW;

    public GrimoireScreen() {
        super(Tab.GRIMOIRE);
    }

    private static List<Spell> page() {
        return Arrays.stream(Spell.values()).filter(s -> s.school == school && s.tier == tier).toList();
    }

    @Override
    protected Text summary() {
        return Text.translatable("ui.mimod.equipped", equipped.size(), Magic.SLOTS);
    }

    /** Fila de pestañas del ancho de la ventana. */
    private <E extends Enum<E>> void tabs(E[] values, E current, int y, Function<E, Text> label, Consumer<E> choose) {
        int all = right() - left() + 2;
        for (E value : values) {
            int from = all * value.ordinal() / values.length, to = all * (value.ordinal() + 1) / values.length;
            button(left() + from, y, to - from - 2, 15, label.apply(value), () -> {
                choose.accept(value);
                clearAndInit();
            }).pick(value == current);
        }
    }

    @Override
    protected void build() {
        tabs(School.values(), school, top(), s -> Text.translatable("spell.mimod.school." + s.name().toLowerCase()), s -> school = s);
        tabs(Tier.values(), tier, top() + 17, Tier::title, t -> tier = t);
        int y = top() + 37, h = bottom() - 30 - y, half = (right() - left() - UiLayout.PAD) / 2;
        List<Spell> page = page();
        rows(new Rows(left(), y, half, h, 21, page::size, (ctx, i, x, ry, w, mx) -> spell(ctx, page.get(i), x, ry, w, mx)))
                .choose(i -> equipped.contains(page.get(i).ordinal()), i -> toggle(page.get(i)));
        rows(new Rows(left() + half + UiLayout.PAD, y, half, h, 21, () -> Magic.SLOTS, (ctx, i, x, ry, w, mx) -> {
            if (i < equipped.size()) spell(ctx, Spell.values()[equipped.get(i)], x, ry, w, mx);
            else Ui.text(ctx, Text.translatable("ui.mimod.empty_slot"), x + 6, ry + 6, Ui.OFF);
        })).choose(i -> false, i -> {
            if (i < equipped.size()) toggle(Spell.values()[equipped.get(i)]);
        });
    }

    private static void toggle(Spell spell) {
        int id = spell.ordinal();
        if (known.contains(id)) ClientPlayNetworking.send(new Magic.EquipPayload(id, !equipped.contains(id)));
    }

    private void spell(DrawContext ctx, Spell spell, int x, int y, int w, int mx) {
        boolean has = known.contains(spell.ordinal());
        Text name = has ? spell.title() : Text.literal("???"), cost = Text.literal(String.valueOf(spell.cost));
        if (has) ctx.drawItem(new ItemStack(Magic.BOOKS.get(spell)), x + 3, y + 1);
        Ui.right(ctx, cost, x + w - 5, y + 6, has ? Ui.MANA : Ui.OFF);
        Ui.fit(ctx, name, x + 23, y + 6, w - 34 - textRenderer.getWidth(cost), has ? Ui.TEXT : Ui.OFF);
        if (mx < 0) return;
        if (!has) Ui.tip(Text.translatable("spell.mimod.unknown"));
        else Ui.tip(spell.title().copy().formatted(Formatting.GOLD), spell.tier.title().copy().formatted(Formatting.GRAY),
                Text.translatable("spell.mimod." + spell.key() + ".desc"), Text.translatable("spell.mimod.cost", spell.cost).formatted(Formatting.AQUA));
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.wrap(ctx, Text.translatable("spell.mimod.rules"), left(), bottom() - 27, right() - left(), Ui.MUTED);
    }
}
