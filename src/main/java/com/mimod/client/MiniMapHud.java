package com.mimod.client;

import com.mimod.DragonRealmMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Minimapa pequeño arriba a la derecha (1 bloque = 1 píxel), con los colores que ya recoge {@link MapData}. Tecla N: mostrar/ocultar. */
public final class MiniMapHud {
    private MiniMapHud() {}

    private static final Identifier TEXTURE_ID = Identifier.of(DragonRealmMod.MOD_ID, "minimap");
    private static final int SIZE = MiniMapLayout.SIZE;
    public static boolean visible = true;
    private static NativeImageBackedTexture texture;
    private static int builtX = Integer.MIN_VALUE, builtZ, builtVersion = -1;
    private static String builtDimension = "";

    public static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!visible || client.player == null || client.world == null || client.options.hudHidden
                || client.getDebugHud().shouldShowDebugHud()) return;
        int px = client.player.getBlockX(), pz = client.player.getBlockZ();
        String dimension = MapData.layer(client);
        if (texture == null) {
            texture = new NativeImageBackedTexture(new NativeImage(SIZE, SIZE, false));
            client.getTextureManager().registerTexture(TEXTURE_ID, texture);
        }
        if (px != builtX || pz != builtZ || MapData.version != builtVersion || !dimension.equals(builtDimension)) {
            var chunks = MapData.chunks(dimension);
            NativeImage image = texture.getImage();
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int color = MapData.color(chunks, px + x - SIZE / 2, pz + y - SIZE / 2);
                    image.setColor(x, y, color == 0 ? 0xFF201814 : color);
                }
            }
            texture.upload();
            builtX = px;
            builtZ = pz;
            builtVersion = MapData.version;
            builtDimension = dimension;
        }
        boolean good = false, bad = false;
        for (StatusEffectInstance e : client.player.getStatusEffects()) {
            if (!e.shouldShowIcon()) continue;
            if (e.getEffectType().value().isBeneficial()) good = true; else bad = true;
        }
        int[] at = MiniMapLayout.corner(ctx.getScaledWindowWidth(), (good ? 1 : 0) + (bad ? 1 : 0));
        int x0 = at[0], y0 = at[1];
        ctx.fill(x0 - 1, y0 - 1, x0 + SIZE + 1, y0 + SIZE + 1, 0xFF000000);
        ctx.drawTexture(TEXTURE_ID, x0, y0, 0, 0, SIZE, SIZE, SIZE, SIZE);
        // Jugador: punto blanco con una marca hacia donde mira.
        int cx = x0 + SIZE / 2, cy = y0 + SIZE / 2;
        float yaw = client.player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        for (int i = 1; i <= 4; i++) {
            int dx = Math.round(-MathHelper.sin(yaw) * i), dy = Math.round(MathHelper.cos(yaw) * i);
            ctx.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, 0xFFFF4040);
        }
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        ctx.drawText(client.textRenderer, "N", x0 + SIZE / 2 - 2, y0 + 1, 0xFFFFFFFF, true);
        ctx.drawText(client.textRenderer, px + ", " + pz, x0 + 1, y0 + SIZE - 9, 0xFFE0E0E0, true);
        var season = com.mimod.world.Seasons.clientSeason();
        if (season != null) ctx.drawText(client.textRenderer, season.text(), x0 + SIZE - client.textRenderer.getWidth(season.text()), y0 + SIZE + 3, 0xFFFFFFFF, true);
    }
}
