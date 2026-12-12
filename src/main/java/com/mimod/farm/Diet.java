package com.mimod.farm;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Variedad en la comida (idea de Spice of Life): se recuerdan las últimas comidas y repetir la misma alimenta menos.
 * El cliente lo muestra en la descripción y en la vista previa de la barra de hambre (idea de AppleSkin).
 */
public final class Diet {
    public static final int MEMORY = 8;
    /** Alimento según cuántas veces lo comiste entre las últimas {@link #MEMORY}. */
    private static final float[] FACTORS = {1.0F, 0.75F, 0.5F, 0.25F};

    public static final AttachmentType<List<String>> RECENT = AttachmentRegistry.<List<String>>builder()
            .persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath().buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "recent_food"));

    public record SyncPayload(List<String> foods) implements CustomPayload {
        public static final Id<SyncPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "recent_food"));
        public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC =
                PacketCodecs.STRING.collect(PacketCodecs.toList()).<RegistryByteBuf>cast().xmap(SyncPayload::new, SyncPayload::foods);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Copia en el cliente (la rellena el paquete). */
    public static List<String> clientRecent = List.of();
    /** Con una bolsa de un solo tipo, repetir castiga menos. */
    private static final float[] BAG_FACTORS = {1.0F, 0.9F, 0.8F, 0.65F};
    /** Tipos distintos en la bolsa de la que se está comiendo (0 = no es de una bolsa); con 2 o más no hay castigo. */
    public static int bagKinds;
    /** Evita volver a escalar la comida al reenviar la llamada. */
    public static boolean busy;

    private Diet() {}

    public static void init() {
        FoodBagItem.init();
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> sync(handler.player)));
    }

    public static float factor(List<String> recent, Item item) {
        int times = Collections.frequency(recent, Registries.ITEM.getId(item).toString());
        return FACTORS[Math.min(times, FACTORS.length - 1)];
    }

    public static float bagFactor(List<String> recent, Item item) {
        int times = Collections.frequency(recent, Registries.ITEM.getId(item).toString());
        return BAG_FACTORS[Math.min(times, BAG_FACTORS.length - 1)];
    }

    public static FoodComponent scaled(FoodComponent food, float factor) {
        if (factor >= 1) return food;
        return new FoodComponent(Math.max(1, Math.round(food.nutrition() * factor)), food.saturation() * factor,
                food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects());
    }

    /** Comida que de verdad da este plato ahora mismo y lo apunta en la memoria. */
    public static FoodComponent eaten(PlayerEntity player, ItemStack stack, FoodComponent food) {
        List<String> recent = player.getAttachedOrCreate(RECENT);
        FoodComponent result = scaled(food, bagKinds >= 2 ? 1F : bagKinds == 1 ? bagFactor(recent, stack.getItem()) : factor(recent, stack.getItem()));
        List<String> next = new ArrayList<>(recent);
        next.add(Registries.ITEM.getId(stack.getItem()).toString());
        while (next.size() > MEMORY) next.remove(0);
        player.setAttached(RECENT, List.copyOf(next));
        if (player instanceof ServerPlayerEntity sp) sync(sp);
        return result;
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null || !ServerPlayNetworking.canSend(player, SyncPayload.ID)) return;
        ServerPlayNetworking.send(player, new SyncPayload(player.getAttachedOrCreate(RECENT)));
    }
}
