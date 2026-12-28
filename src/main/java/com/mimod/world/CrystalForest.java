package com.mimod.world;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

import static com.mimod.DragonRealmMod.id;

/**
 * Bosque de cristal: bioma del mundo normal (robles y abedules de hojas lilas, cristales en el suelo y grifos).
 * Ocupa la mitad de los bosques de abedules (los de "rareza" negativa); ver VanillaBiomeParametersMixin.
 */
public final class CrystalForest {
    private CrystalForest() {}

    public static final RegistryKey<Biome> KEY = RegistryKey.of(RegistryKeys.BIOME, id("crystal_forest"));

    /** El bioma que va en ese punto del ruido: el bosque de cristal sustituye a parte de los abedulares. */
    public static RegistryKey<Biome> replace(MultiNoiseUtil.NoiseHypercube point, RegistryKey<Biome> biome) {
        return biome == BiomeKeys.BIRCH_FOREST && point.weirdness().min() < 0 ? KEY : biome;
    }
}
