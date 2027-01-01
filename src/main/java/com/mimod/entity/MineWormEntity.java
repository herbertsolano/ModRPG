package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.world.World;

/** Gusano de mina: vive bajo tierra en todas las dimensiones; su aspecto (y su botín) depende de la dimensión. */
public class MineWormEntity extends DimensionalMonster {
    public MineWormEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 3;
    }

    @Override
    protected void initGoals() {
        fight(1.0, false);
    }
}
