package com.mimod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.World;

/** Espíritus que atraviesan paredes. Espectro del Eco (Abismo de Sculk): su toque debilita. Ánima del Pozo (minas abandonadas): ciega. */
public class WraithEntity extends VexEntity {
    public WraithEntity(EntityType<? extends VexEntity> type, World world) {
        super(type, world);
        experiencePoints = echo() ? 8 : 6;
    }

    private boolean echo() {
        return getType() == ModEntities.ECHO_WRAITH;
    }

    public static DefaultAttributeContainer.Builder createAttributes(double health, double damage) {
        return createVexAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage);
    }

    /** Sin la espada de los vex. */
    @Override
    protected void initEquipment(Random random, LocalDifficulty localDifficulty) {}

    @Override
    public boolean tryAttack(Entity target) {
        return Brawler.curse(super.tryAttack(target), this, target, echo() ? StatusEffects.WEAKNESS : StatusEffects.BLINDNESS, echo() ? 100 : 60, 0);
    }
}
