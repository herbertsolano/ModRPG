package com.mimod.entity;

import com.mimod.world.ModSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Habilidades que aprenden las mascotas y monturas domadas al subir de nivel. Las usan solas en combate
 * (contra su objetivo o contra quien ataca a su dueño), con una espera entre una y otra.
 */
public final class PetAbilities {
    private PetAbilities() {
    }

    /** {@code share}: parte del nivel máximo a la que se aprende. */
    public enum Ability {
        CHARGE(0.2, 100), ROAR(0.6, 200), BREATH(1.0, 160);

        public final double share;
        public final int cooldown;

        Ability(double share, int cooldown) {
            this.share = share;
            this.cooldown = cooldown;
        }

        public boolean unlocked(int level, int maxLevel) {
            return level >= Math.max(2, Math.ceil(share * maxLevel));
        }

        public String key() {
            return "pet_ability.mimod." + name().toLowerCase();
        }
    }

    private static final Map<LivingEntity, Long> READY_AT = new WeakHashMap<>();

    public static List<Ability> known(int level, int maxLevel, boolean ownBreath) {
        return Arrays.stream(Ability.values()).filter(a -> a.unlocked(level, maxLevel) && !(ownBreath && a == Ability.BREATH)).toList();
    }

    /** Elige la habilidad: rugido si hay 3 o más enemigos cerca, si no aliento, si no embestida. */
    public static Ability choose(List<Ability> known, int enemiesNear) {
        if (known.contains(Ability.ROAR) && enemiesNear >= 3) return Ability.ROAR;
        if (known.contains(Ability.BREATH)) return Ability.BREATH;
        if (known.contains(Ability.CHARGE)) return Ability.CHARGE;
        return null;
    }

    private static LivingEntity foe(TameableEntity pet) {
        LivingEntity target = pet.getTarget();
        if ((target == null || !target.isAlive()) && pet.getOwner() instanceof PlayerEntity owner) target = owner.getAttacker();
        return target != null && target.isAlive() && target != pet.getOwner() && pet.squaredDistanceTo(target) < 12 * 12 ? target : null;
    }

    /** Llamar cada tick desde {@code mobTick}: usa una habilidad si toca. Devuelve la usada o null. */
    public static Ability tick(TameableEntity pet, int level, int maxLevel, boolean ownBreath) {
        if (!pet.isTamed() || pet.age % 10 != 0 || !(pet.getWorld() instanceof ServerWorld world)) return null;
        if (world.getTime() < READY_AT.getOrDefault(pet, 0L)) return null;
        LivingEntity target = foe(pet);
        if (target == null) return null;
        List<Ability> known = known(level, maxLevel, ownBreath);
        int near = world.getEntitiesByClass(LivingEntity.class, pet.getBoundingBox().expand(6), e -> e instanceof Monster && e.isAlive()).size();
        Ability ability = choose(known, near);
        if (ability == null) return null;
        perform(world, pet, ability, target, level);
        READY_AT.put(pet, world.getTime() + ability.cooldown);
        return ability;
    }

    public static void perform(ServerWorld world, TameableEntity pet, Ability ability, LivingEntity target, int level) {
        float power = 4F + level;
        switch (ability) {
            case CHARGE -> {
                Vec3d dir = target.getPos().subtract(pet.getPos()).normalize();
                pet.setVelocity(dir.x * 1.2, 0.25, dir.z * 1.2);
                pet.velocityModified = true;
                target.damage(world.getDamageSources().mobAttack(pet), power);
                target.takeKnockback(1.2, -dir.x, -dir.z);
                world.spawnParticles(ParticleTypes.CLOUD, pet.getX(), pet.getY() + 0.3, pet.getZ(), 10, 0.4, 0.1, 0.4, 0.05);
                world.playSound(null, pet.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ATTACK, SoundCategory.NEUTRAL, 1F, 1.2F);
            }
            case ROAR -> {
                for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, pet.getBoundingBox().expand(6), e -> e instanceof Monster && e.isAlive())) {
                    Vec3d away = e.getPos().subtract(pet.getPos()).normalize();
                    e.takeKnockback(1.5, -away.x, -away.z);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                }
                world.spawnParticles(ParticleTypes.SONIC_BOOM, pet.getX(), pet.getBodyY(0.6), pet.getZ(), 1, 0, 0, 0, 0);
                ModSounds.roar(pet, 1.2F);
            }
            case BREATH -> {
                Vec3d mouth = pet.getEyePos();
                ModSounds.breath(pet, BigCreatures.Breath.FIRE, 1F);
                BigCreatures.breathe(world, pet, mouth, target.getEyePos().subtract(mouth), 7, power, BigCreatures.Breath.FIRE);
            }
        }
    }

    /** Aviso al dueño cuando aprende una habilidad nueva al subir de nivel. */
    public static void announceNew(TameableEntity pet, int before, int after, int maxLevel, boolean ownBreath) {
        if (!(pet.getOwner() instanceof PlayerEntity owner)) return;
        for (Ability a : Ability.values()) {
            if (ownBreath && a == Ability.BREATH) continue;
            if (!a.unlocked(before, maxLevel) && a.unlocked(after, maxLevel))
                owner.sendMessage(Text.translatable("pet_ability.mimod.learned", pet.getDisplayName(), Text.translatable(a.key()))
                        .formatted(Formatting.AQUA), false);
        }
    }
}
