package com.mimod.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.OreFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static com.mimod.DragonRealmMod.id;

/**
 * Coloca exactamente UN bloque de mena dentro del chunk del origen (nunca en el vecino), sobre el primer bloque
 * que coincida con algún objetivo. Con "rarity_filter" en el placed_feature, solo una parte de los chunks la tiene.
 */
public class SingleOreFeature extends Feature<SingleOreFeature.Config> {
    private static final int TRIES = 128, VERTICAL_SPREAD = 16;

    /** {@code dimension}: limita la mena a una dimensión (para biomas vanilla compartidos, como las tierras altas del End). */
    public record Config(List<OreFeatureConfig.Target> targets, Optional<RegistryKey<World>> dimension) implements FeatureConfig {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                OreFeatureConfig.Target.CODEC.listOf().fieldOf("targets").forGetter(Config::targets),
                World.CODEC.optionalFieldOf("dimension").forGetter(Config::dimension)).apply(i, Config::new));
    }

    public static final Feature<Config> SINGLE_ORE = Registry.register(Registries.FEATURE,
            id("single_ore"), new SingleOreFeature());

    private SingleOreFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean generate(FeatureContext<Config> context) {
        Config config = context.getConfig();
        StructureWorldAccess world = context.getWorld();
        if (config.dimension().isPresent() && !world.toServerWorld().getRegistryKey().equals(config.dimension().get())) return false;
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();
        int chunkX = origin.getX() & ~15, chunkZ = origin.getZ() & ~15;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < TRIES; i++) {
            pos.set(chunkX + random.nextInt(16), origin.getY() + random.nextBetween(-VERTICAL_SPREAD, VERTICAL_SPREAD), chunkZ + random.nextInt(16));
            if (world.isOutOfHeightLimit(pos)) continue;
            BlockState state = world.getBlockState(pos);
            for (OreFeatureConfig.Target target : config.targets()) {
                if (target.target.test(state, random)) {
                    world.setBlockState(pos, target.state, 2);
                    return true;
                }
            }
        }
        return false;
    }

    private static void addOre(String placed, String... biomes) {
        List<RegistryKey<Biome>> keys = Arrays.stream(biomes).map(b -> RegistryKey.of(RegistryKeys.BIOME, Identifier.of(b))).toList();
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(keys), GenerationStep.Feature.UNDERGROUND_ORES,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(placed)));
    }

    /** Una mena por dimensión del mod. */
    public static void init() {
        addOre("umbrite_ore", "mimod:void_forest", "mimod:crystal_fields", "mimod:ashen_wastes");
        addOre("draconite_ore", "mimod:dragon_highlands");
        addOre("resonite_ore", "mimod:sculk_caverns", "mimod:echo_hollows", "mimod:silent_depths");
    }
}
