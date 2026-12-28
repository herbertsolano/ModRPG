package com.mimod.village;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

/** Lo que el jugador le pide a una persona desde su menú. */
public record Order(int entity, String action) {
    public static final PacketCodec<ByteBuf, Order> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, Order::entity, PacketCodecs.STRING, Order::action, Order::new);
}
