package com.mimod.client;

import com.mimod.world.Seasons;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.text.Text;

/** Minimapa arriba a la derecha (1 bloque = 1 píxel), con los colores que recoge {@link MapData}, tus puntos y tu última muerte
 * (en el borde si quedan lejos), y la estación debajo. N lo oculta. */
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
        String dimension = client.world.getRegistryKey().getValue().toString();
        for (MapPoints.Point point : MapPoints.ALL) if (point.dimension.equals(dimension)) {
            int[] to = edge(point.x - bx, point.z - bz);
            Ui.pin(ctx, x + SIZE / 2 + to[0], y + SIZE / 2 + to[1], 2, Ui.PINS[point.color]);
        }
        client.player.getLastDeathPos().filter(death -> death.dimension().equals(client.world.getRegistryKey())).ifPresent(death -> {
            int[] to = edge(death.pos().getX() - bx, death.pos().getZ() - bz);
            Ui.icon(ctx, WorldMapScreen.SKULL, x + SIZE / 2 + to[0], y + SIZE / 2 + to[1], 8);
        });
        Ui.marker(ctx, x + SIZE / 2 + 0.5, y + SIZE / 2 + 0.5, client.player.getYaw(), 9);
        ctx.fill(x, y + SIZE - 10, x + SIZE, y + SIZE, Ui.PANEL);
        Ui.center(ctx, Text.literal(bx + ", " + bz), x + SIZE / 2, y + SIZE - 8, Ui.TEXT);
        if (Seasons.clientSeason() instanceof Seasons.Season season)
            ctx.drawTextWithShadow(client.textRenderer, season.text(), x + SIZE - client.textRenderer.getWidth(season.text()), y + SIZE + 4, Ui.TEXT);
    }

    /** Sitio respecto al centro, sin salirse del mapa ni tapar las coordenadas de abajo. */
    private static int[] edge(int dx, int dz) {
        return UiLayout.toEdge(dx, dz, SIZE / 2.0 - 4, SIZE / 2.0 - (dz > 0 ? 14 : 4));
    }
}
