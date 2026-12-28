package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Cíclope: gigante de un ojo que vive en todas las dimensiones (textura y botín por dimensión).
 * Golpea con su garrote y, cada cierto tiempo, pisotea el suelo dañando y lanzando por los aires
 * a todo lo que tenga cerca.
 */
public class CyclopsEntity extends DimensionalMonster {
    public static final int STOMP_COOLDOWN = 160;
    public static final double STOMP_RADIUS = 4.5;
    protected int stompCooldown = 60;

    public CyclopsEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 30;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return Brawler.attributes(80, 10, 6, 0.25, 0.8, 32).add(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 1.5).add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    @Override
    protected void initGoals() {
        fight(1.0, true);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (stompCooldown > 0) stompCooldown--;
        LivingEntity target = getTarget();
        if (stompCooldown == 0 && target != null && isOnGround() && squaredDistanceTo(target) < STOMP_RADIUS * STOMP_RADIUS) {
            stomp();
        }
    }

    /** Pisotón: daño y empuje hacia arriba a todo lo que esté cerca (menos a otros cíclopes). */
    public void stomp() {
        if (!(getWorld() instanceof ServerWorld world)) return;
        stompCooldown = STOMP_COOLDOWN;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(STOMP_RADIUS, 1.5, STOMP_RADIUS),
                e -> e != this && !(e instanceof CyclopsEntity) && e.isAlive())) {
            if (e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) continue;
            e.damage(getDamageSources().mobAttack(this), 6.0F);
            double dx = e.getX() - getX(), dz = e.getZ() - getZ(), len = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
            e.addVelocity(dx / len * 0.6, 0.6, dz / len * 0.6);
            e.velocityModified = true;
        }
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, getSteppingBlockState()), getX(), getY() + 0.1, getZ(),
                60, STOMP_RADIUS / 2, 0.1, STOMP_RADIUS / 2, 0.15);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_RAVAGER_STUNNED, SoundCategory.HOSTILE, 1.5F, 0.6F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_RAVAGER_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.7F;
    }
}
