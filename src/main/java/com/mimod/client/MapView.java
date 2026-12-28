package com.mimod.client;

import com.mimod.DragonRealmMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Trozo del terreno explorado en una textura que solo se rehace cuando cambia lo que enseña (mapa del mundo y minimapa). */
final class MapView {
    /** Sin explorar, en ABGR. */
    private static final int UNKNOWN = 0xFF221914;

    private record Shown(String layer, int version, double x, double z, double scale, int w, int h) {}

    private final Identifier id;
    private NativeImageBackedTexture texture;
    private Shown shown;

    MapView(String name) {
        id = DragonRealmMod.id("dynamic/" + name);
    }

    /** Dibuja en (left, top) un mapa de w x h centrado en (x, z), con {@code scale} píxeles por bloque. */
    void draw(DrawContext ctx, MinecraftClient client, int left, int top, int w, int h, double x, double z, double scale) {
        Shown now = new Shown(MapData.layer(client), MapData.version, x, z, scale, w, h);
        if (!now.equals(shown)) {
            if (shown == null || shown.w != w || shown.h != h) {
                texture = new NativeImageBackedTexture(new NativeImage(w, h, false));
                client.getTextureManager().registerTexture(id, texture); // cierra la anterior
            }
            var chunks = MapData.chunks(now.layer);
            for (int py = 0; py < h; py++) {
                int bz = MathHelper.floor(z + (py - h / 2.0) / scale);
                for (int px = 0; px < w; px++) {
                    int color = MapData.color(chunks, MathHelper.floor(x + (px - w / 2.0) / scale), bz);
                    texture.getImage().setColor(px, py, color == 0 ? UNKNOWN : color);
                }
            }
            texture.upload();
            shown = now;
        }
        ctx.drawTexture(id, left, top, 0, 0, w, h, w, h);
    }

    void close(MinecraftClient client) {
        client.getTextureManager().destroyTexture(id);
        shown = null;
    }
}
