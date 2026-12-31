package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/** Pinta el cielo propio de cada dimensión: degradado, estrellas, astros, bandas (auroras, nebulosas…) y estrellas fugaces. */
public final class DimensionSky implements DimensionRenderingRegistry.SkyRenderer {
    private static final float FAR = 100;
    private static final int SIDES = 48;
    private static final float[] RINGS = {-90, -25, 0, 4, 9, 14, 24, 36, 52, 70, 90};
    /** Lo que dura una estrella fugaz, en segundos. */
    private static final float FLIGHT = 0.9F;

    private final SkyDefinition sky;
    private final Identifier[] textures;
    /** Cuatro esquinas por estrella, y su color. */
    private final Vector3f[] corners;
    private final int[] tints;

    private DimensionSky(SkyDefinition sky) {
        this.sky = sky;
        textures = sky.layers().stream().map(l -> DragonRealmMod.id("textures/environment/" + l.texture() + ".png")).toArray(Identifier[]::new);
        SkyDefinition.Stars stars = sky.stars();
        corners = new Vector3f[stars.count() * 4];
        tints = new int[stars.count()];
        Random random = new Random(10842);
        for (int i = 0; i < tints.length; i++) {
            float yaw = random.nextFloat() * 360, pitch = (float) Math.toDegrees(Math.asin(random.nextFloat() * 2 - 1));
            float size = stars.size() * (0.4F + random.nextFloat() * random.nextFloat());
            Vector3f[] axes = axes(yaw, pitch, random.nextFloat() * 90);
            for (int c = 0; c < 4; c++) corners[i * 4 + c] = corner(axes, c, size / FAR);
            tints[i] = (int) (255 * (0.4F + 0.6F * random.nextFloat())) << 24 | stars.colors()[random.nextInt(stars.colors().length)];
        }
    }

    public static void init() {
        for (String dimension : SkyDefinition.DIMENSIONS) {
            DimensionRenderingRegistry.registerSkyRenderer(RegistryKey.of(RegistryKeys.WORLD, DragonRealmMod.id(dimension)), new DimensionSky(SkyDefinition.load(dimension)));
        }
    }

