package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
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

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SILVERFISH_DEATH;
    }
}
