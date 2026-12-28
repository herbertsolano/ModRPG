package com.mimod.mixin;

import com.mimod.world.CrystalForest;
import com.mimod.world.StrangeCaves;
import com.mojang.datafixers.util.Pair;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.biome.source.util.VanillaBiomeParameters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

/** Mete el Bosque de cristal en el mundo normal (en lugar de parte de los bosques de abedules) y las cuevas raras. */
@Mixin(VanillaBiomeParameters.class)
public abstract class VanillaBiomeParametersMixin {
    @ModifyVariable(method = "writeOverworldBiomeParameters", at = @At("HEAD"), argsOnly = true)
    private Consumer<Pair<MultiNoiseUtil.NoiseHypercube, RegistryKey<Biome>>> mimod$crystalForest(
            Consumer<Pair<MultiNoiseUtil.NoiseHypercube, RegistryKey<Biome>>> parameters) {
        return pair -> {
            parameters.accept(Pair.of(pair.getFirst(), CrystalForest.replace(pair.getFirst(), pair.getSecond())));
            StrangeCaves.addTo(pair.getSecond(), parameters);
        };
    }
}
