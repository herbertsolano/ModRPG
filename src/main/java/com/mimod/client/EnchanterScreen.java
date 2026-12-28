package com.mimod.client;

import com.mimod.gem.EnchanterScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.List;

/** Encantador rúnico: lista de encantamientos posibles con su coste (niveles/gemas); clic = aplicar el siguiente nivel. */
public class EnchanterScreen extends StationScreen<EnchanterScreenHandler> {
    private static final int LIST_X = 38, LIST_Y = 19, LIST_W = 131, LIST_H = 61;
    private List<EnchanterScreenHandler.Option> options = List.of();

    public EnchanterScreen(EnchanterScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title, 176, 176);
    }

    @Override
    protected void init() {
        super.init();
        addDrawableChild(new Rows(x + LIST_X, y + LIST_Y, LIST_W, LIST_H, 14, () -> options.size(), this::option)
                .choose(i -> false, i -> client.interactionManager.clickButton(handler.syncId, i)));
    }

    private void option(DrawContext ctx, int i, int x, int y, int w, int mx) {
        EnchanterScreenHandler.Option option = options.get(i);
        boolean ok = EnchanterScreenHandler.affordable(option, client.player, handler.payment());
        Text cost = Text.literal(option.levels() + "/" + option.gems());
        Ui.right(ctx, cost, x + w - 4, y + 2, ok ? Ui.GOOD : Ui.BAD);
        Ui.fit(ctx, Enchantment.getName(option.enchantment(), option.level()).copy().setStyle(Style.EMPTY), x + 4, y + 2,
                w - 14 - textRenderer.getWidth(cost), ok ? Ui.TEXT : Ui.OFF);
        if (mx >= 0) Ui.tip(Text.translatable("screen.mimod.enchanter_cost", option.levels(), option.gems()));
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        options = EnchanterScreenHandler.options(handler.target(), client.world.getRegistryManager());
        if (options.isEmpty()) Ui.wrap(ctx, Text.translatable("screen.mimod.enchanter_empty"), x + LIST_X, y + LIST_Y, LIST_W, Ui.MUTED);
    }
}
