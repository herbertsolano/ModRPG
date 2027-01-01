package com.mimod.world;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.LinkedHashMap;
import java.util.Map;

/** Partículas del mod. Cómo se mueven lo dice {@code client/ParticleStyles}; los dibujos salen de {@code tools/gen_particles.py}. */
public final class ModParticles {
    private ModParticles() {}

    public static final Map<String, SimpleParticleType> ALL = new LinkedHashMap<>();

    public static final SimpleParticleType DRAGON_FLAME = add("dragon_flame"), SOUL_FLAME = add("soul_flame"), EMBER = add("ember"),
            FROST = add("frost"), SPARK = add("spark"), SHADE = add("shade"), LEAF = add("leaf"), PETAL = add("petal"), RUBBLE = add("rubble"),
            VOID_MOTE = add("void_mote"), ECHO = add("echo"), JELLYFISH = add("jellyfish"), SPORE = add("spore"), FIREFLY = add("firefly"),
            RUNE = add("rune"), GLINT = add("glint"), SHOCKWAVE = add("shockwave"), SLASH = add("slash");

    public static void init() {}

    private static SimpleParticleType add(String name) {
        SimpleParticleType type = Registry.register(Registries.PARTICLE_TYPE, DragonRealmMod.id(name), FabricParticleTypes.simple());
        ALL.put(name, type);
        return type;
    }

    /** Aro de polvo a ras de suelo que se abre hasta {@code radius} bloques. El radio y el color viajan en la velocidad. */
    public static void shockwave(ServerWorld world, Vec3d at, double radius, int color) {
        world.spawnParticles(SHOCKWAVE, at.x, at.y + 0.15, at.z, 0, radius, color, 0, 1);
    }
}
