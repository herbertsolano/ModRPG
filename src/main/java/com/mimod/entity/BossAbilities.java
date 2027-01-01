package com.mimod.entity;

import com.mimod.world.ModParticles;
import com.mimod.world.Waves;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Habilidades compartidas por los jefes y criaturas del mod. */
public final class BossAbilities {
    private BossAbilities() {}

    /** Jugadores vivos en supervivencia/aventura dentro de {@code radius} bloques. */
    public static List<PlayerEntity> playersAround(MobEntity mob, ServerWorld world, double radius) {
        return world.getEntitiesByClass(PlayerEntity.class, mob.getBoundingBox().expand(radius),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
    }

    /** Golpe en área: daño, empuje (y un poco hacia arriba) y lentitud. */
    public static void shockwave(MobEntity mob, ServerWorld world, double radius, float damage, double knockback, double lift) {
        world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.5F, 0.6F);
        world.spawnParticles(ParticleTypes.EXPLOSION, mob.getX(), mob.getY() + 0.5, mob.getZ(), 4, radius / 2, 0.5, radius / 2, 0.0);
        ModParticles.shockwave(world, mob.getPos(), radius, 0xE8D8C0);
        for (PlayerEntity player : playersAround(mob, world, radius)) {
            player.damage(mob.getDamageSources().mobAttack(mob), damage);
            player.takeKnockback(knockback, mob.getX() - player.getX(), mob.getZ() - player.getZ());
            player.addVelocity(0, lift, 0);
            player.velocityModified = true;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), mob);
        }
    }

    /** Invoca {@code count} dragones del vacío alrededor del jefe, apuntando a su objetivo. */
    public static void summonWyverns(MobEntity mob, ServerWorld world, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            Waves.call(world, mob, ModEntities.VOID_WYVERN, Math.cos(angle) * 4, 8, Math.sin(angle) * 4);
        }
        world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 2.0F, 1.0F);
    }

    /** Dispara una bola de fuego de dragón desde {@code from} hacia el centro de {@code target}. */
    public static void dragonFireball(ServerWorld world, LivingEntity shooter, Vec3d from, LivingEntity target) {
        Vec3d dir = target.getPos().add(0, target.getHeight() * 0.5, 0).subtract(from).normalize();
        DragonFireballEntity fireball = new DragonFireballEntity(world, shooter, dir);
        fireball.setPosition(from.add(dir.multiply(1.5)));
        world.spawnEntity(fireball);
        world.playSound(null, shooter.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, SoundCategory.HOSTILE, 1.2F, 1.2F);
    }

    /** Desaparece y golpea a {@code target} por la espalda, con Marchitamiento II durante {@code wither} ticks. */
    public static void stepBehind(MobEntity mob, ServerWorld world, LivingEntity target, ParticleEffect particle, double distance, float damage, int wither) {
        Vec3d behind = target.getPos().subtract(target.getRotationVector().multiply(distance));
        world.spawnParticles(particle, mob.getX(), mob.getBodyY(0.5), mob.getZ(), 60, 0.8, 1.5, 0.8, 0.2);
        mob.requestTeleport(behind.x, target.getY(), behind.z);
        target.damage(mob.getDamageSources().mobAttack(mob), damage);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, wither, 1), mob);
    }
}
