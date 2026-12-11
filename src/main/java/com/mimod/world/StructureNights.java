package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.entity.DimensionMobs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

/** Noches con evento en estructuras: el cementerio maldito saca a sus muertos y al faro llega una tormenta pirata.
 *  Una vez por noche y por jugador, al estar dentro de la estructura de noche. */
public final class StructureNights {
    private StructureNights() {}

    public enum Night {
        CEMETERY("cursed_cemetery"), LIGHTHOUSE("lighthouse");

        public final RegistryKey<Structure> structure;

        Night(String id) {
            structure = RegistryKey.of(RegistryKeys.STRUCTURE, Identifier.of(DragonRealmMod.MOD_ID, id));
        }
    }

    public static final String TAG = "mimod_structure_night";
    private static final Map<UUID, Map<Night, Long>> LAST = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.OVERWORLD || world.getTime() % 100 != 0 || !world.isNight()) return;
            long night = world.getTimeOfDay() / 24000L;
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator()) continue;
                for (Night n : Night.values()) {
                    if (!inside(world, player.getBlockPos(), n)) continue;
                    Map<Night, Long> seen = LAST.computeIfAbsent(player.getUuid(), u -> new HashMap<>());
                    if (seen.getOrDefault(n, -1L) == night) continue;
                    seen.put(n, night);
                    start(world, player.getBlockPos(), n);
                }
            }
        });
    }

    public static boolean inside(ServerWorld world, BlockPos pos, Night night) {
        var structure = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(night.structure);
        return structure != null && world.getStructureAccessor().getStructureContaining(pos, structure).hasChildren();
    }

    /** Empieza el evento junto a {@code center}; devuelve los monstruos que salen. */
    public static List<MobEntity> start(ServerWorld world, BlockPos center, Night night) {
        return start(world, center, night, world.getMoonPhase() == 0);
    }

    /** {@code fullMoon}: en el cementerio se levanta además el rey liche. */
    public static List<MobEntity> start(ServerWorld world, BlockPos center, Night night, boolean fullMoon) {
        int tier = MobProgression.tier(world);
        List<EntityType<? extends MobEntity>> types = new ArrayList<>();
        Text message;
        if (night == Night.CEMETERY) {
            for (int i = 0; i < 3 + tier; i++) types.add(i % 3 == 0 ? EntityType.SKELETON : EntityType.ZOMBIE);
            types.add(DimensionMobs.BY_DIMENSION.get("overworld").get(0)); // espectro de tumba
            for (int i = 0; i < 2 + tier / 2; i++) types.add(DimensionMobs.GHOST);
            if (tier >= 3) types.add(EntityType.WITHER_SKELETON);
            if (fullMoon) types.add(com.mimod.adventure.LichKing.LICH_KING);
            message = Text.translatable(fullMoon ? "event.mimod.lich_rises" : "event.mimod.cemetery_night").formatted(Formatting.DARK_GREEN);
        } else {
            world.setWeather(0, 6000, true, true);
            for (int i = 0; i < 2 + tier; i++) types.add(i % 2 == 0 ? EntityType.DROWNED : EntityType.PILLAGER);
            types.add(EntityType.VINDICATOR);
            message = Text.translatable("event.mimod.pirate_storm").formatted(Formatting.DARK_AQUA);
        }
        for (ServerPlayerEntity p : world.getPlayers(p -> p.squaredDistanceTo(center.toCenterPos()) < 64 * 64)) p.sendMessage(message, false);
        return Waves.spawn(world, types, i -> WorldEvents.around(world, center, 5, 12), TAG);
    }
}
