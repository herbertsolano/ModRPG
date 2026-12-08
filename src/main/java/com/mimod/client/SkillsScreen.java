package com.mimod.client;

import com.mimod.rpg.Reputation;
import com.mimod.rpg.Skills;
import com.mimod.rpg.Titles;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Tecla L: las siete líneas de progresión (nivel, barra y ventaja), la reputación y el título. */
public class SkillsScreen extends Screen {
    private static final int W = 300, H = 236, ROW = 24;
    private int left, top;

    public SkillsScreen() {
        super(Text.translatable("screen.mimod.skills"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.mimod.title_button"),
                b -> ClientPlayNetworking.send(new Skills.TitlePayload())).dimensions(left + W - 68, top + 18, 60, 18).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Skills.Progress p = Skills.progress(client.player);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 6, 0xFFD24A);
        int toNext = Reputation.toNext(client.player);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.reputation", Reputation.standing(client.player).label(),
                Reputation.get(client.player)).append(toNext > 0 ? Text.translatable("screen.mimod.reputation.next", toNext) : Text.empty()),
                left + 8, top + 18, 0xFFFFFF);
        Titles.Title current = Titles.current(client.player);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.title", current == null ? Text.translatable("title.mimod.none") : current.label()),
                left + 8, top + 30, 0xFFFFFF);
        int y = top + 48;
        for (Skills.Line line : Skills.Line.values()) {
            int level = p.level(line);
            ctx.drawTextWithShadow(textRenderer, Text.translatable(line.key()).formatted(line.color).append(Text.literal(" " + level)), left + 8, y, 0xFFFFFF);
            ctx.drawTextWithShadow(textRenderer, Text.translatable(line.key() + ".desc"), left + 110, y, 0xAAAAAA);
            int barW = W - 16, filled = barW * p.progress(line) / Skills.xpToNext(level);
            ctx.fill(left + 8, y + 11, left + 8 + barW, y + 15, 0xFF303030);
            ctx.fill(left + 8, y + 11, left + 8 + filled, y + 15, 0xFF60E060);
            y += ROW;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
