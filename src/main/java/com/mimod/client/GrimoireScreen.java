package com.mimod.client;

import com.mimod.magic.Magic;
import com.mimod.magic.Magic.School;
import com.mimod.magic.Magic.Spell;
import com.mimod.magic.Magic.Tier;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Grimorio (tecla H): columnas = escuelas, filas = rangos. Clic en un hechizo aprendido lo pone o lo quita. */
public class GrimoireScreen extends Screen {
    public static List<Integer> known = List.of(), equipped = List.of();
    private static final int W = 54, H = 18;

    public GrimoireScreen() {
        super(Text.translatable("spell.mimod.grimoire"));
    }

    @Override
    protected void init() {
        clearChildren();
        int x0 = width / 2 - School.values().length * (W + 2) / 2, y0 = height / 2 - 50;
        for (Spell spell : Spell.values()) {
            int x = x0 + spell.school.ordinal() * (W + 2), y = y0 + spell.tier.ordinal() * (H + 2);
            boolean has = known.contains(spell.ordinal()), on = equipped.contains(spell.ordinal());
            Text label = !has ? Text.literal("???").formatted(Formatting.DARK_GRAY)
                    : on ? Text.literal("✔ ").formatted(Formatting.GREEN).append(spell.title()) : spell.title();
            ButtonWidget b = ButtonWidget.builder(label, btn -> {
                ClientPlayNetworking.send(new Magic.EquipPayload(spell.ordinal(), !on));
                close();
            }).dimensions(x, y, W, H).tooltip(Tooltip.of(has ? Text.empty().append(spell.title()).append(" · ").append(spell.tier.title())
                    .append("\n").append(Text.translatable("spell.mimod." + spell.key() + ".desc"))
                    .append("\n").append(Text.translatable("spell.mimod.cost", spell.cost)) : Text.translatable("spell.mimod.unknown"))).build();
            b.active = has;
            addDrawableChild(b);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x0 = width / 2 - School.values().length * (W + 2) / 2, y0 = height / 2 - 50;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("spell.mimod.grimoire_title", equipped.size(), Magic.SLOTS), width / 2, y0 - 34, 0xD0A0FF);
        for (School school : School.values())
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("spell.mimod.school." + school.name().toLowerCase()),
                    x0 + school.ordinal() * (W + 2) + W / 2, y0 - 12, 0xFFD700);
        for (Tier tier : Tier.values())
            ctx.drawTextWithShadow(textRenderer, tier.title(), x0 - 4 - textRenderer.getWidth(tier.title()), y0 + tier.ordinal() * (H + 2) + 5, 0xAAAAAA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("spell.mimod.rules"), width / 2, y0 + 5 * (H + 2) + 6, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
