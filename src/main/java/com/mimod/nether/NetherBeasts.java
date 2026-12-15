package com.mimod.nether;

import com.mimod.entity.ModEntities;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

import java.util.List;

/** Versiones infernales y hostiles de los animales de granja: cada una con su forma de atacar. */
public final class NetherBeasts {
    private NetherBeasts() {}

    public static final EntityType<MagmaBullEntity> MAGMA_BULL = ModEntities.register("magma_bull",
            EntityType.Builder.create(MagmaBullEntity::new, SpawnGroup.MONSTER).dimensions(1.0F, 1.5F).makeFireImmune().maxTrackingRange(10), 0x3A1A12, 0xFF6A1A);
    public static final EntityType<CrimsonSheepEntity> CRIMSON_SHEEP = ModEntities.register("crimson_sheep",
            EntityType.Builder.create(CrimsonSheepEntity::new, SpawnGroup.MONSTER).dimensions(0.9F, 1.3F).makeFireImmune().maxTrackingRange(8), 0x8A1420, 0x2A0A10);
    public static final EntityType<EmberHenEntity> EMBER_HEN = ModEntities.register("ember_hen",
            EntityType.Builder.create(EmberHenEntity::new, SpawnGroup.MONSTER).dimensions(0.5F, 0.8F).makeFireImmune().maxTrackingRange(8), 0x5A2A1A, 0xFFB030);
    public static final EntityType<AshHareEntity> ASH_HARE = ModEntities.register("ash_hare",
            EntityType.Builder.create(AshHareEntity::new, SpawnGroup.MONSTER).dimensions(0.5F, 0.6F).makeFireImmune().maxTrackingRange(8), 0x4A4448, 0xC03020);
    public static final EntityType<BasaltGoatEntity> BASALT_GOAT = ModEntities.register("basalt_goat",
            EntityType.Builder.create(BasaltGoatEntity::new, SpawnGroup.MONSTER).dimensions(0.9F, 1.3F).makeFireImmune().maxTrackingRange(8), 0x2E2C30, 0xE0D8C8);
    public static final List<EntityType<? extends HostileEntity>> ALL = List.of(MAGMA_BULL, CRIMSON_SHEEP, EMBER_HEN, ASH_HARE, BASALT_GOAT);

