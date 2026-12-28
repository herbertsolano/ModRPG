package com.mimod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Criatura cuerpo a cuerpo del Abismo de Sculk (acechador, bruto, ácaro): al golpear puede aplicar
 * un efecto y lanzar al objetivo hacia arriba. Usa los sonidos del Warden con otro tono.
 */
public class SculkMonsterEntity extends Brawler {
    private final @Nullable RegistryEntry<StatusEffect> hitEffect;
    private final int hitTicks;
    private final float pitch;
    private final double launch;

    public SculkMonsterEntity(EntityType<? extends HostileEntity> type, World world,
                              @Nullable RegistryEntry<StatusEffect> hitEffect, int hitTicks, float pitch, double launch) {
        super(type, world);
        this.hitEffect = hitEffect;
        this.hitTicks = hitTicks;
        this.pitch = pitch;
        this.launch = launch;
        this.experiencePoints = 8;
    }

    @Override
    protected void initGoals() {
        fight(1.15, false);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) {
            if (hitEffect != null) living.addStatusEffect(new StatusEffectInstance(hitEffect, hitTicks, 0), this);
            if (launch > 0) {
                living.addVelocity(0, launch, 0);
                living.velocityModified = true;
            }
        }
        return hit;
    }

    @Override
    public float getSoundPitch() {
        return pitch + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_WARDEN_TENDRIL_CLICKS;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_WARDEN_DEATH;
    }
}
