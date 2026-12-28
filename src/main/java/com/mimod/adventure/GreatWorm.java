package com.mimod.adventure;

import com.mimod.entity.Boss;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.Brawler;
import com.mimod.entity.ModEntities;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/** Gusano colosal: sub-jefe que sale en el evento «Temblores» (world/DimensionEvents) o con su huevo.
 *  Se entierra (invisible e invulnerable) y sale bajo su objetivo lanzándolo por los aires, escupe ácido
 *  y en la segunda fase llama a gusanos de mina. */
public final class GreatWorm {
    private GreatWorm() {}

    public static final EntityType<GreatWormEntity> GREAT_WORM = ModEntities.register("great_worm",
            EntityType.Builder.create(GreatWormEntity::new, SpawnGroup.MONSTER).dimensions(2.0F, 1.6F).eyeHeight(1.0F).maxTrackingRange(10),
            0x96684F, 0x46201A);

    public static void init() {
        FabricDefaultAttributeRegistry.register(GREAT_WORM, Brawler.attributes(260, 12, 8, 0.28, 1, 40));
    }

    public static class GreatWormEntity extends Brawler implements Boss {
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.great_worm", Formatting.GOLD, BossBar.Color.YELLOW);
        private int burrowed, nextBurrow = 160, spit = 80, summon = 300;

        public GreatWormEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 150;
        }

        @Override
        protected void initGoals() {
            fight(1.0, true);
        }

        public boolean isBurrowed() {
            return burrowed > 0;
        }

        /** Se mete bajo tierra: invisible e invulnerable durante 2 segundos. */
        public void burrow() {
            burrowed = 40;
            setInvisible(true);
            setInvulnerable(true);
            dust(30);
            playSound(SoundEvents.BLOCK_ROOTED_DIRT_BREAK, 2F, 0.5F);
        }

        /** Sale bajo {@code target}: daño y lanza por los aires a los jugadores a 3 bloques. Devuelve a cuántos alcanzó. */
        public int emerge(ServerWorld world, LivingEntity target) {
            burrowed = 0;
            setInvisible(false);
            setInvulnerable(false);
            if (target != null) refreshPositionAndAngles(target.getX(), target.getY(), target.getZ(), getYaw(), getPitch());
            float damage = BossBarSupport.phaseTwo(this) ? 14F : 10F;
            var hit = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(3), p -> !p.isSpectator() && !p.isCreative());
            for (PlayerEntity p : hit) {
                p.damage(world.getDamageSources().mobAttack(this), damage);
                p.addVelocity(0, 0.9, 0);
                p.velocityModified = true;
            }
            dust(80);
            world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 2, 0.5, 0.2, 0.5, 0);
            playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 2F, 0.6F);
            return hit.size();
        }

        /** Escupe una nube de ácido (Veneno II) sobre el objetivo. */
        public AreaEffectCloudEntity spit(ServerWorld world, LivingEntity target) {
            AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, target.getX(), target.getY(), target.getZ());
            cloud.setOwner(this);
            cloud.setRadius(2.5F);
            cloud.setDuration(100);
            cloud.setRadiusGrowth(-0.01F);
            cloud.addEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1));
            world.spawnEntity(cloud);
            playSound(SoundEvents.ENTITY_LLAMA_SPIT, 2F, 0.5F);
            return cloud;
        }

        private void dust(int count) {
            if (!(getWorld() instanceof ServerWorld world)) return;
            var below = world.getBlockState(getBlockPos().down());
            if (below.isAir()) below = Blocks.DIRT.getDefaultState();
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, below), getX(), getY() + 0.2, getZ(), count, 1.2, 0.2, 1.2, 0.1);
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) {
                addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 0));
                addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, 0));
            }
            LivingEntity target = getTarget();
            if (burrowed > 0) {
                if (age % 4 == 0) dust(8);
                if (--burrowed == 0) emerge(world, target != null && target.isAlive() ? target : null);
                return;
            }
            if (target == null || !target.isAlive()) return;
            boolean angry = BossBarSupport.phaseTwo(this);
            if (--nextBurrow <= 0) {
                burrow();
                nextBurrow = angry ? 140 : 220;
            }
            if (--spit <= 0 && canSee(target) && distanceTo(target) < 16) {
                spit(world, target);
                spit = angry ? 60 : 100;
            }
            if (angry && --summon <= 0) {
                BossBarSupport.summon(world, this, ModEntities.MINE_WORM, 3);
                summon = 300;
            }
        }

        @Override public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource source) { return false; }
        @Override public BossBarSupport bossBar() { return bossBar; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_SILVERFISH_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_SILVERFISH_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_RAVAGER_DEATH; }
        @Override public float getSoundPitch() { return 0.5F; }
    }
}
