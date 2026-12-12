package com.mimod.backpack;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** Mochila básica (27 ranuras) y excelente (54, no arde, recoge lo que no te cabe). */
public final class Backpacks {
    private Backpacks() {}

    public static final Item BACKPACK = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "backpack"),
            new BackpackItem(3, false, new Item.Settings()));
    public static final Item EXCELLENT_BACKPACK = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "excellent_backpack"),
            new BackpackItem(6, true, new Item.Settings().rarity(Rarity.EPIC).fireproof()));

    public static final ScreenHandlerType<BackpackScreenHandler> SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER,
            Identifier.of(DragonRealmMod.MOD_ID, "backpack"), new ExtendedScreenHandlerType<>(BackpackScreenHandler::new, PacketCodecs.VAR_INT.cast()));

    /**
     * Lo que no cupo en el inventario va a la primera mochila excelente que tenga sitio (menos a la que esté abierta,
     * que sobrescribiría el cambio al cerrarse). Lo llama el mixin de PlayerInventory.
     */
    public static boolean autoPickup(PlayerEntity player, ItemStack stack) {
        PlayerInventory inventory = player.getInventory();
        boolean any = false;
        for (int i = 0; i < inventory.size() && !stack.isEmpty(); i++) {
            ItemStack candidate = inventory.getStack(i);
            if (!(candidate.getItem() instanceof BackpackItem item) || !(item.autoPickup || BackpackUpgrades.has(candidate, BackpackUpgrades.Upgrade.PICKUP))) continue;
            if (player.currentScreenHandler instanceof BackpackScreenHandler open && open.backpack == candidate) continue;
            any |= BackpackItem.insertInto(candidate, stack);
        }
        return any;
    }

    public static void init() {
        BackpackUpgrades.ITEMS.size();
    }
}
