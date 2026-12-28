package com.mimod.rpg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.mimod.DragonRealmMod.id;

/**
 * Diario del explorador: cada criatura que matas queda anotada con cuántas llevas, su vida, el botín que has visto soltar
 * y los biomas donde la encontraste. Se conserva al morir; el libro (clic derecho) lo muestra.
 */
public final class Bestiary {
    private Bestiary() {}

    public static final int MAX_DROPS = 8, MAX_BIOMES = 4;

    public record Entry(int kills, float health, List<String> drops, List<String> biomes) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("kills").forGetter(Entry::kills),
                Codec.FLOAT.fieldOf("health").forGetter(Entry::health),
                Codec.STRING.listOf().fieldOf("drops").forGetter(Entry::drops),
                Codec.STRING.listOf().fieldOf("biomes").forGetter(Entry::biomes)
        ).apply(i, Entry::new));
    }

    public static final Codec<Map<String, Entry>> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC);
    /** Por la red van números de registro: con los nombres, un diario lleno no cabe en el paquete (32 KB) y se cerraría la partida. */
    public static final PacketCodec<RegistryByteBuf, Map<String, Entry>> PACKET_CODEC = PacketCodecs.map(HashMap::new, reference(RegistryKeys.ENTITY_TYPE), PacketCodec.tuple(
            PacketCodecs.VAR_INT, Entry::kills, PacketCodecs.FLOAT, Entry::health,
            reference(RegistryKeys.ITEM).collect(PacketCodecs.toList()), Entry::drops, reference(RegistryKeys.BIOME).collect(PacketCodecs.toList()), Entry::biomes, Entry::new));

    private static <T> PacketCodec<RegistryByteBuf, String> reference(RegistryKey<Registry<T>> key) {
        return PacketCodec.of((id, buf) -> {
            Registry<T> registry = buf.getRegistryManager().get(key);
            buf.writeVarInt(registry.getRawId(registry.get(Identifier.of(id))));
        }, buf -> {
            Registry<T> registry = buf.getRegistryManager().get(key);
            Identifier id = registry.getId(registry.get(buf.readVarInt()));
            return id == null ? "" : id.toString(); // algo que ya no existe
        });
    }

    public static final AttachmentType<Map<String, Entry>> DATA = AttachmentRegistry.<Map<String, Entry>>builder()
            .persistent(CODEC).copyOnDeath().initializer(Map::of)
            .syncWith(PACKET_CODEC, AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(id("bestiary"));

    public static Map<String, Entry> entries(PlayerEntity player) {
        return player.getAttachedOrElse(DATA, Map.of());
    }

    private static List<String> addAll(List<String> list, List<String> extra, int max) {
        List<String> out = new ArrayList<>(list);
        for (String s : extra) if (!out.contains(s) && out.size() < max) out.add(s);
        return List.copyOf(out);
    }

    /** Anota una muerte (con el botín que soltó y el bioma donde estaba). */
    public static void record(ServerPlayerEntity player, LivingEntity killed, List<ItemStack> drops) {
        String id = Registries.ENTITY_TYPE.getId(killed.getType()).toString();
        String biome = killed.getWorld().getBiome(killed.getBlockPos()).getKey().map(k -> k.getValue().toString()).orElse("");
        List<String> dropIds = drops.stream().filter(s -> !s.isEmpty()).map(s -> Registries.ITEM.getId(s.getItem()).toString()).distinct().toList();
        Map<String, Entry> map = new HashMap<>(entries(player));
        Entry old = map.get(id);
        if (old == null) player.sendMessage(Text.translatable("message.mimod.bestiary_new", killed.getType().getName()).formatted(Formatting.AQUA), true);
        map.put(id, new Entry(old == null ? 1 : old.kills() + 1, killed.getMaxHealth(),
                addAll(old == null ? List.of() : old.drops(), dropIds, MAX_DROPS),
                addAll(old == null ? List.of() : old.biomes(), biome.isEmpty() ? List.of() : List.of(biome), MAX_BIOMES)));
        player.setAttached(DATA, Map.copyOf(map));
    }

    /** El libro: clic derecho abre la pantalla (la registra el cliente). */
    public static class JournalItem extends Item {
        public static Runnable openScreen = () -> {};

        public JournalItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            if (world.isClient) openScreen.run();
            return TypedActionResult.success(player.getStackInHand(hand), world.isClient);
        }
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(source.getAttacker() instanceof ServerPlayerEntity player) || entity instanceof PlayerEntity) return;
            List<ItemStack> drops = entity.getWorld().getEntitiesByClass(ItemEntity.class, entity.getBoundingBox().expand(1.5), e -> e.age == 0)
                    .stream().map(ItemEntity::getStack).toList();
            record(player, entity, drops);
        });
    }
}
