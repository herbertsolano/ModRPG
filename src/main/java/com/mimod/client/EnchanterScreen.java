package com.mimod.client;

import com.mimod.gem.EnchanterScreenHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

import java.util.List;

/** Lista de encantamientos posibles (rueda para desplazar); clic = aplicar el siguiente nivel. */
public class EnchanterScreen extends HandledScreen<EnchanterScreenHandler> {
    private static final int LIST_X = 38, LIST_Y = 16, ROW = 12, ROWS = 6, LIST_W = 130;
    private int scroll;

    public EnchanterScreen(EnchanterScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 176;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    private List<EnchanterScreenHandler.Option> options() {
        return EnchanterScreenHandler.options(handler.target(), client.world.getRegistryManager());
    }

    private int hovered(double mouseX, double mouseY) {
        int mx = (int) mouseX - x - LIST_X, my = (int) mouseY - y - LIST_Y;
        if (mx < 0 || mx >= LIST_W || my < 0 || my >= ROWS * ROW) return -1;
        int index = scroll + my / ROW;
        return index < options().size() ? index : -1;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        GuiDraw.container(ctx, handler, x, y, backgroundWidth, backgroundHeight);
        ctx.fill(x + LIST_X - 1, y + LIST_Y - 1, x + LIST_X + LIST_W + 1, y + LIST_Y + ROWS * ROW + 1, 0xFF2A1A3A);
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        super.drawForeground(ctx, mouseX, mouseY);
        List<EnchanterScreenHandler.Option> options = options();
        scroll = Math.max(0, Math.min(scroll, options.size() - ROWS));
        if (options.isEmpty()) {
            ctx.drawTextWrapped(textRenderer, Text.translatable("screen.mimod.enchanter_empty"), LIST_X + 3, LIST_Y + 3, LIST_W - 6, 0xFFAAAAAA);
            return;
        }
        int hover = hovered(mouseX, mouseY);
        for (int i = 0; i < ROWS && scroll + i < options.size(); i++) {
            var option = options.get(scroll + i);
            int ry = LIST_Y + i * ROW;
            boolean ok = EnchanterScreenHandler.affordable(option, client.player, handler.payment());
            if (scroll + i == hover) ctx.fill(LIST_X, ry, LIST_X + LIST_W, ry + ROW, 0x40FFFFFF);
            Text name = Enchantment.getName(option.enchantment(), option.level());
            ctx.drawText(textRenderer, textRenderer.trimToWidth(name, LIST_W - 34).getString(), LIST_X + 2, ry + 2, ok ? 0xFFE0D0FF : 0xFF806A90, false);
            String cost = option.levels() + "/" + option.gems();
            ctx.drawText(textRenderer, cost, LIST_X + LIST_W - 2 - textRenderer.getWidth(cost), ry + 2, ok ? 0xFF80FF80 : 0xFFFF6060, false);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int hover = hovered(mouseX, mouseY);
        if (hover >= 0) {
            var option = options().get(hover);
            ctx.drawTooltip(textRenderer, Text.translatable("screen.mimod.enchanter_cost", option.levels(), option.gems()), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(ctx, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int hover = hovered(mouseX, mouseY);
        if (button == 0 && hover >= 0) {
            MinecraftClient.getInstance().interactionManager.clickButton(handler.syncId, hover);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, scroll - (int) Math.signum(vertical));
        return true;
    }
}
