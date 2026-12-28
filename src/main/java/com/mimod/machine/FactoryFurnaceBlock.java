package com.mimod.machine;

/** Horno factoría: funde varios objetos a la vez con el mismo combustible. */
public class FactoryFurnaceBlock extends FuelMachineBlock {
    public final FactoryTier tier;

    public FactoryFurnaceBlock(FactoryTier tier, Settings settings) {
        super(settings, FactoryFurnaceBlockEntity::new);
        this.tier = tier;
    }
}
