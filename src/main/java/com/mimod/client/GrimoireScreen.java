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

/** Grimorio (tecla H): pestañas de escuela y de rango; clic en un hechizo aprendido lo pone o lo quita. Abajo, los equipados. */
public class GrimoireScreen extends Screen {
    public static List<Integer> known = List.of(), equipped = List.of();
    private static School school = School.FIRE;
    private static Tier tier = Tier.LOW;

    public GrimoireScreen() {
        super(Text.translatable("spell.mimod.grimoire"));
    }

    private Text label(String key) {
        return Text.translatable(key);
    }

    @Override
    protected void init() {
        int cx = width / 2, top = height / 2 - 100;
        for (School s : School.values()) {
            ButtonWidget b = ButtonWidget.builder(label("spell.mimod.school." + s.name().toLowerCase()), btn -> {
                school = s;
                clearAndInit();
            }).dimensions(cx - 153 + s.ordinal() * 51, top, 50, 18).build();
            b.active = s != school;
            addDrawableChild(b);
        }
        for (Tier t : Tier.values()) {
            ButtonWidget b = ButtonWidget.builder(t.title(), btn -> {
                tier = t;
                clearAndInit();
            }).dimensions(cx - 128 + t.ordinal() * 51, top + 20, 50, 18).build();
            b.active = t != tier;
            addDrawableChild(b);
        }
        int i = 0;
        for (Spell spell : Spell.values()) {
            if (spell.school != school || spell.tier != tier) continue;
            int x = cx - 153 + (i % 3) * 103, y = top + 46 + (i / 3) * 20;
            i++;
            addDrawableChild(spellButton(spell, x, y, 100));
        }
        int j = 0;
        for (int id : equipped) {
            Spell spell = Spell.values()[id];
            addDrawableChild(spellButton(spell, cx - 153 + (j % 3) * 103, top + 166 + (j / 3) * 20, 100));
            j++;
        }
    }

    private ButtonWidget spellButton(Spell spell, int x, int y, int w) {
        boolean has = known.contains(spell.ordinal()), on = equipped.contains(spell.ordinal());
        Text text = !has ? Text.literal("???").formatted(Formatting.DARK_GRAY)
                : on ? Text.literal("✔ ").formatted(Formatting.GREEN).append(spell.title()) : spell.title();
        ButtonWidget b = ButtonWidget.builder(text, btn -> ClientPlayNetworking.send(new Magic.EquipPayload(spell.ordinal(), !on)))
                .dimensions(x, y, w, 18)
                .tooltip(Tooltip.of(has ? Text.empty().append(spell.title()).append(" · ").append(spell.tier.title())
                        .append("\n").append(Text.translatable("spell.mimod." + spell.key() + ".desc"))
                        .append("\n").append(Text.translatable("spell.mimod.cost", spell.cost)) : Text.translatable("spell.mimod.unknown"))).build();
        b.active = has;
        return b;
    }

    /** El servidor manda la lista nueva tras equipar: se redibuja la pantalla si está abierta. */
    public static void refresh() {
        if (net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof GrimoireScreen screen) screen.clearAndInit();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2, top = height / 2 - 100;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("spell.mimod.grimoire_title", equipped.size(), Magic.SLOTS), cx, top - 22, 0xD0A0FF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("spell.mimod.rules"), cx, top - 11, 0xAAAAAA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("spell.mimod.equipped"), cx, top + 155, 0xFFD700);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
