package com.mimod.client;

import com.mimod.village.Townsfolk.HirelingActionPayload;
import com.mimod.village.Townsfolk.HirelingMenuPayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

/** Panel del jornalero contratado: oficio, contrato, puesto, trabajos hechos y órdenes. */
public class HirelingScreen extends PersonScreen {
    private final HirelingMenuPayload data;

    /** {@code numbers} = días de contrato, trabajos hechos, precio de alargarlo y si te sigue (1). */
    public HirelingScreen(HirelingMenuPayload data) {
        super(data.entity(), data.name(), Items.EMERALD, 2, List.of(
                deed(data, data.numbers().get(3) == 1 ? "stay" : "follow", "FOLLOW"), deed(data, "work_here", "WORK_HERE"),
                deed(data, "extend", "EXTEND", data.numbers().get(2)), deed(data, "fire", "FIRE")));
        this.data = data;
    }

    private static Deed deed(HirelingMenuPayload data, String text, String action, Object... args) {
        return new Deed("hireling.mimod.ui." + text, true, new HirelingActionPayload(data.entity(), action), args);
    }

    @Override
    protected void build() {
        if (data.numbers().get(0) > 0) super.build();
        else close();
    }

    @Override
    protected void info(DrawContext ctx, int x, int y, int w) {
        var home = data.home();
        Text[] lines = {Text.translatable("hireling.mimod.ui.job", Text.translatable("hireling.mimod.job." + data.job())),
                Text.translatable("hireling.mimod.ui.days", data.numbers().get(0)),
                Text.translatable("hireling.mimod.ui.status", Text.translatable("hireling.mimod.ui.status." + (data.numbers().get(3) == 1 ? "following" : "working"))),
                Text.translatable("hireling.mimod.ui.home", home.getX(), home.getY(), home.getZ()),
                Text.translatable("hireling.mimod.ui.jobs", data.numbers().get(1))};
        for (int i = 0; i < lines.length; i++) Ui.fit(ctx, lines[i], x, y + i * 13, w, Ui.TEXT);
    }
}
