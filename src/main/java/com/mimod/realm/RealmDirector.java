package com.mimod.realm;

import com.mimod.DragonRealmMod;
import com.mimod.entity.ModEntities;
import com.mimod.entity.VoidWyvernEntity;
import com.mimod.portal.ModPortals;
import com.mimod.portal.RealmTeleporter;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;

import java.util.List;
import java.util.UUID;

/**
 * Controla los enemigos de las dimensiones del mod:
 *  - Dragones del vacío alrededor de los jugadores (Tierras del Vacío y Dragon Realm).
 *  - Progresión de jefes: Caballero Dracónico → Hechicero del Vacío → Titán del Vacío (en las Tierras del Vacío)
 *    → Ender Dragon (en el Dragon Realm) → vuelta a empezar.
 *    Solo hay un jefe a la vez; tras derrotarlo, el siguiente aparece a los {@link #BOSS_RESPAWN_DELAY} ticks.
 */
public final class RealmDirector {
    private RealmDirector() {}

    private static final int CHECK_INTERVAL = 100;          // 5 s
    private static final long FIRST_BOSS_DELAY = 1200;      // 1 min tras llegar el primer jugador
    private static final long BOSS_RESPAWN_DELAY = 6000;    // 5 min entre jefes
    private static final long LOST_BOSS_TIMEOUT = 36000;    // 30 min sin encontrar al jefe → se da por perdido
    private static final int MAX_WYVERNS_NEAR_PLAYER = 3;
    private static final int MAX_WYVERNS_TOTAL = 12;

