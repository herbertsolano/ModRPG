package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.artifact.ArtifactItem;
import com.mimod.dusk.DuskGear;
import com.mimod.entity.ElementalDragons;
import com.mimod.entity.ModEntities;
import com.mimod.entity.SummonItem;
import com.mimod.farm.Farming;
import com.mimod.gem.Gems;
import com.mimod.item.totem.DeathTotemItem;
import com.mimod.item.totem.PassiveTotemItem;
import com.mimod.magic.Magic;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.mimod.DragonRealmMod.id;

/** Pestañas del modo creativo: cada objeto del mod sale, por orden de registro, en la primera que lo admite. */
public enum CreativeTab {
    CREATURES(() -> ModEntities.ABYSSAL_EGG, item -> item instanceof SpawnEggItem || item instanceof SummonItem
            || block(item) instanceof ElementalDragons.EggBlock),
    ARMOR(() -> ModItems.VOID_ARMOR.get(1), item -> item instanceof ArmorItem || item instanceof ArtifactItem),
    MAGIC(() -> Magic.CRYSTAL_STAFF, item -> item instanceof Magic.StaffItem || item instanceof Magic.SpellBookItem || item instanceof DuskGear.ChargedItem
            || item instanceof DeathTotemItem || item instanceof PassiveTotemItem || Gems.type(item) != null),
    WEAPONS(() -> ModItems.VOID_SWORD, item -> item.getComponents().contains(DataComponentTypes.MAX_DAMAGE)),
    FOOD(() -> Farming.Crop.TOMATO.produce, item -> item.getComponents().contains(DataComponentTypes.FOOD) || item instanceof BottledItem
            || item instanceof AliasedBlockItem),
    BLOCKS(() -> ModBlocks.VOID_STONE_BRICKS, item -> item instanceof BlockItem),
    OBJECTS(() -> ModItems.DRAGON_HEART, item -> true);

    private final Supplier<ItemConvertible> icon;
    private final Predicate<Item> accepts;

    CreativeTab(Supplier<ItemConvertible> icon, Predicate<Item> accepts) {
        this.icon = icon;
        this.accepts = accepts;
    }

    private static Block block(Item item) {
        return item instanceof BlockItem holder ? holder.getBlock() : null;
    }

    public static CreativeTab of(Item item) {
        return Arrays.stream(values()).filter(tab -> tab.accepts.test(item)).findFirst().orElseThrow();
    }

    public List<Item> items() {
        return Registries.ITEM.stream().filter(item -> Registries.ITEM.getId(item).getNamespace().equals(DragonRealmMod.MOD_ID) && of(item) == this).toList();
    }

    public static void init() {
        for (CreativeTab tab : values()) {
            String name = "dragon_realm_" + tab.name().toLowerCase(Locale.ROOT);
            Registry.register(Registries.ITEM_GROUP, id(name), FabricItemGroup.builder().icon(() -> new ItemStack(tab.icon.get()))
                    .displayName(Text.translatable("itemGroup.mimod." + name)).entries((context, entries) -> tab.items().forEach(entries::add)).build());
        }
    }
}
