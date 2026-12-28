package com.mimod.world;

import com.mimod.entity.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static com.mimod.DragonRealmMod.id;

/** Castillo gigante: el trono lanza oleadas con todos los monstruos del juego y al final sale el Emperador del Castillo. */
public final class GrandCastle {
    public static final int WAVE_SIZE = 10;
    /** Monstruos de agua o enormes que no caben o no tienen sentido en tierra. */
    private static final Set<EntityType<?>> EXCLUDED = Set.of(EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN, EntityType.GIANT,
            EntityType.ENDER_DRAGON, EntityType.WITHER);
    private static List<EntityType<? extends MobEntity>> mobs;

    private GrandCastle() {}

    /** Todos los monstruos (vanilla y del mod) que no son jefes: grupo MONSTER y vida base de 120 o menos; de más débil a más fuerte. */
    @SuppressWarnings("unchecked")
    public static List<EntityType<? extends MobEntity>> mobs() {
        if (mobs != null) return mobs;
        List<EntityType<? extends MobEntity>> list = new ArrayList<>();
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            if (type.getSpawnGroup() != SpawnGroup.MONSTER || EXCLUDED.contains(type) || type == ModEntities.CASTLE_EMPEROR
                    || ModEntities.BOSSES.contains(type) || !DefaultAttributeRegistry.hasDefinitionFor((EntityType<? extends LivingEntity>) type)) continue;
            if (health(type) <= 120) list.add((EntityType<? extends MobEntity>) type);
        }
        list.sort(Comparator.comparingDouble(GrandCastle::health).thenComparing(t -> Registries.ENTITY_TYPE.getId(t).toString()));
        return mobs = List.copyOf(list);
    }

    @SuppressWarnings("unchecked")
    private static double health(EntityType<?> type) {
        var container = DefaultAttributeRegistry.get((EntityType<? extends LivingEntity>) type);
        return container.has(EntityAttributes.GENERIC_MAX_HEALTH) ? container.getBaseValue(EntityAttributes.GENERIC_MAX_HEALTH) : 20;
    }

    public static int waveCount() {
        return (mobs().size() + WAVE_SIZE - 1) / WAVE_SIZE;
    }

    /** El trono del castillo: oleadas calculadas del registro de criaturas. */
    public static class Throne extends Dungeons.CoreBlock {
        public Throne(Settings settings) {
            super(settings, List.of(), List.of(ModEntities.CASTLE_EMPEROR), false,
                    RegistryKey.of(RegistryKeys.LOOT_TABLE,
                            id("chests/castle_throne")));
        }

        @Override
        protected int waveCount() {
            return GrandCastle.waveCount();
        }

        @Override
        protected List<EntityType<? extends MobEntity>> wave(ServerWorld world, BlockPos pos, int number) {
            var all = mobs();
            return all.subList((number - 1) * WAVE_SIZE, Math.min(all.size(), number * WAVE_SIZE));
        }
    }
}
