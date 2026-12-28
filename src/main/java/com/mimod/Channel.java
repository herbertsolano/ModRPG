package com.mimod;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Mensaje de red del mod: se declara en una línea con su nombre, cómo se escribe su contenido y, si va al servidor, qué hace allí. */
public final class Channel<T> {
    public record Packet<T>(Channel<T> channel, T value) implements CustomPayload {
        @Override public Id<Packet<T>> getId() { return channel.id; }
    }

    private static final PacketCodec<ByteBuf, Void> NOTHING = PacketCodec.of((value, buf) -> {}, buf -> null);
    /** Envío hacia el servidor: lo pone el cliente al arrancar. */
    public static Consumer<CustomPayload> uplink = packet -> {};

    public final CustomPayload.Id<Packet<T>> id;
    private final PacketCodec<RegistryByteBuf, Packet<T>> codec;

    private Channel(String name, PacketCodec<? super RegistryByteBuf, T> content) {
        id = new CustomPayload.Id<>(DragonRealmMod.id(name));
        codec = PacketCodec.of((packet, buf) -> content.encode(buf, packet.value), buf -> new Packet<>(this, content.decode(buf)));
    }

    /** Del servidor al cliente (lo que hace el cliente está en {@code DragonRealmClient.receivers}). */
    public static <T> Channel<T> toClient(String name, PacketCodec<? super RegistryByteBuf, T> content) {
        Channel<T> channel = new Channel<>(name, content);
        PayloadTypeRegistry.playS2C().register(channel.id, channel.codec);
        return channel;
    }

    /** Del cliente al servidor. */
    public static <T> Channel<T> toServer(String name, PacketCodec<? super RegistryByteBuf, T> content, BiConsumer<ServerPlayerEntity, T> action) {
        Channel<T> channel = new Channel<>(name, content);
        PayloadTypeRegistry.playC2S().register(channel.id, channel.codec);
        ServerPlayNetworking.registerGlobalReceiver(channel.id, (packet, context) -> action.accept(context.player(), packet.value));
        return channel;
    }

    /** Del cliente al servidor, sin contenido. */
    public static Channel<Void> toServer(String name, Consumer<ServerPlayerEntity> action) {
        return toServer(name, NOTHING, (player, nothing) -> action.accept(player));
    }

    /** Al jugador, si su cliente entiende el mensaje. */
    public void send(ServerPlayerEntity player, T value) {
        if (player.networkHandler != null && ServerPlayNetworking.canSend(player, id)) ServerPlayNetworking.send(player, new Packet<>(this, value));
    }

    /** Al servidor. */
    public void send(T value) {
        uplink.accept(new Packet<>(this, value));
    }

    public void send() {
        send((T) null);
    }
}
