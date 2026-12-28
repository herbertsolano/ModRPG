package com.mimod.world;

import com.mimod.entity.OverworldMonsters;
import com.mimod.rpg.Reputation;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.TraderLlamaEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Caravanas y asaltos de bandidos.
 * Caravana: de día pasa un comerciante con 2 llamas camino de un destino lejano; al minuto la emboscan bandidos.
 * Si llega (o aguanta 5 minutos), los jugadores que la escoltan cobran esmeraldas y reputación.
 * Asalto de bandidos (evento de noche): bandidos y su jefe atacan a los aldeanos.
 */
public final class Caravans {
    private Caravans() {}

    public static final String TAG = "mimod_caravan", TO = "mimod_caravan_to:", SINCE = "mimod_caravan_t:", AMBUSHED = "mimod_caravan_ambushed";
    public static final String RAID_TAG = "mimod_bandit_raid";
    public static final int AMBUSH_AFTER = 1200, GIVE_UP = 6000, TRIP = 160, ESCORT_RADIUS = 32;
    private static long rolledDay = -1;

    /** Caravana cerca de {@code pos}, camino de un destino a {@link #TRIP} bloques. Devuelve el comerciante. */
    public static WanderingTraderEntity spawn(ServerWorld world, BlockPos pos) {
        WanderingTraderEntity trader = EntityType.WANDERING_TRADER.create(world);
        if (trader == null) return null;
        trader.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        trader.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
        double angle = world.random.nextDouble() * Math.PI * 2;
        BlockPos to = world.getTopPosition(Heightmap.Type.WORLD_SURFACE,
                pos.add(MathHelper.floor(Math.cos(angle) * TRIP), 0, MathHelper.floor(Math.sin(angle) * TRIP)));
        trader.setWanderTarget(to);
        trader.setDespawnDelay(GIVE_UP + 2400);
        trader.addCommandTag(TAG);
        trader.addCommandTag(TO + to.getX() + "," + to.getZ());
        trader.addCommandTag(SINCE + world.getTime());
        trader.setCustomName(Text.translatable("caravan.mimod.name"));
        world.spawnEntity(trader);
        for (int i = 0; i < 2; i++) {
            TraderLlamaEntity llama = EntityType.TRADER_LLAMA.create(world);
            if (llama == null) continue;
            llama.refreshPositionAndAngles(pos.getX() + 1.5 + i, pos.getY(), pos.getZ() + 0.5, 0, 0);
            world.spawnEntity(llama);
            llama.attachLeash(trader, true);
        }
        tell(world, pos, Text.translatable("caravan.mimod.start").formatted(Formatting.GOLD));
        return trader;
    }

    /** Emboscada: 3 bandidos aparecen cerca y van a por el comerciante. */
    public static List<MobEntity> ambush(ServerWorld world, WanderingTraderEntity trader) {
        trader.addCommandTag(AMBUSHED);
        List<MobEntity> bandits = Waves.spawn(world, List.of(OverworldMonsters.BANDIT, OverworldMonsters.BANDIT, OverworldMonsters.BANDIT),
                i -> WorldEvents.around(world, trader.getBlockPos(), 8, 14), RAID_TAG);
        bandits.forEach(b -> b.setTarget(trader));
        tell(world, trader.getBlockPos(), Text.translatable("caravan.mimod.ambush").formatted(Formatting.RED));
        return bandits;
    }

    /** La caravana llega: paga a los jugadores cercanos. Devuelve a cuántos pagó. */
    public static int arrive(ServerWorld world, WanderingTraderEntity trader) {
        trader.removeCommandTag(TAG);
        List<ServerPlayerEntity> escorts = world.getPlayers(p -> !p.isSpectator() && p.squaredDistanceTo(trader) < ESCORT_RADIUS * ESCORT_RADIUS);
        for (ServerPlayerEntity player : escorts) {
            player.giveItemStack(new ItemStack(Items.EMERALD, 8 + world.random.nextInt(7)));
            player.addExperience(30);
            Reputation.add(player, 20);
            player.sendMessage(Text.translatable("caravan.mimod.arrived").formatted(Formatting.GREEN), false);
        }
        world.playSound(null, trader.getBlockPos(), SoundEvents.ENTITY_VILLAGER_CELEBRATE, SoundCategory.NEUTRAL, 1F, 1F);
        return escorts.size();
    }

    /** Asalto nocturno: 4 bandidos y su jefe aparecen a 24-32 bloques y atacan la aldea. */
    public static List<MobEntity> raid(ServerWorld world, BlockPos center) {
        List<MobEntity> raiders = Waves.spawn(world, List.of(OverworldMonsters.BANDIT, OverworldMonsters.BANDIT, OverworldMonsters.BANDIT,
                OverworldMonsters.BANDIT, OverworldMonsters.BANDIT_CHIEF), i -> WorldEvents.around(world, center, 24, 32), RAID_TAG);
        tell(world, center, Text.translatable("event.mimod.bandidos.start").formatted(Formatting.DARK_RED, Formatting.BOLD));
        world.playSound(null, center, SoundEvents.EVENT_RAID_HORN.value(), SoundCategory.HOSTILE, 3F, 1.3F);
        return raiders;
    }

    private static long number(WanderingTraderEntity trader, String prefix, int part) {
        for (String tag : trader.getCommandTags()) {
            if (tag.startsWith(prefix)) return Long.parseLong(tag.substring(prefix.length()).split(",")[part]);
        }
        return 0;
    }

    private static void tell(ServerWorld world, BlockPos pos, Text text) {
        world.getPlayers(p -> p.squaredDistanceTo(pos.toCenterPos()) < 64 * 64).forEach(p -> p.sendMessage(text, false));
    }

    private static void tick(ServerWorld world) {
        List<WanderingTraderEntity> caravans = new ArrayList<>();
        for (ServerPlayerEntity player : world.getPlayers()) {
            caravans.addAll(world.getEntitiesByClass(WanderingTraderEntity.class, player.getBoundingBox().expand(96),
                    t -> t.getCommandTags().contains(TAG) && !caravans.contains(t)));
        }
        for (WanderingTraderEntity trader : caravans) {
            long age = world.getTime() - number(trader, SINCE, 0);
            double dx = trader.getX() - number(trader, TO, 0), dz = trader.getZ() - number(trader, TO, 1);
            if (dx * dx + dz * dz < 100 || age > GIVE_UP) arrive(world, trader);
            else if (age > AMBUSH_AFTER && !trader.getCommandTags().contains(AMBUSHED)) ambush(world, trader);
        }
    }

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.OVERWORLD || world.getTime() % 20 != 0) return;
            tick(world);
            // una caravana al día (35 %), a media mañana, cerca de un jugador al aire libre
            long time = world.getTimeOfDay() % 24000, day = world.getTimeOfDay() / 24000;
            if (time >= 2000 && time < 3000 && rolledDay != day) {
                rolledDay = day;
                var players = world.getPlayers(p -> !p.isSpectator() && world.isSkyVisible(p.getBlockPos()));
                if (!players.isEmpty() && world.random.nextFloat() < 0.35F) {
                    spawn(world, WorldEvents.around(world, players.get(world.random.nextInt(players.size())).getBlockPos(), 18, 26));
                }
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof WanderingTraderEntity trader && trader.getCommandTags().contains(TAG) && entity.getWorld() instanceof ServerWorld world) {
                tell(world, trader.getBlockPos(), Text.translatable("caravan.mimod.lost").formatted(Formatting.GRAY));
            }
        });
    }
}
