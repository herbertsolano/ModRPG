package com.mimod.client;

/** Cuentas del sombreado del mapa (sin clases del cliente, para el GameTest). Colores en ABGR, como NativeImage. */
public final class MapShading {
    private MapShading() {}

    /** Relieve: más claro si la columna es más alta que la del norte/oeste (luz desde el noroeste), más oscuro si es más baja. */
    public static float relief(int height, int north, int west) {
        float slope = Math.max(-4, Math.min(4, (height - north) + (height - west) * 0.5F));
        return 1.0F + slope * 0.07F;
    }

    /** Agua: cuanto más honda, más oscura (hasta un 55 % a 20 bloques). */
    public static float depth(int blocks) {
        return 1.12F - Math.min(blocks, 20) * 0.0285F;
    }

    /** Multiplica el color por {@code factor} (opaco). */
    public static int shade(int abgr, float factor) {
        int r = Math.min(255, (int) ((abgr & 0xFF) * factor));
        int g = Math.min(255, (int) ((abgr >> 8 & 0xFF) * factor));
        int b = Math.min(255, (int) ((abgr >> 16 & 0xFF) * factor));
        return 0xFF000000 | b << 16 | g << 8 | r;
    }

    /** Mezcla dos colores ABGR ({@code t} = cuánto de {@code b}). */
    public static int mix(int a, int b, float t) {
        int r = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        int g = (int) ((a >> 8 & 0xFF) * (1 - t) + (b >> 8 & 0xFF) * t);
        int bl = (int) ((a >> 16 & 0xFF) * (1 - t) + (b >> 16 & 0xFF) * t);
        return 0xFF000000 | bl << 16 | g << 8 | r;
    }

    /** RGB (como dan los colores de bioma) a ABGR opaco. */
    public static int fromRgb(int rgb) {
        return 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
    }
}
