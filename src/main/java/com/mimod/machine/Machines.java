package com.mimod.machine;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

import java.util.List;

/** Hornos factoría (y su bloque-entidad y pantalla). */
public final class Machines {
    private Machines() {}

    public static final FactoryFurnaceBlock BASIC_FACTORY = factory("basic_factory_furnace", FactoryTier.BASIC);
    public static final FactoryFurnaceBlock ADVANCED_FACTORY = factory("advanced_factory_furnace", FactoryTier.ADVANCED);
    public static final FactoryFurnaceBlock ELITE_FACTORY = factory("elite_factory_furnace", FactoryTier.ELITE);
    public static final FactoryFurnaceBlock DRACONIC_FACTORY = factory("draconic_factory_furnace", FactoryTier.DRACONIC);
    public static final List<FactoryFurnaceBlock> FACTORIES = List.of(BASIC_FACTORY, ADVANCED_FACTORY, ELITE_FACTORY, DRACONIC_FACTORY);

    public static final BlockEntityType<FactoryFurnaceBlockEntity> FACTORY_FURNACE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "factory_furnace"),
            BlockEntityType.Builder.create(FactoryFurnaceBlockEntity::new, BASIC_FACTORY, ADVANCED_FACTORY, ELITE_FACTORY, DRACONIC_FACTORY).build());

    public static final ScreenHandlerType<FactoryScreenHandler> FACTORY_SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER,
            Identifier.of(DragonRealmMod.MOD_ID, "factory_furnace"), new ExtendedScreenHandlerType<>(FactoryScreenHandler::new, PacketCodecs.VAR_INT.cast()));

    private static FactoryFurnaceBlock factory(String name, FactoryTier tier) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        FactoryFurnaceBlock block = Registry.register(Registries.BLOCK, id, new FactoryFurnaceBlock(tier,
                AbstractBlock.Settings.copy(Blocks.FURNACE).strength(3.5F + tier.ordinal(), 6.0F)
                        .luminance(state -> state.get(FactoryFurnaceBlock.LIT) ? 13 : 0)));
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void init() {}
}