    private static boolean hubCheckPending = false;

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (isModDimension(world)) tick(world);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register(RealmDirector::onEntityRemoved);
    }

    private static void tick(ServerWorld world) {
        RealmState state = RealmState.get(world.getServer());
        if (world.getTime() % CHECK_INTERVAL != 0) return;

        if (hubCheckPending && world.getRegistryKey().equals(DragonRealmMod.DRAGON_REALM)) {
            hubCheckPending = false;
            RealmTeleporter.ensureHub(world, state, ModPortals.DRAGON_REALM);
        }

        List<ServerPlayerEntity> players = world.getPlayers(p -> p.isAlive() && !p.isSpectator());
        if (players.isEmpty() || world.getDifficulty() == Difficulty.PEACEFUL) return;

        for (ServerPlayerEntity player : players) maybeSpawnWyvern(world, player);

        long now = world.getTime();
        UUID active = state.getActiveBoss();
        if (active != null) {
            if (world.getEntity(active) == null && now - state.getActiveBossSince() > LOST_BOSS_TIMEOUT) {
                state.setActiveBoss(null, now);
            }
            return;
        }
        if (state.getNextBossTick() < 0) {
            state.setNextBossTick(now + FIRST_BOSS_DELAY);
            return;
        }
        // Los jefes de tierra salen en las Tierras del Vacío; la Ender Dragon, en el Dragon Realm.
        boolean dragonTurn = state.getStage() >= RealmState.STAGE_DRAGON;
        if (dragonTurn != world.getRegistryKey().equals(DragonRealmMod.DRAGON_REALM)) return;
        if (now >= state.getNextBossTick()) {
            spawnBoss(world, state, players.get(world.random.nextInt(players.size())));
        }
    }

    // ---------------------------------------------------------------- dragones del vacío

    private static void maybeSpawnWyvern(ServerWorld world, ServerPlayerEntity player) {
        if (world.random.nextFloat() > 0.5F) return;
        if (world.getEntitiesByType(ModEntities.VOID_WYVERN, e -> true).size() >= MAX_WYVERNS_TOTAL) return;
        if (world.getEntitiesByClass(VoidWyvernEntity.class, player.getBoundingBox().expand(64), e -> true).size()
                >= MAX_WYVERNS_NEAR_PLAYER) return;

        int x = player.getBlockX() + world.random.nextInt(49) - 24;
        int z = player.getBlockZ() + world.random.nextInt(49) - 24;
        int y = MathHelper.clamp(player.getBlockY() + 16 + world.random.nextInt(9), world.getBottomY() + 10, world.getTopY() - 4);
        BlockPos pos = new BlockPos(x, y, z);
        if (!world.isChunkLoaded(pos) || !world.isAir(pos) || !world.isAir(pos.up())) return;

        ModEntities.VOID_WYVERN.spawn(world, pos, SpawnReason.EVENT);
    }

    // ---------------------------------------------------------------- jefes

    private static void spawnBoss(ServerWorld world, RealmState state, ServerPlayerEntity near) {
        long now = world.getTime();
        BlockPos hub = RealmTeleporter.ensureHub(world, state,
                world.getRegistryKey().equals(DragonRealmMod.DRAGON_REALM) ? ModPortals.DRAGON_REALM : ModPortals.VOID_LANDS);

        if (state.getStage() >= RealmState.STAGE_DRAGON) {
            EnderDragonEntity dragon = EntityType.ENDER_DRAGON.create(world);
            if (dragon == null) return;
            dragon.setFightOrigin(hub);
            dragon.refreshPositionAndAngles(hub.getX() + 0.5, hub.getY() + 40, hub.getZ() + 0.5, world.random.nextFloat() * 360F, 0);
            dragon.getPhaseManager().setPhase(PhaseType.HOLDING_PATTERN);
            world.spawnEntity(dragon);
            state.setActiveBoss(dragon.getUuid(), now);
            announce(world, Text.translatable("message.mimod.dragon_spawned").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD));
            world.playSound(null, hub, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 5.0F, 0.8F);
            return;
        }

        EntityType<? extends MobEntity> type = switch (state.getStage()) {
            case RealmState.STAGE_KNIGHT -> ModEntities.DRAGON_KNIGHT;
            case RealmState.STAGE_SORCERER -> ModEntities.VOID_SORCERER;
            default -> ModEntities.VOID_TITAN;
        };
        BlockPos pos = findGroundNear(world, near.getBlockPos(), hub);
        MobEntity boss = type.spawn(world, pos, SpawnReason.EVENT);
        if (boss == null) return;
        state.setActiveBoss(boss.getUuid(), now);

        announce(world, Text.translatable("message.mimod.boss_spawned", boss.getDisplayName()).formatted(Formatting.GOLD));
        world.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 2.0F, 1.0F);
    }

    /** Busca suelo firme a ~16 bloques del jugador; si todo es vacío, usa la plataforma central. */
    private static BlockPos findGroundNear(ServerWorld world, BlockPos center, BlockPos fallback) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = world.random.nextDouble() * Math.PI * 2;
            int x = center.getX() + (int) (Math.cos(angle) * 16);
            int z = center.getZ() + (int) (Math.sin(angle) * 16);
            world.getChunk(x >> 4, z >> 4);
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > world.getBottomY() + 1 && Math.abs(y - center.getY()) < 24) return new BlockPos(x, y, z);
        }
        return fallback;
    }

    private static void onEntityRemoved(Entity entity, ServerWorld world) {
        if (!isModDimension(world)) return;
        RealmState state = RealmState.get(world.getServer());
        if (!entity.getUuid().equals(state.getActiveBoss())) return;

        Entity.RemovalReason reason = entity.getRemovalReason();
        long now = world.getTime();
        if (reason == Entity.RemovalReason.KILLED) {
            state.setActiveBoss(null, now);
            state.setNextBossTick(now + BOSS_RESPAWN_DELAY);
            if (entity instanceof EnderDragonEntity) {
                state.setStage(RealmState.STAGE_KNIGHT);
                hubCheckPending = true; // la dragona puede haber roto el portal de vuelta
                announce(world, Text.translatable("message.mimod.dragon_defeated").formatted(Formatting.GREEN));
            } else {
                state.setStage(state.getStage() + 1);
                announce(world, Text.translatable(state.getStage() >= RealmState.STAGE_DRAGON
                        ? "message.mimod.boss_defeated_dragon_next"
                        : "message.mimod.boss_defeated", entity.getDisplayName()).formatted(Formatting.GREEN));
            }
        } else if (reason == Entity.RemovalReason.DISCARDED || reason == Entity.RemovalReason.CHANGED_DIMENSION) {
            // Desapareció sin morir (dificultad pacífica, comando, etc.): se vuelve a intentar más tarde.
            state.setActiveBoss(null, now);
            state.setNextBossTick(now + FIRST_BOSS_DELAY);
        }
        // UNLOADED_TO_CHUNK / UNLOADED_WITH_PLAYER: sigue vivo en el mundo, no se hace nada.
    }

    private static boolean isModDimension(ServerWorld world) {
        return world.getRegistryKey().equals(DragonRealmMod.DRAGON_REALM) || world.getRegistryKey().equals(DragonRealmMod.VOID_LANDS);
    }

    private static void announce(ServerWorld world, Text message) {
        for (ServerPlayerEntity player : world.getPlayers()) player.sendMessage(message, false);
    }
}
