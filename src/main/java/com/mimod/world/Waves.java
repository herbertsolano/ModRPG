package com.mimod.world;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Oleadas de monstruos marcados con una etiqueta (mazmorras y asedios). */
public final class Waves {
    private Waves() {}

    /** Hace aparecer cada tipo en {@code at.apply(i)}; no desaparecen solos. */
    public static List<MobEntity> spawn(ServerWorld world, List<EntityType<? extends MobEntity>> types, IntFunction<BlockPos> at, String tag) {
        List<MobEntity> spawned = new ArrayList<>();
        for (int i = 0; i < types.size(); i++) {
            MobEntity mob = types.get(i).create(world);
            if (mob == null) continue;
            BlockPos pos = at.apply(i);
            mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.random.nextFloat() * 360F, 0F);
            mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
            mob.setPersistent();
            mob.addCommandTag(tag);
            world.spawnEntity(mob);
            spawned.add(mob);
        }
        return spawned;
    }

    /** Monstruos vivos con la etiqueta a menos de {@code radius} bloques. */
    public static List<MobEntity> alive(World world, BlockPos center, double radius, String tag) {
        return world.getEntitiesByClass(MobEntity.class, new Box(center).expand(radius), e -> e.isAlive() && e.getCommandTags().contains(tag));
    }
}
