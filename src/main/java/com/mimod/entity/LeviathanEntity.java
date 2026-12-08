package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Leviatán: jefe del Abismo Marino (guardián gigante, escala 3). Cada pocos segundos crea un remolino que arrastra
 * a los jugadores cercanos hacia él y les da fatiga; en la segunda fase invoca guardianes del vacío y ahogados.
 */
public class LeviathanEntity extends GuardianEntity {
    public static final double WHIRLPOOL_RADIUS = 16;
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.leviathan", Formatting.DARK_AQUA, BossBar.Color.BLUE);
    private int whirlpoolCooldown = 80;

    public LeviathanEntity(EntityType<? extends GuardianEntity> type, World world) {
        super(type, world);
        experiencePoints = 300;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return GuardianEntity.createGuardianAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 900)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 14).add(EntityAttributes.GENERIC_ARMOR, 12)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_SCALE, 3.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (bossBar.tick(this)) {
            BossBarSupport.summon(world, this, ModEntities.VOID_GUARDIAN, 2);
            BossBarSupport.summon(world, this, net.minecraft.entity.EntityType.DROWNED, 3);
        }
        if (--whirlpoolCooldown <= 0 && getTarget() != null) {
            whirlpool(world);
            whirlpoolCooldown = BossBarSupport.phaseTwo(this) ? 80 : 140;
        }
    }

    /** Remolino: arrastra hacia el leviatán a los jugadores cercanos y les da fatiga de minería. Devuelve cuántos atrapó. */
    public int whirlpool(ServerWorld world) {
        int caught = 0;
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(WHIRLPOOL_RADIUS),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            Vec3d pull = getPos().subtract(player.getPos()).normalize().multiply(0.9);
            player.addVelocity(pull.x, pull.y * 0.5, pull.z);
            player.velocityModified = true;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 200, 1), this);
            caught++;
        }
        world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + 1, getZ(), 80, 4, 2, 4, 0.2);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 2F, 0.6F);
        return caught;
    }

    @Override
    public boolean tryAttack(net.minecraft.entity.Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1), this);
        return hit;
    }

    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
}
