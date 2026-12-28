package com.mimod.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** Oleadas de monstruos marcados con una etiqueta (mazmorras y asedios). */
public final class Waves {
    private Waves() {}

    /** Hace aparecer una criatura centrada en {@code pos}, mirando a cualquier lado y con su equipo; {@code setup} la prepara antes de salir. */
    public static <T extends Entity> T place(ServerWorld world, EntityType<T> type, BlockPos pos, Consumer<? super T> setup) {
        return type.spawn(world, setup::accept, pos, SpawnReason.EVENT, false, false);
    }

    /** Refuerzo que {@code leader} llama a su lado, a esa distancia, contra su mismo objetivo. */
    public static <T extends MobEntity> T call(ServerWorld world, MobEntity leader, EntityType<T> type, double dx, double dy, double dz) {
        return place(world, type, leader.getBlockPos(), mob -> {
            mob.setPosition(leader.getX() + dx, leader.getY() + dy, leader.getZ() + dz);
            mob.setTarget(leader.getTarget());
        });
    }

    /** Rayo en {@code at}; si es {@code cosmetic}, solo se ve y se oye. */
    public static void lightning(ServerWorld world, Vec3d at, boolean cosmetic) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(at);
        bolt.setCosmetic(cosmetic);
        world.spawnEntity(bolt);
    }

    /** Lleva al jugador al centro del bloque {@code pos} sin cambiar hacia dónde mira. */
    public static void teleport(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        player.teleport(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYaw(), player.getPitch());
    }

    /** Hace aparecer cada tipo en {@code at.apply(i)}; no desaparecen solos. */
    public static List<MobEntity> spawn(ServerWorld world, List<EntityType<? extends MobEntity>> types, IntFunction<BlockPos> at, String tag) {
        List<MobEntity> spawned = new ArrayList<>();
        for (int i = 0; i < types.size(); i++) {
            MobEntity mob = place(world, types.get(i), at.apply(i), m -> {
                m.setPersistent();
                m.addCommandTag(tag);
            });
            if (mob != null) spawned.add(mob);
        }
        return spawned;
    }

    /** Monstruos vivos con la etiqueta a menos de {@code radius} bloques. */
    public static List<MobEntity> alive(World world, BlockPos center, double radius, String tag) {
        return world.getEntitiesByClass(MobEntity.class, new Box(center).expand(radius), e -> e.isAlive() && e.getCommandTags().contains(tag));
    }
}
