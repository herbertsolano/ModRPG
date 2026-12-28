package com.mimod.dusk;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

import static com.mimod.DragonRealmMod.id;

/**
 * Bosque del Ocaso: dimensión en atardecer eterno (data/mimod/dimension/dusk_forest.json) con jefes en cadena.
 * El avance de cada jugador ({@link #PROGRESS}) dice cuántos jefes venció; las zonas de los siguientes lo rechazan
 * con efectos hasta que vence al anterior (idea de Twilight Forest, código propio).
 */
public final class DuskForest {
    private DuskForest() {}

    public static final RegistryKey<World> DIMENSION = DragonRealmMod.DUSK_FOREST;

    /** Jefes en orden: vencer al de índice i deja el avance en i + 1. {@code biome} = zona que protege (null = sin zona). */
    public enum Boss {
        NAGA("naga", "dusk_woods"), DUSK_LICH("dusk_lich", "dusk_ruins"), MINOTAUR_KING("minotaur_king", null),
        HYDRA("hydra", "dusk_swamp"), SNOW_QUEEN("snow_queen", "dusk_glacier");

        public final String id, biome;

        Boss(String id, String biome) {
            this.id = id;
            this.biome = biome;
        }

        public Text title() {
            return Text.translatable("entity.mimod." + id);
        }
    }

    /** Jefes vencidos por el jugador en orden (0..5). Se conserva al morir. */
    public static final AttachmentType<Integer> PROGRESS = AttachmentRegistry.<Integer>builder().persistent(Codec.INT).copyOnDeath()
            .buildAndRegister(id("dusk_progress"));

    public static int progress(PlayerEntity player) {
        return player.getAttachedOrElse(PROGRESS, 0);
    }

    /** Apunta que el jugador venció a {@code boss} (solo avanza si era el siguiente o uno posterior). */
    public static void defeated(PlayerEntity player, Boss boss) {
        if (progress(player) <= boss.ordinal()) {
            player.setAttached(PROGRESS, boss.ordinal() + 1);
            Boss[] all = Boss.values();
            player.sendMessage(boss.ordinal() + 1 < all.length
                    ? Text.translatable("dusk.mimod.unlocked", all[boss.ordinal() + 1].title()).formatted(Formatting.GOLD)
                    : Text.translatable("dusk.mimod.completed").formatted(Formatting.GOLD), false);
        }
    }

    /** Jefe que el jugador aún debe vencer para entrar en {@code biome}, o null si puede pasar. */
    public static Boss blocking(PlayerEntity player, String biome) {
        for (Boss boss : Boss.values()) {
            if (biome.equals(boss.biome) && progress(player) < boss.ordinal()) return Boss.values()[progress(player)];
        }
        return null;
    }

    /** Zona cerrada: efectos según el bioma y aviso. Devuelve true si el jugador estaba en una zona que aún no puede pisar. */
    public static boolean enforce(ServerPlayerEntity player) {
        if (player.isCreative() || player.isSpectator()) return false;
        var biome = player.getWorld().getBiome(player.getBlockPos()).getKey();
        if (biome.isEmpty() || !biome.get().getValue().getNamespace().equals(DragonRealmMod.MOD_ID)) return false;
        String name = biome.get().getValue().getPath();
        Boss next = blocking(player, name);
        if (next == null) return false;
        switch (name) {
            case "dusk_ruins" -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 1, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 60, 2, true, false));
            }
            case "dusk_swamp" -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 60, 2, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0, true, false));
            }
            default -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2, true, false));
                player.setFrozenTicks(Math.min(player.getMinFreezeDamageTicks() + 20, player.getFrozenTicks() + 40));
            }
        }
        player.sendMessage(Text.translatable("dusk.mimod.locked", next.title()).formatted(Formatting.DARK_RED), true);
        return true;
    }

    public static void init() {
        DuskFauna.init();
        DuskFarm.init();
        DuskBosses.init();
        DuskGear.init();
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != DIMENSION || world.getTime() % 20 != 0) return;
            for (ServerPlayerEntity player : world.getPlayers()) enforce(player);
        });
    }

    /** Objetos del Bosque del Ocaso para la pestaña creativa. */
    public static List<Item> items() {
        var list = new ArrayList<Item>(List.of(DuskFarm.COPPER_BERRY_BUSH.asItem(),
                DuskFarm.IRON_BERRY_BUSH.asItem(), DuskFarm.COPPER_NUGGET, DuskFarm.DRYING_RACK.asItem(), DuskFarm.JERKY, DuskFarm.FIREFLY_JAR_ITEM));
        list.addAll(DuskGear.items());
        return list;
    }

    public static ServerWorld world(MinecraftServer server) {
        return server.getWorld(DIMENSION);
    }
}