    @Override
    public void render(WorldRenderContext context) {
        if (context.camera().getSubmersionType() != CameraSubmersionType.NONE) return;
        if (context.camera().getFocusedEntity() instanceof LivingEntity e && (e.hasStatusEffect(StatusEffects.BLINDNESS) || e.hasStatusEffect(StatusEffects.DARKNESS))) return;
        var world = context.world();
        float delta = context.tickCounter().getTickDelta(false);
        float seconds = (world.getTime() % 1_728_000 + delta) / 20, angle = world.getSkyAngle(delta);
        float day = MathHelper.clamp(MathHelper.cos(angle * MathHelper.TAU) * 2 + 0.5F, 0, 1), clear = 1 - world.getRainGradient(delta) * 0.85F;
        Matrix4f matrix = context.positionMatrix();

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        dome(matrix, day);
        RenderSystem.enableBlend();
        blend(true);
        stars(matrix, seconds, SkyDefinition.pick(sky.stars().alpha(), day) * clear);
        meteor(matrix, seconds, (1 - day) * clear);
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        for (int i = 0; i < textures.length; i++) {
            SkyDefinition.Layer layer = sky.layers().get(i);
            float alpha = SkyDefinition.pick(layer.alpha(), day) * clear;
            if (alpha < 0.01F) continue;
            blend(layer.add());
            RenderSystem.setShaderTexture(0, textures[i]);
            if (layer.band()) band(matrix, layer, seconds, alpha);
            else body(matrix, layer, seconds, angle, alpha);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private void dome(Matrix4f matrix, float day) {
        float[] fog = RenderSystem.getShaderFogColor();
        int horizon = MathHelper.packRgb(MathHelper.clamp(fog[0], 0, 1), MathHelper.clamp(fog[1], 0, 1), MathHelper.clamp(fog[2], 0, 1));
        BufferBuilder buffer = begin(false);
        for (int ring = 0; ring < RINGS.length - 1; ring++) {
            for (int side = 0; side < SIDES; side++) {
                for (int c = 0; c < 4; c++) {
                    float yaw = (side + (c == 1 || c == 2 ? 1 : 0)) * 360F / SIDES, elevation = RINGS[ring + (c < 2 ? 0 : 1)];
                    put(buffer, matrix, direction(yaw, elevation)).color(0xFF000000 | sky.gradient(yaw, elevation, day, horizon));
                }
            }
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void stars(Matrix4f matrix, float seconds, float alpha) {
        if (alpha < 0.01F) return;
        Matrix4f turned = new Matrix4f(matrix).rotateX(0.6F).rotateY(seconds * 0.0008F);
        BufferBuilder buffer = begin(false);
        for (int i = 0; i < corners.length; i++) {
            int tint = tints[i / 4];
            put(buffer, turned, corners[i]).color(withAlpha(tint, (tint >>> 24) / 255F * alpha));
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    /** Cada {@code meteors} segundos de media, una estrella fugaz en un sitio al azar (el mismo para todos). */
    private void meteor(Matrix4f matrix, float seconds, float alpha) {
        if (sky.meteors() <= 0 || alpha < 0.05F) return;
        float progress = seconds % sky.meteors() / FLIGHT;
        if (progress >= 1) return;
        Random random = new Random((long) (seconds / sky.meteors()) * 7919L);
        float yaw = random.nextFloat() * 360, pitch = 30 + random.nextFloat() * 40, slope = random.nextFloat() * 50 - 25;
        Vector3f[] axes = axes(yaw, pitch, slope);
        float head = progress * 0.5F, tail = Math.max(0, head - 0.16F), shine = alpha * MathHelper.sin(progress * MathHelper.PI);
        BufferBuilder buffer = begin(false);
        for (int c = 0; c < 4; c++) {
            boolean front = c == 1 || c == 2;
            Vector3f point = new Vector3f(axes[0]).fma(front ? head : tail, axes[1]).fma(front ? (c == 1 ? -0.004F : 0.004F) : 0, axes[2]).normalize();
            put(buffer, matrix, point).color(withAlpha(0xFFFFFF, front ? shine : 0));
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private static void band(Matrix4f matrix, SkyDefinition.Layer layer, float seconds, float alpha) {
        int color = withAlpha(layer.color(), alpha);
        float shift = layer.drift() * seconds / 60 % 1;
        BufferBuilder buffer = begin(true);
        for (int side = 0; side < SIDES; side++) {
            for (int c = 0; c < 4; c++) {
                float turn = (side + (c == 1 || c == 2 ? 1F : 0F)) / SIDES;
                put(buffer, matrix, direction(turn * 360, c < 2 ? layer.low() : layer.high())).texture(turn * layer.repeat() + shift, c < 2 ? 1 : 0).color(color);
            }
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private static void body(Matrix4f matrix, SkyDefinition.Layer layer, float seconds, float angle, float alpha) {
        float roll = layer.roll() + layer.spin() * seconds;
        // Con la hora: del cénit (0) al oeste, como el sol del juego.
        Vector3f[] axes = layer.orbit() ? axes(90, 90 - (angle * 360 + layer.yaw()), roll) : axes(layer.yaw(), layer.pitch(), roll);
        float visible = MathHelper.clamp((axes[0].y + 0.12F) * 6, 0, 1);
        if (visible <= 0) return;
        float half = (float) Math.tan(Math.toRadians(layer.size() / 2));
        BufferBuilder buffer = begin(true);
        for (int c = 0; c < 4; c++) {
            put(buffer, matrix, corner(axes, c, half)).texture(c == 1 || c == 2 ? 1 : 0, c < 2 ? 1 : 0).color(withAlpha(layer.color(), alpha * visible));
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    // ── Ayudas ──

    private static void blend(boolean add) {
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, add ? GlStateManager.DstFactor.ONE : GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
    }

    private static BufferBuilder begin(boolean textured) {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, textured ? VertexFormats.POSITION_TEXTURE_COLOR : VertexFormats.POSITION_COLOR);
    }

    private static VertexConsumer put(BufferBuilder buffer, Matrix4f matrix, Vector3f point) {
        return buffer.vertex(matrix, point.x * FAR, point.y * FAR, point.z * FAR);
    }

    private static int withAlpha(int color, float alpha) {
        return Math.round(MathHelper.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
    }

    /** Hacia dónde mira un jugador con ese giro (0 = sur, 90 = oeste) y esa altura. */
    private static Vector3f direction(float yaw, float pitch) {
        float a = yaw * MathHelper.RADIANS_PER_DEGREE, b = pitch * MathHelper.RADIANS_PER_DEGREE;
        return new Vector3f(-MathHelper.sin(a) * MathHelper.cos(b), MathHelper.sin(b), MathHelper.cos(a) * MathHelper.cos(b));
    }

    /** Centro, derecha y arriba de un dibujo puesto en el cielo. */
    private static Vector3f[] axes(float yaw, float pitch, float roll) {
        Vector3f center = direction(yaw, pitch), up = direction(yaw, pitch + 90), right = direction(yaw + 90, 0);
        float a = roll * MathHelper.RADIANS_PER_DEGREE, cos = MathHelper.cos(a), sin = MathHelper.sin(a);
        return new Vector3f[]{center, new Vector3f(right).mul(cos).fma(sin, up), new Vector3f(up).mul(cos).fma(-sin, right)};
    }

    /** Esquinas en orden: abajo izquierda, abajo derecha, arriba derecha, arriba izquierda. */
    private static Vector3f corner(Vector3f[] axes, int index, float half) {
        return new Vector3f(axes[0]).fma(index == 1 || index == 2 ? half : -half, axes[1]).fma(index < 2 ? -half : half, axes[2]);
    }
}
