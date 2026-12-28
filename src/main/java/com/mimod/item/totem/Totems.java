package com.mimod.item.totem;

import com.mimod.Channel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.mimod.DragonRealmMod.id;

/** Registro de los tótems: los que salvan de morir (en la mano) y los pasivos (en el inventario). */
public final class Totems {
    private Totems() {}

    public static final Item CORE = register("totem_core", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));

    public static final List<DeathTotemItem> DEATH = new ArrayList<>();
    public static final DeathTotemItem FLAME = death("flame_totem", DeathTotemItem.Kind.FLAME);
    public static final DeathTotemItem VOID = death("void_totem", DeathTotemItem.Kind.VOID);
    public static final DeathTotemItem STORM = death("storm_totem", DeathTotemItem.Kind.STORM);
    public static final DeathTotemItem LIFE = death("life_totem", DeathTotemItem.Kind.LIFE);
    public static final DeathTotemItem ECHO = death("echo_totem", DeathTotemItem.Kind.ECHO);

    public static final List<PassiveTotemItem> PASSIVE = new ArrayList<>();
    public static final PassiveTotemItem HASTE = passive("haste_totem", "haste", List.of(StatusEffects.HASTE));
    public static final PassiveTotemItem WIND = passive("wind_totem", "wind", List.of(StatusEffects.SPEED));
    public static final PassiveTotemItem SEA = passive("sea_totem", "sea", List.of(StatusEffects.WATER_BREATHING, StatusEffects.DOLPHINS_GRACE));
    public static final PassiveTotemItem NIGHT = passive("night_totem", "night", List.of(StatusEffects.NIGHT_VISION));

    /** Muestra el tótem usado flotando en la pantalla del jugador (como el de inmortalidad). */
    public static final Channel<ItemStack> FLOATING = Channel.toClient("totem_used", ItemStack.PACKET_CODEC);

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    private static DeathTotemItem death(String name, DeathTotemItem.Kind kind) {
        DeathTotemItem item = register(name, new DeathTotemItem(kind, new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
        DEATH.add(item);
        return item;
    }

    private static PassiveTotemItem passive(String name, String key, List<RegistryEntry<StatusEffect>> effects) {
        PassiveTotemItem item = register(name, new PassiveTotemItem(key, effects, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
        PASSIVE.add(item);
        return item;
    }

    static void showFloating(ServerPlayerEntity player, ItemStack stack) {
        FLOATING.send(player, stack);
    }

    /** Efectos de los tótems pasivos del inventario (cada tipo cuenta una vez). */
    public static void applyPassive(PlayerEntity player) {
        Set<PassiveTotemItem> found = new HashSet<>();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).getItem() instanceof PassiveTotemItem totem && found.add(totem)) totem.apply(player);
        }
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!player.isSpectator()) applyPassive(player);
            }
        });
    }
}
