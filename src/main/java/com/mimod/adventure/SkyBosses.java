package com.mimod.adventure;

import com.mimod.entity.ModEntities;
import com.mimod.nether.NetherMobs;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Jefes de los biomas del cielo (salen del altar de la pagoda de cerezo y de la fortaleza de hielo):
 * Guardián de los Cerezos — tormenta de pétalos que hiere, levanta y lo cura; Reina de Escarcha — nova helada que congela y ralentiza.
 * Bajo la mitad de vida atacan el doble de seguido.
 */
public final class SkyBosses {
    private SkyBosses() {}

    public static final EntityType<SkyBoss> CHERRY_GUARDIAN = ModEntities.register("cherry_guardian",
            EntityType.Builder.create(SkyBoss::new, SpawnGroup.MONSTER).dimensions(1.0F, 2.6F).maxTrackingRange(10), 0xF4B6C8, 0x5A3A2A);
    public static final EntityType<SkyBoss> FROST_QUEEN = ModEntities.register("frost_queen",
            EntityType.Builder.create(SkyBoss::new, SpawnGroup.MONSTER).dimensions(0.8F, 2.4F).maxTrackingRange(10), 0xD8F0FF, 0x3A6AB0);
    public static final List<EntityType<SkyBoss>> ALL = List.of(CHERRY_GUARDIAN, FROST_QUEEN);

    /** Cada cuánto lanza su ataque de área (ticks); la mitad bajo la mitad de vida. */
    public static final int BLAST_EVERY = 120;
    public static final double BLAST_RADIUS = 7;

    public static class SkyBoss extends NetherMobs.Brawler {
        private int blast = BLAST_EVERY;

        public SkyBoss(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 120;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (getWorld() instanceof ServerWorld world && getTarget() != null && --blast <= 0) {
                blast(world);
                blast = getHealth() < getMaxHealth() / 2 ? BLAST_EVERY / 2 : BLAST_EVERY;
            }
        }

        /** Ataque de área contra los jugadores cercanos. Devuelve a cuántos alcanzó. */
        public int blast(ServerWorld world) {
            var players = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(BLAST_RADIUS), p -> !p.isSpectator() && !p.isCreative());
            boolean cherry = getType() == CHERRY_GUARDIAN;
            for (PlayerEntity p : players) {
                p.damage(getDamageSources().mobAttack(this), cherry ? 5F : 6F);
                if (cherry) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 30, 1), this);
                } else {
                    p.setFrozenTicks(p.getMinFreezeDamageTicks() + 140);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2), this);
                }
            }
            if (cherry) heal(4F * players.size());
            world.spawnParticles(cherry ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.SNOWFLAKE, getX(), getBodyY(0.5), getZ(), 80, 3.5, 1.5, 3.5, 0.05);
            playSound(cherry ? SoundEvents.BLOCK_CHERRY_LEAVES_BREAK : SoundEvents.BLOCK_GLASS_BREAK, 2F, 0.7F);
            return players.size();
        }

        /** La reina no se congela en la nieve polvo. */
        @Override
        public boolean canFreeze() {
            return getType() != FROST_QUEEN && super.canFreeze();
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override protected SoundEvent getHurtSound(DamageSource source) {
            return getType() == CHERRY_GUARDIAN ? SoundEvents.BLOCK_CHERRY_WOOD_HIT : SoundEvents.BLOCK_GLASS_HIT;
        }
        @Override protected SoundEvent getDeathSound() {
            return getType() == CHERRY_GUARDIAN ? SoundEvents.BLOCK_CHERRY_WOOD_BREAK : SoundEvents.BLOCK_GLASS_BREAK;
        }
    }

    private static DefaultAttributeContainer.Builder attributes(double health, double damage, double armor, double speed) {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage).add(EntityAttributes.GENERIC_ARMOR, armor)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.9)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(CHERRY_GUARDIAN, attributes(450, 11, 10, 0.26));
        FabricDefaultAttributeRegistry.register(FROST_QUEEN, attributes(510, 12, 8, 0.28));
    }
}
