package com.mimod.world;

import com.mimod.entity.ModEntities;
import com.mimod.rpg.Reputation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * Asedio a la aldea: 3 oleadas (illagers → ejército del vacío → devastador) atacan desde fuera del pueblo.
 * Barra de jefe con lo que queda. Si se vencen todas: Héroe de la aldea y esmeraldas; si todos se van o
 * amanece, el asedio termina y los atacantes se retiran.
 */
public final class VillageSiege {
    private VillageSiege() {}

    public static final String TAG = "mimod_siege";
    private static final int RADIUS = 96, DURATION = 12000;
    public static final List<List<EntityType<? extends MobEntity>>> WAVES = List.of(
            List.of(EntityType.PILLAGER, EntityType.PILLAGER, EntityType.PILLAGER, EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.VINDICATOR),
            List.of(ModEntities.VOID_CROSSBOWMAN, ModEntities.VOID_CROSSBOWMAN, ModEntities.VOID_CROSSBOWMAN, ModEntities.VOID_WATCHER,
                    ModEntities.VOID_WATCHER, EntityType.VINDICATOR),
            List.of(EntityType.RAVAGER, EntityType.VINDICATOR, EntityType.VINDICATOR, ModEntities.VOID_CROSSBOWMAN, ModEntities.VOID_CROSSBOWMAN));

    private static ServerWorld world;
    private static BlockPos center;
    private static int wave, waveSize;
    private static long until;
    private static ServerBossBar bar;

    public static boolean active() {
        return world != null;
    }

    public static int wave() {
        return wave;
    }

    public static BlockPos center() {
        return center;
    }

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(w -> {
            if (w == world && w.getTime() % 20 == 0) tick();
        });
    }

    /** Empieza un asedio alrededor de {@code pos}; false si ya hay uno. */
    public static boolean start(ServerWorld w, BlockPos pos) {
        if (active()) return false;
        world = w;
        center = pos;
        until = w.getTime() + DURATION;
        bar = new ServerBossBar(Text.empty(), BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);
        tell(Text.translatable("siege.mimod.start").formatted(Formatting.DARK_PURPLE, Formatting.BOLD));
        nextWave();
        return true;
    }

    private static void nextWave() {
        wave++;
        waveSize = Waves.spawn(world, WAVES.get(wave - 1), i -> WorldEvents.around(world, center, 24, 32), TAG).size();
        bar.setName(Text.translatable("siege.mimod.bar", wave, WAVES.size()));
        bar.setPercent(1F);
        world.playSound(null, center, SoundEvents.EVENT_RAID_HORN.value(), SoundCategory.HOSTILE, 4F, 1F);
    }

    private static void tick() {
        List<ServerPlayerEntity> near = players();
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (near.contains(player)) bar.addPlayer(player);
            else bar.removePlayer(player);
        }
        List<MobEntity> alive = Waves.alive(world, center, RADIUS, TAG);
        if (near.isEmpty() || world.getTime() >= until) {
            alive.forEach(MobEntity::discard);
            tell(Text.translatable("siege.mimod.failed").formatted(Formatting.GRAY));
            end();
            return;
        }
        bar.setPercent(waveSize == 0 ? 0F : Math.min(1F, alive.size() / (float) waveSize));
        if (!alive.isEmpty()) return;
        if (wave < WAVES.size()) {
            nextWave();
            return;
        }
        for (ServerPlayerEntity player : near) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HERO_OF_THE_VILLAGE, 24000, 1));
            player.giveItemStack(new ItemStack(Items.EMERALD, 16));
            Reputation.add(player, 100);
        }
        world.playSound(null, center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1F, 1F);
        tell(Text.translatable("siege.mimod.won").formatted(Formatting.GOLD));
        end();
    }

    private static List<ServerPlayerEntity> players() {
        return world.getPlayers(p -> !p.isSpectator() && p.squaredDistanceTo(center.toCenterPos()) < RADIUS * RADIUS);
    }

    private static void tell(Text text) {
        players().forEach(p -> p.sendMessage(text, false));
    }

    private static void end() {
        bar.clearPlayers();
        world = null;
        wave = 0;
    }
}
