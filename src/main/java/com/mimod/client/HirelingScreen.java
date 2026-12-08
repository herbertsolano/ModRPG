package com.mimod.client;

import com.mimod.village.Townsfolk.HirelingActionPayload;
import com.mimod.village.Townsfolk.HirelingMenuPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Panel del jornalero contratado: oficio, días de contrato, puesto, estado, trabajos hechos y botones. */
public class HirelingScreen extends Screen {
    private static final int W = 240, H = 170;
    private final HirelingMenuPayload data;
    private int left, top;

    public HirelingScreen(HirelingMenuPayload data) {
        super(data.name());
        this.data = data;
    }

    private int days() { return data.numbers().get(0); }
    private int jobs() { return data.numbers().get(1); }
    private int price() { return data.numbers().get(2); }
    private boolean following() { return data.numbers().get(3) == 1; }

    private void button(int i, Text label, String action) {
        int x = left + 10 + (i % 2) * 112, y = top + 100 + (i / 2) * 24;
        addDrawableChild(ButtonWidget.builder(label, b -> ClientPlayNetworking.send(new HirelingActionPayload(data.entity(), action)))
                .dimensions(x, y, 108, 20).build());
    }

    @Override
    protected void init() {
        if (days() <= 0) {
            close();
            return;
        }
        left = (width - W) / 2;
        top = (height - H) / 2;
        button(0, Text.translatable(following() ? "hireling.mimod.ui.stay" : "hireling.mimod.ui.follow"), "FOLLOW");
        button(1, Text.translatable("hireling.mimod.ui.work_here"), "WORK_HERE");
        button(2, Text.translatable("hireling.mimod.ui.extend", price()), "EXTEND");
        button(3, Text.translatable("hireling.mimod.ui.fire"), "FIRE");
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(left, top, left + W, top + H, 0xD0201810);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 8, 0xFFD24A);
        int y = top + 26;
        Text[] lines = {
                Text.translatable("hireling.mimod.ui.job", Text.translatable("hireling.mimod.job." + data.job())),
                Text.translatable("hireling.mimod.ui.days", days()),
                Text.translatable("hireling.mimod.ui.status", Text.translatable(following() ? "hireling.mimod.ui.status.following" : "hireling.mimod.ui.status.working")),
                Text.translatable("hireling.mimod.ui.home", data.home().getX(), data.home().getY(), data.home().getZ()),
                Text.translatable("hireling.mimod.ui.jobs", jobs())};
        for (Text line : lines) {
            ctx.drawTextWithShadow(textRenderer, line, left + 12, y, 0xFFFFFF);
            y += 13;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
