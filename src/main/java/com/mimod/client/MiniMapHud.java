package com.mimod.client;

import com.mimod.world.Seasons;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.text.Text;

/** Minimapa arriba a la derecha (1 bloque = 1 píxel), con los colores que recoge {@link MapData}, y la estación debajo. N lo oculta. */
final class MiniMapHud {
    private MiniMapHud() {}

    private static final int SIZE = UiLayout.MAP;
    private static final MapView VIEW = new MapView("minimap");

    static void render(DrawContext ctx, MinecraftClient client) {
        if (client.getDebugHud().shouldShowDebugHud()) return;
        long effectRows = client.player.getStatusEffects().stream().filter(StatusEffectInstance::shouldShowIcon)
                .map(e -> e.getEffectType().value().isBeneficial()).distinct().count();
        int[] at = UiLayout.miniMap(ctx.getScaledWindowWidth(), (int) effectRows);
        int x = at[0], y = at[1], bx = client.player.getBlockX(), bz = client.player.getBlockZ();
        VIEW.draw(ctx, client, x, y, SIZE, SIZE, bx, bz, 1);
        ctx.drawBorder(x - 1, y - 1, SIZE + 2, SIZE + 2, Ui.BRASS);
        Ui.marker(ctx, x + SIZE / 2, y + SIZE / 2, client.player.getYaw(), 5);
        ctx.fill(x, y + SIZE - 10, x + SIZE, y + SIZE, Ui.PANEL);
        Ui.center(ctx, Text.literal(bx + ", " + bz), x + SIZE / 2, y + SIZE - 8, Ui.TEXT);
        if (Seasons.clientSeason() instanceof Seasons.Season season)
            ctx.drawTextWithShadow(client.textRenderer, season.text(), x + SIZE - client.textRenderer.getWidth(season.text()), y + SIZE + 4, Ui.TEXT);
    }
}
