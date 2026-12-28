package com.mimod.world;

import com.mimod.entity.OverworldMonsters;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Clima del mundo normal. <b>Ventisca</b>: cuando llueve en un bioma frío; ralentiza, congela (salvo con cuero)
 * y trae espectros helados y vagabundos. <b>Sequía</b>: cada tercer día sin lluvia en desiertos y badlands;
 * da hambre (salvo en el agua) y saca escorpiones y momias.
 */
public final class Weather {
    private Weather() {}

    public enum Kind {
        NONE, SNOWSTORM, DROUGHT;

        public String key() {
            return name().toLowerCase();
        }
    }

    public static final String TAG = "mimod_weather";
    /** Máximo de criaturas del clima cerca de cada jugador. */
    public static final int CAP = 3;
    private static final Map<UUID, Kind> LAST = new HashMap<>();

    public static boolean isCold(Biome biome) {
        return biome.getTemperature() < 0.15F;
    }

    public static boolean isArid(Biome biome) {
        return !biome.hasPrecipitation() && biome.getTemperature() >= 1.5F;
    }

    /** Sequía: uno de cada tres días, si no llueve. */
    public static boolean droughtDay(ServerWorld world) {
        return !world.isRaining() && (world.getTimeOfDay() / 24000L) % 3 == 2;
    }

    public static Kind at(ServerWorld world, BlockPos pos) {
        if (world.getRegistryKey() != World.OVERWORLD || !world.isSkyVisible(pos)) return Kind.NONE;
        Biome biome = world.getBiome(pos).value();
        if (world.isRaining() && isCold(biome)) return Kind.SNOWSTORM;
        if (droughtDay(world) && isArid(biome)) return Kind.DROUGHT;
        return Kind.NONE;
    }

    /** Efectos del clima sobre el jugador (cada 2 s). */
    public static void affect(ServerPlayerEntity player, Kind kind) {
        // Platos: el chile picante (resistencia al fuego) abriga; la ensalada (respiración acuática) hidrata.
        if (kind == Kind.SNOWSTORM && player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)) return;
        if (kind == Kind.DROUGHT && player.hasStatusEffect(StatusEffects.WATER_BREATHING)) return;
        if (kind == Kind.SNOWSTORM) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0, true, true));
            if (player.canFreeze()) player.setFrozenTicks(Math.min(player.getMinFreezeDamageTicks() + 20, player.getFrozenTicks() + 50));
        } else if (kind == Kind.DROUGHT && !player.isTouchingWater()) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 60, 0, true, true));
        }
    }

    /** Criaturas que trae el clima cerca del jugador (respeta el tope). */
    public static List<MobEntity> spawnFor(ServerWorld world, BlockPos center, Kind kind) {
        if (kind == Kind.NONE) return List.of();
        int near = world.getEntitiesByClass(MobEntity.class, new Box(center).expand(48),
                m -> m.getCommandTags().contains(TAG)).size();
        if (near >= CAP) return List.of();
        List<EntityType<? extends MobEntity>> types = kind == Kind.SNOWSTORM
                ? List.of(OverworldMonsters.FROST_WRAITH, EntityType.STRAY)
                : List.of(OverworldMonsters.SCORPION, EntityType.HUSK);
        EntityType<? extends MobEntity> type = types.get(world.random.nextInt(types.size()));
        return Waves.spawn(world, List.of(type), i -> WorldEvents.around(world, center, 16, 28), TAG);
    }

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.OVERWORLD || world.getTime() % 40 != 0) return;
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator()) continue;
                Kind kind = at(world, player.getBlockPos());
                if (LAST.put(player.getUuid(), kind) != kind && kind != Kind.NONE) {
                    player.sendMessage(Text.translatable("weather.mimod." + kind.key()).formatted(Formatting.AQUA), true);
                }
                if (kind == Kind.NONE || player.isCreative()) continue;
                affect(player, kind);
                if (world.getTime() % 200 == 0 && world.random.nextFloat() < 0.3F) spawnFor(world, player.getBlockPos(), kind);
            }
        });
    }
}
