package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Hechicero del Vacío — segundo jefe del Dragon Realm.
 *
 * Conserva los hechizos del evocador (colmillos y vex) y añade:
 *  - Bola de fuego de dragón: deja una nube de aliento de dragón donde impacta.
 *  - Parpadeo: se teletransporta al recibir daño (a veces) y periódicamente.
 *  - Levitación: lanza por los aires a los jugadores cercanos.
 */
public class VoidSorcererEntity extends EvokerEntity implements Boss {
    private int fireballCooldown = 60;
    private int blinkCooldown = 200;
    private int levitationCooldown = 160;

    public VoidSorcererEntity(EntityType<? extends EvokerEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 150;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return EvokerEntity.createEvokerAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 200.0)
                .add(EntityAttributes.GENERIC_ARMOR, 6.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.55)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6)
                .add(EntityAttributes.GENERIC_SCALE, 1.4);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;

        if (fireballCooldown > 0) fireballCooldown--;
        if (blinkCooldown > 0) blinkCooldown--;
        if (levitationCooldown > 0) levitationCooldown--;

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;

        boolean lowHealth = getHealth() < getMaxHealth() / 2;
        double dist = squaredDistanceTo(target);

        if (fireballCooldown == 0 && dist < 32 * 32 && canSee(target)) {
            BossAbilities.dragonFireball(world, this, getEyePos(), target);
            fireballCooldown = lowHealth ? 40 : 80;
        }
        if (levitationCooldown == 0 && dist < 100.0) {
            levitate(world);
            levitationCooldown = 300;
        }
        if (blinkCooldown == 0) {
            blink();
            blinkCooldown = lowHealth ? 100 : 200;
        }
    }

    private void levitate(ServerWorld world) {
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_SHULKER_SHOOT, SoundCategory.HOSTILE, 1.5F, 0.6F);
        world.spawnParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 40, 4.0, 1.0, 4.0, 0.05);
        for (PlayerEntity player : BossAbilities.playersAround(this, world, 10.0)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 50, 2), this);
        }
    }

    /** Teletransporte aleatorio a un sitio con suelo dentro de 12 bloques. */
    private boolean blink() {
        for (int attempt = 0; attempt < 16; attempt++) {
            double x = getX() + (random.nextDouble() - 0.5) * 24.0;
            double y = getY() + random.nextInt(9) - 4;
            double z = getZ() + (random.nextDouble() - 0.5) * 24.0;
            if (teleport(x, y, z, true)) {
                getWorld().playSound(null, prevX, prevY, prevZ, SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                        SoundCategory.HOSTILE, 1.0F, 0.8F);
                playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0F, 0.8F);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient && isAlive() && random.nextFloat() < 0.3F) blink();
        return hurt;
    }

    /** Jefe menor: sin barra. */
    @Override public BossBarSupport bossBar() { return null; }
}
