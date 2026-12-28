package com.mimod.machine;

import com.mimod.Register;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.screen.ScreenHandlerType;

import java.util.List;

/** Hornos factoría (y su bloque-entidad y pantalla). */
public final class Machines {
    private Machines() {}

    public static final FactoryFurnaceBlock BASIC_FACTORY = factory("basic_factory_furnace", FactoryTier.BASIC);
    public static final FactoryFurnaceBlock ADVANCED_FACTORY = factory("advanced_factory_furnace", FactoryTier.ADVANCED);
    public static final FactoryFurnaceBlock ELITE_FACTORY = factory("elite_factory_furnace", FactoryTier.ELITE);
    public static final FactoryFurnaceBlock DRACONIC_FACTORY = factory("draconic_factory_furnace", FactoryTier.DRACONIC);
    public static final List<FactoryFurnaceBlock> FACTORIES = List.of(BASIC_FACTORY, ADVANCED_FACTORY, ELITE_FACTORY, DRACONIC_FACTORY);

    public static final BlockEntityType<FactoryFurnaceBlockEntity> FACTORY_FURNACE_ENTITY = Register.entity("factory_furnace",
            FactoryFurnaceBlockEntity::new, BASIC_FACTORY, ADVANCED_FACTORY, ELITE_FACTORY, DRACONIC_FACTORY);

    public static final ScreenHandlerType<FactoryScreenHandler> FACTORY_SCREEN_HANDLER = Register.sizedWindow("factory_furnace", FactoryScreenHandler::new);

    private static FactoryFurnaceBlock factory(String name, FactoryTier tier) {
        return Register.block(name, new FactoryFurnaceBlock(tier, AbstractBlock.Settings.copy(Blocks.FURNACE)
                .strength(3.5F + tier.ordinal(), 6.0F).luminance(state -> state.get(FuelMachineBlock.LIT) ? 13 : 0)));
    }

    public static void init() {}
}