    public static void init() {
        attrs(MAGMA_BULL, 40, 7, 0.27, 0.8);
        attrs(CRIMSON_SHEEP, 22, 4, 0.28, 0);
        attrs(EMBER_HEN, 10, 2, 0.30, 0);
        attrs(ASH_HARE, 12, 3, 0.42, 0);
        attrs(BASALT_GOAT, 26, 5, 0.30, 0.4);
        for (var type : ALL)
            SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnIgnoreLightLevel);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.NETHER_WASTES), SpawnGroup.MONSTER, MAGMA_BULL, 12, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.CRIMSON_FOREST), SpawnGroup.MONSTER, CRIMSON_SHEEP, 15, 2, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.NETHER_WASTES, BiomeKeys.CRIMSON_FOREST), SpawnGroup.MONSTER, EMBER_HEN, 14, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SOUL_SAND_VALLEY, BiomeKeys.WARPED_FOREST), SpawnGroup.MONSTER, ASH_HARE, 14, 2, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.BASALT_DELTAS), SpawnGroup.MONSTER, BASALT_GOAT, 18, 1, 3);
    }

    private static void attrs(EntityType<? extends HostileEntity> type, double health, double damage, double speed, double knockbackResist) {
        FabricDefaultAttributeRegistry.register(type, HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, knockbackResist));
    }

    /** Empuja al objetivo en la dirección del golpe. */
    static void shove(Entity from, Entity target, double strength, double up) {
        Vec3d dir = target.getPos().subtract(from.getPos()).multiply(1, 0, 1);
        if (dir.lengthSquared() < 1.0E-4) return;
        dir = dir.normalize().multiply(strength);
        target.addVelocity(dir.x, up, dir.z);
        target.velocityModified = true;
    }

    /** Toro de magma: embiste, lanza por los aires y quema. */
    public static class MagmaBullEntity extends NetherMobs.Brawler {
        public MagmaBullEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 10;
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit) {
                shove(this, target, 1.4, 0.5);
                target.setOnFireFor(3);
            }
            return hit;
        }

        @Override
        public void tickMovement() {
            super.tickMovement();
            if (getWorld().isClient && random.nextInt(6) == 0)
                getWorld().addParticle(ParticleTypes.FLAME, getParticleX(0.6), getRandomBodyY(), getParticleZ(0.6), 0, 0.02, 0);
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_COW_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_HOGLIN_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_COW_DEATH; }
        @Override public float getSoundPitch() { return 0.7F; }
    }

    /** Oveja carmesí: su lana espinosa debilita al que muerde y al que la golpea. */
    public static class CrimsonSheepEntity extends NetherMobs.Brawler {
        public CrimsonSheepEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 6;
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100), this);
            return hit;
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            boolean hurt = super.damage(source, amount);
            if (hurt && source.getAttacker() instanceof LivingEntity attacker && source.getSource() == attacker && attacker.distanceTo(this) < 3)
                attacker.damage(getDamageSources().thorns(this), 1.5F);
            return hurt;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_SHEEP_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_SHEEP_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SHEEP_DEATH; }
        @Override public float getSoundPitch() { return 0.6F; }
    }

    /** Gallina de brasa: picotea y, de lejos, escupe bolas de fuego pequeñas. */
    public static class EmberHenEntity extends NetherMobs.Brawler {
        private int spitCooldown = 60;

        public EmberHenEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 4;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            LivingEntity target = getTarget();
            if (--spitCooldown <= 0 && target != null && distanceTo(target) > 4 && distanceTo(target) < 16 && canSee(target)) {
                spit(target);
                spitCooldown = 70 + random.nextInt(40);
            }
        }

        /** Escupe una bola de fuego pequeña hacia el objetivo. */
        public SmallFireballEntity spit(LivingEntity target) {
            Vec3d dir = new Vec3d(target.getX() - getX(), target.getBodyY(0.5) - getBodyY(0.5), target.getZ() - getZ()).normalize();
            SmallFireballEntity ball = new SmallFireballEntity(getWorld(), this, dir);
            ball.setPosition(getX(), getBodyY(0.5) + 0.3, getZ());
            getWorld().spawnEntity(ball);
            playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 0.6F, 1.6F);
            return ball;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_CHICKEN_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_CHICKEN_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_CHICKEN_DEATH; }
        @Override public float getSoundPitch() { return 0.8F; }
    }

    /** Conejo de ceniza: veloz, salta sobre su presa y su mordisco hace sangrar (marchitez). */
    public static class AshHareEntity extends NetherMobs.Brawler {
        public AshHareEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 5;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            LivingEntity target = getTarget();
            if (target != null && isOnGround() && age % 25 == 0 && distanceTo(target) < 6) {
                Vec3d dir = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize().multiply(0.6);
                setVelocity(dir.x, 0.45, dir.z);
                velocityModified = true;
            }
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60), this);
            return hit;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_RABBIT_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_RABBIT_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_RABBIT_DEATH; }
    }

    /** Cabra de basalto: cornea con mucha fuerza y ralentiza. */
    public static class BasaltGoatEntity extends NetherMobs.Brawler {
        public BasaltGoatEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 7;
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit) {
                shove(this, target, 2.0, 0.35);
                if (target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), this);
                playSound(SoundEvents.ENTITY_GOAT_RAM_IMPACT, 1F, 0.8F);
            }
            return hit;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_GOAT_SCREAMING_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_GOAT_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_GOAT_DEATH; }
        @Override public float getSoundPitch() { return 0.7F; }
    }
}
