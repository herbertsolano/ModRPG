package com.mimod.client;

import com.mimod.village.VillagerLife;
import com.mimod.village.VillagerLife.Action;
import com.mimod.village.VillagerLife.MenuPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Menú del aldeano: quién es, cómo te quiere, lo último que dijo y los botones de interacción. */
public class VillagerMenuScreen extends Screen {
    private static final int W = 260, H = 220;
    private final MenuPayload data;
    private int left, top;

    public VillagerMenuScreen(MenuPayload data) {
        super(data.name());
        this.data = data;
    }

    public int entity() {
        return data.entity();
    }

    private void button(int i, Action action, boolean active) {
        int x = left + 10 + (i % 3) * 82, y = top + 112 + (i / 3) * 22;
        ButtonWidget b = ButtonWidget.builder(Text.translatable("villager.mimod.action." + action.name().toLowerCase()),
                w -> ClientPlayNetworking.send(new VillagerLife.ActionPayload(data.entity(), action.name()))).dimensions(x, y, 78, 20).build();
        b.active = active;
        addDrawableChild(b);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int f = data.flags();
        boolean adult = (f & MenuPayload.BABY) == 0;
        button(0, Action.TALK, true);
        button(1, Action.GREET, true);
        button(2, Action.JOKE, true);
        button(3, Action.GIFT, true);
        button(4, Action.TRADE, adult);
        button(5, Action.HIRE, (f & MenuPayload.CAN_HIRE) != 0);
        button(6, Action.FLIRT, (f & MenuPayload.CAN_FLIRT) != 0);
        button(7, Action.PROPOSE, (f & MenuPayload.CAN_PROPOSE) != 0);
        button(8, Action.CHILD, (f & MenuPayload.CAN_CHILD) != 0);
        button(9, Action.STORY, adult);
        button(10, Action.DIVORCE, (f & MenuPayload.MARRIED) != 0);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(left, top, left + W, top + H, 0xD0201810);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 8, 0xFFD24A);
        var personality = VillagerLife.Personality.valueOf(data.personality()).label();
        Text status = (data.flags() & MenuPayload.MARRIED) != 0 ? Text.translatable("villager.mimod.married")
                : VillagerLife.Tier.of(data.relation()).label();
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("villager.mimod.info", personality, status), width / 2, top + 22, 0xCCCCCC);
        // barra de relación de -100 a 100
        int bx = left + 30, bw = W - 60, by = top + 38;
        ctx.fill(bx, by, bx + bw, by + 6, 0xFF402020);
        int mid = bx + bw / 2, end = mid + data.relation() * bw / 200;
        ctx.fill(Math.min(mid, end), by, Math.max(mid, end), by + 6, data.relation() >= 0 ? 0xFFE04070 : 0xFF707070);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(data.relation() + " ❤"), width / 2, by + 9, 0xFFFFFF);
        int y = top + 64;
        for (var line : textRenderer.wrapLines(data.line(), W - 24)) {
            ctx.drawTextWithShadow(textRenderer, line, left + 12, y, 0xF0E6C8);
            y += 10;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
