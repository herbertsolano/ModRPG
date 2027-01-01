package com.mimod.client;

import com.mimod.world.ModParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;

import java.util.Map;

import static com.mimod.world.ModParticles.*;

/** Cómo se mueve y se apaga cada partícula del mod: una fila por partícula. */
public final class ParticleStyles {
    private ParticleStyles() {}

    /**
     * {@code size} medio lado en bloques y {@code grow} por cuánto acaba multiplicado; {@code life} ticks; {@code gravity} (negativa = sube);
     * {@code drag} lo que conserva de velocidad; {@code spin} giro al azar; {@code sway} vaivén; {@code bright} brilla a oscuras;
     * {@code frames} recorre los dibujos (si no, elige uno).
     */
    record Style(float size, float grow, int life, float gravity, float drag, float spin, float sway, boolean bright, boolean frames) {}

    static final Map<SimpleParticleType, Style> STYLES = Map.ofEntries(
            Map.entry(DRAGON_FLAME, new Style(0.26F, 1.7F, 16, -0.2F, 0.92F, 0, 0, true, true)),
            Map.entry(SOUL_FLAME, new Style(0.22F, 1.5F, 18, -0.15F, 0.92F, 0, 0, true, true)),
            Map.entry(EMBER, new Style(0.09F, 0.4F, 34, -0.03F, 0.94F, 0, 0.006F, true, false)),
            Map.entry(FROST, new Style(0.14F, 0.6F, 36, 0.03F, 0.92F, 0.08F, 0.002F, true, false)),
            Map.entry(SPARK, new Style(0.28F, 0.8F, 7, 0, 0.8F, 0.5F, 0, true, false)),
            Map.entry(SHADE, new Style(0.24F, 1.2F, 28, -0.03F, 0.93F, 0, 0.004F, true, true)),
            Map.entry(LEAF, new Style(0.11F, 0.9F, 40, 0.03F, 0.94F, 0.12F, 0.006F, false, false)),
            Map.entry(PETAL, new Style(0.09F, 1, 90, 0.025F, 0.95F, 0.1F, 0.005F, false, false)),
            Map.entry(RUBBLE, new Style(0.13F, 0.7F, 26, 0.7F, 0.97F, 0.25F, 0, false, false)),
            Map.entry(VOID_MOTE, new Style(0.17F, 1, 26, 0, 0.92F, 0.05F, 0, true, true)),
            Map.entry(ECHO, new Style(0.3F, 1.3F, 18, 0, 0.9F, 0, 0, true, true)),
            Map.entry(JELLYFISH, new Style(0.15F, 1, 80, -0.01F, 0.9F, 0, 0.002F, true, true)),
            Map.entry(SPORE, new Style(0.1F, 1.4F, 50, -0.008F, 0.92F, 0, 0.004F, true, false)),
            Map.entry(FIREFLY, new Style(0.11F, 1, 70, 0, 0.94F, 0, 0.007F, true, true)),
            Map.entry(RUNE, new Style(0.13F, 0.8F, 34, -0.03F, 0.92F, 0, 0, true, false)),
            Map.entry(GLINT, new Style(0.17F, 1, 18, 0, 0.9F, 0, 0, true, true)),
            Map.entry(SHOCKWAVE, new Style(4, 1, 13, 0, 0, 0, 0, false, true)),
            Map.entry(SLASH, new Style(1.1F, 1.25F, 7, 0, 0.6F, 0.02F, 0, true, true)));

    public static void init() {
        ModParticles.ALL.values().forEach(type -> ParticleFactoryRegistry.getInstance().register(type, sprites -> (t, world, x, y, z, vx, vy, vz) ->
                type == SHOCKWAVE ? new Ring(world, x, y, z, sprites, vx, (int) vy) : new Mote(world, x, y, z, STYLES.get(type), sprites, vx, vy, vz)));
    }

    private static class Mote extends SpriteBillboardParticle {
        private final Style style;
        private final SpriteProvider sprites;
        private final float turn, phase;
        float full;

        Mote(ClientWorld world, double x, double y, double z, Style style, SpriteProvider sprites, double vx, double vy, double vz) {
            super(world, x, y, z);
            this.style = style;
            this.sprites = sprites;
            setVelocity(vx, vy, vz);
            full = style.size * (0.75F + random.nextFloat() * 0.5F);
            maxAge = Math.max(4, (int) (style.life * (0.75F + random.nextFloat() * 0.5F)));
            gravityStrength = style.gravity;
            velocityMultiplier = style.drag;
            turn = (random.nextFloat() - 0.5F) * 2 * style.spin;
            phase = random.nextFloat() * MathHelper.TAU;
            if (style.spin > 0.04F) angle = prevAngle = phase;
            collidesWithWorld = style.gravity > 0.02F;
            if (style.frames) setSpriteForAge(sprites);
            else setSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            if (dead) return;
            if (style.frames) setSpriteForAge(sprites);
            prevAngle = angle;
            if (!onGround) angle += turn;
            velocityX += MathHelper.sin(phase + age * 0.11F) * style.sway;
            velocityZ += MathHelper.cos(phase + age * 0.09F) * style.sway;
        }

        @Override
        public float getSize(float delta) {
            return full * MathHelper.lerp((age + delta) / maxAge, 1, style.grow);
        }

        /** Aparece en dos ticks y se apaga en el último tercio. */
        @Override
        public void buildGeometry(VertexConsumer buffer, Camera camera, float delta) {
            float left = (maxAge - age - delta) / maxAge;
            alpha = MathHelper.clamp(Math.min(maxAge > 12 ? (age + delta + 0.5F) / 2 : 1, left * 3), 0, 1);
            draw(buffer, camera, delta);
        }

        void draw(VertexConsumer buffer, Camera camera, float delta) {
            super.buildGeometry(buffer, camera, delta);
        }

        @Override
        protected int getBrightness(float delta) {
            return style.bright ? LightmapTextureManager.MAX_LIGHT_COORDINATE : super.getBrightness(delta);
        }

        @Override
        public ParticleTextureSheet getType() {
            return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    /** Onda tumbada en el suelo, visible por arriba y por abajo. */
    private static final class Ring extends Mote {
        private static final Quaternionf UP = new Quaternionf().rotationX(-MathHelper.HALF_PI), DOWN = new Quaternionf().rotationX(MathHelper.HALF_PI);

        Ring(ClientWorld world, double x, double y, double z, SpriteProvider sprites, double radius, int color) {
            super(world, x, y, z, STYLES.get(SHOCKWAVE), sprites, 0, 0, 0);
            full = radius > 0 ? (float) radius : 4;
            maxAge = 10 + (int) (full / 2);
            if (color > 0) setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F);
        }

        @Override
        void draw(VertexConsumer buffer, Camera camera, float delta) {
            method_60373(buffer, camera, UP, delta);
            method_60373(buffer, camera, DOWN, delta);
        }
    }
}
