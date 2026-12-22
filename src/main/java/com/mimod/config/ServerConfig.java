package com.mimod.config;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Opciones del servidor (idea de Framework): se guardan en config/mimod-server.properties, se mandan a cada jugador al entrar
 * y cada vez que un operador las cambia desde la pantalla de opciones.
 */
public final class ServerConfig {
    /** Opción entera; las de sí/no usan 0..1. */
    public enum Option {
        GOBLINS("goblins", 1, 0, 1, 1), WORLD_EVENTS("worldEvents", 1, 0, 1, 1), MOB_LEVELS("mobLevels", 1, 0, 1, 1),
        DRAWER_STACKS("drawerStacks", 32, 8, 128, 8), GUARDS("guards", 1, 0, 1, 1), HAND_LIGHT("handLight", 1, 0, 1, 1),
        /** Tope de corazones que dan las armas guardadas en el inventario (0 = no dan). */
        CARRIED_HEARTS("carriedHearts", 10, 0, 40, 5), ARMOR_REQUIREMENTS("armorRequirements", 1, 0, 1, 1),
        /** Días que dura cada estación (0 = sin estaciones). */
        SEASON_DAYS("seasonDays", 10, 0, 60, 5);

        public final String key;
        public final int def, min, max, step;

        Option(String key, int def, int min, int max, int step) {
            this.key = key;
            this.def = def;
            this.min = min;
            this.max = max;
            this.step = step;
        }

        public boolean toggle() {
            return min == 0 && max == 1;
        }

        /** Siguiente valor al pulsar el botón (vuelve al mínimo al pasarse). */
        public int next(int value) {
            return value + step > max ? min : value + step;
        }
    }

    private static final int[] VALUES = new int[Option.values().length];

    static {
        reset();
    }

    private ServerConfig() {}

    public static void reset() {
        for (Option o : Option.values()) VALUES[o.ordinal()] = o.def;
    }

    public static int get(Option option) {
        return VALUES[option.ordinal()];
    }

    public static boolean on(Option option) {
        return get(option) != 0;
    }

    /** Cambia una opción (acotada), la guarda y la manda a todos. */
    public static void set(MinecraftServer server, Option option, int value) {
        VALUES[option.ordinal()] = Math.clamp(value, option.min, option.max);
        save();
        if (server != null) server.getPlayerManager().getPlayerList().forEach(ServerConfig::sync);
    }

    /** Valores que recibe el cliente (en un servidor dedicado, el cliente los copia aquí). */
    public static void apply(List<Integer> values) {
        for (int i = 0; i < Math.min(values.size(), VALUES.length); i++) VALUES[i] = values.get(i);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve(DragonRealmMod.MOD_ID + "-server.properties");
    }

    public static void load() {
        reset();
        Properties p = new Properties();
        if (Files.exists(file())) {
            try (Reader in = Files.newBufferedReader(file())) {
                p.load(in);
            } catch (IOException e) {
                DragonRealmMod.LOGGER.warn("No se pudo leer la configuración del servidor", e);
            }
        }
        for (Option o : Option.values()) {
            try {
                VALUES[o.ordinal()] = Math.clamp(Integer.parseInt(p.getProperty(o.key, String.valueOf(o.def)).trim()), o.min, o.max);
            } catch (NumberFormatException e) {
                VALUES[o.ordinal()] = o.def;
            }
        }
        save();
    }

    public static void save() {
        Properties p = new Properties();
        for (Option o : Option.values()) p.setProperty(o.key, String.valueOf(get(o)));
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, "Dragon Realm: goblins, eventos del mundo, niveles de monstruos (1 = si, 0 = no) y montones por cajon");
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudo guardar la configuración del servidor", e);
        }
    }

    public record SyncPayload(List<Integer> values) implements CustomPayload {
        public static final Id<SyncPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "config_sync"));
        public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC =
                PacketCodecs.VAR_INT.collect(PacketCodecs.toList()).<RegistryByteBuf>cast().xmap(SyncPayload::new, SyncPayload::values);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SetPayload(int option, int value) implements CustomPayload {
        public static final Id<SetPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "config_set"));
        public static final PacketCodec<RegistryByteBuf, SetPayload> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, SetPayload::option,
                PacketCodecs.VAR_INT, SetPayload::value, SetPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static List<Integer> values() {
        List<Integer> list = new ArrayList<>();
        for (int v : VALUES) list.add(v);
        return list;
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null || !ServerPlayNetworking.canSend(player, SyncPayload.ID)) return;
        ServerPlayNetworking.send(player, new SyncPayload(values()));
    }

    /** Solo los operadores (nivel 2) cambian las opciones del servidor. */
    public static boolean change(ServerPlayerEntity player, int option, int value) {
        if (!player.hasPermissionLevel(2) || option < 0 || option >= Option.values().length) return false;
        set(player.getServer(), Option.values()[option], value);
        return true;
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SetPayload.ID, SetPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetPayload.ID, (payload, context) -> change(context.player(), payload.option(), payload.value()));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> load());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> sync(handler.player)));
    }
}
