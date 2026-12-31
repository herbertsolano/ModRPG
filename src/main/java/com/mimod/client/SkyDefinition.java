package com.mimod.client;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Cielo de una dimensión, leído de {@code skies/<dimensión>.json} (lo escribe {@code tools/gen_skies.py}). Las parejas son {día, noche}.
 * No usa clases del cliente: también lo leen las pruebas.
 */
public record SkyDefinition(int[] zenith, int[] middle, Glow glow, Stars stars, float meteors, List<Layer> layers) {
    /** Dimensiones a cielo abierto; las demás tienen techo. */
    public static final List<String> DIMENSIONS = List.of("dragon_realm", "void_lands", "sky_realm", "sea_abyss", "dusk_forest");

    /** Resplandor junto al horizonte, hacia {@code yaw}. */
    public record Glow(float yaw, int color, float strength) {}

    public record Stars(int count, int[] colors, float size, float[] alpha) {}

    /** Astro (girado hacia {@code yaw}/{@code pitch}, o con la hora si {@code orbit}) o banda entre {@code low} y {@code high} grados. */
    public record Layer(String texture, boolean band, float yaw, float pitch, float size, float roll, float spin, boolean orbit, boolean add,
                        int color, float[] alpha, float low, float high, float repeat, float drift) {}

    public static SkyDefinition load(String dimension) {
        String path = "/assets/mimod/skies/" + dimension + ".json";
        try (var in = SkyDefinition.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException("Falta " + path);
            return new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), SkyDefinition.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Color del cielo a una altura en grados: niebla en el horizonte (y debajo), tono medio y cénit. */
    public int gradient(float yaw, float elevation, float day, int fog) {
        int color = mix(mix(fog, mix(middle[1], middle[0], day), elevation / 14), mix(zenith[1], zenith[0], day), (elevation - 14) / 56);
        if (glow == null) return color;
        double near = Math.pow(Math.max(0, Math.cos(Math.toRadians(yaw - glow.yaw))), 3) * Math.clamp(1 - Math.abs(elevation - 6) / 40, 0F, 1F);
        return mix(color, glow.color, (float) near * glow.strength * 0.6F);
    }

    static float pick(float[] pair, float day) {
        return pair[1] + (pair[0] - pair[1]) * day;
    }

    static int mix(int from, int to, float amount) {
        float t = Math.clamp(amount, 0F, 1F);
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color |= Math.round(a + (b - a) * t) << shift;
        }
        return color;
    }
}
