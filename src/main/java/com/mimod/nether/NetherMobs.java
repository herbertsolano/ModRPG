package com.mimod.nether;

import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

/** Criaturas nuevas del Nether (sabueso de magma, fuego fatuo de almas, araña carmesí) y su jefe, el Rey Piglin. */
public final class NetherMobs {
    private NetherMobs() {}

    public static final EntityType<MagmaHoundEntity> MAGMA_HOUND = ModEntities.register("magma_hound",
            EntityType.Builder.create(MagmaHoundEntity::new, SpawnGroup.MONSTER).dimensions(0.9F, 0.9F).makeFireImmune().maxTrackingRange(8), 0x3A1A0A, 0xFF7A1A);
    public static final EntityType<SoulWispEntity> SOUL_WISP = ModEntities.register("soul_wisp",
            EntityType.Builder.create(SoulWispEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.2F).makeFireImmune().maxTrackingRange(8), 0x2A3A40, 0x60F0FF);
    public static final EntityType<CrimsonSpiderEntity> CRIMSON_SPIDER = ModEntities.register("crimson_spider",
            EntityType.Builder.create(CrimsonSpiderEntity::new, SpawnGroup.MONSTER).dimensions(1.4F, 0.9F).makeFireImmune().maxTrackingRange(8), 0x6A0E14, 0xE0402A);
    public static final EntityType<PiglinKingEntity> PIGLIN_KING = ModEntities.register("piglin_king",
            EntityType.Builder.create(PiglinKingEntity::new, SpawnGroup.MONSTER).dimensions(1.2F, 3.0F).eyeHeight(2.6F).makeFireImmune().maxTrackingRange(16),
            0xE0A060, 0xF5D040);
    public static final List<EntityType<? extends HostileEntity>> MOBS = List.of(MAGMA_HOUND, SOUL_WISP, CRIMSON_SPIDER);

    public static void init() {
        FabricDefaultAttributeRegistry.register(MAGMA_HOUND, HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.36).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32));
        FabricDefaultAttributeRegistry.register(SOUL_WISP, BlazeEntity.createBlazeAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 16)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3));
        FabricDefaultAttributeRegistry.register(CRIMSON_SPIDER, SpiderEntity.createSpiderAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 26)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32));
        FabricDefaultAttributeRegistry.register(PIGLIN_KING, PiglinKingEntity.createAttributes());
        for (var type : MOBS) {
            SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnIgnoreLightLevel);
        }
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.NETHER_WASTES, BiomeKeys.BASALT_DELTAS), SpawnGroup.MONSTER, MAGMA_HOUND, 20, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SOUL_SAND_VALLEY), SpawnGroup.MONSTER, SOUL_WISP, 25, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.CRIMSON_FOREST, BiomeKeys.WARPED_FOREST), SpawnGroup.MONSTER, CRIMSON_SPIDER, 20, 1, 2);
    }

    /** Monstruo cuerpo a cuerpo con las metas de siempre. */
    public abstract static class Brawler extends HostileEntity {
        protected Brawler(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.1, false));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.8));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }
    }

    /** Sabueso de magma: rápido, prende fuego a quien muerde. */
    public static class MagmaHoundEntity extends Brawler {
        public MagmaHoundEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 8;
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit) target.setOnFireFor(4);
            return hit;
        }

        @Override
        public void tickMovement() {
            super.tickMovement();
            if (getWorld().isClient && random.nextInt(4) == 0) {
                getWorld().addParticle(ParticleTypes.LAVA, getParticleX(0.5), getRandomBodyY(), getParticleZ(0.5), 0, 0, 0);
            }
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_WOLF_GROWL; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_WOLF_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_WOLF_DEATH; }
    }

    /** Fuego fatuo de almas: vuela y dispara como un blaze; quien lo toca se marchita. */
    public static class SoulWispEntity extends BlazeEntity {
        public SoulWispEntity(EntityType<? extends BlazeEntity> type, World world) {
            super(type, world);
            experiencePoints = 10;
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 0), this);
            return hit;
        }

        @Override
        public void tickMovement() {
            super.tickMovement();
            if (getWorld().isClient && random.nextInt(2) == 0) {
                getWorld().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getParticleX(0.4), getRandomBodyY(), getParticleZ(0.4), 0, 0.02, 0);
            }
        }
    }

    /** Araña carmesí: envenena y quema. */
    public static class CrimsonSpiderEntity extends SpiderEntity {
        public CrimsonSpiderEntity(EntityType<? extends SpiderEntity> type, World world) {
            super(type, world);
            experiencePoints = 8;
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) {
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 80, 0), this);
                living.setOnFireFor(3);
            }
            return hit;
        }
    }

    /**
     * Rey Piglin: jefe del bastión real. Hacha de oro, mucha vida; en la segunda fase llama a 2 brutos piglin, gana Fuerza
     * y lanza 3 bolas de fuego cada 3 s.
     */
    public static class PiglinKingEntity extends Brawler {
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.piglin_king", Formatting.GOLD, BossBar.Color.YELLOW);
        private int fireballCooldown = 60;

        public PiglinKingEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 400;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 675).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 16)
                    .add(EntityAttributes.GENERIC_ARMOR, 10).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
        }

        @Override
        public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
            setEquipmentDropChance(EquipmentSlot.MAINHAND, 0F);
            return super.initialize(world, difficulty, reason, data);
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) {
                BossBarSupport.summon(world, this, EntityType.PIGLIN_BRUTE, 2);
                addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, StatusEffectInstance.INFINITE, 0));
            }
            if (BossBarSupport.phaseTwo(this) && --fireballCooldown <= 0 && getTarget() != null && canSee(getTarget())) {
                fireballs(world, getTarget());
                fireballCooldown = 60;
            }
        }

        /** 3 bolas de fuego en abanico hacia el objetivo. Devuelve cuántas. */
        public int fireballs(ServerWorld world, LivingEntity target) {
            Vec3d to = target.getEyePos().subtract(getEyePos()).normalize();
            for (int i = -1; i <= 1; i++) {
                Vec3d dir = to.rotateY(i * 0.25F);
                SmallFireballEntity ball = new SmallFireballEntity(world, this, dir);
                ball.setPosition(getX() + dir.x, getEyeY() - 0.3, getZ() + dir.z);
                world.spawnEntity(ball);
            }
            playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 2F, 0.7F);
            return 3;
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_PIGLIN_BRUTE_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_PIGLIN_BRUTE_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_PIGLIN_BRUTE_DEATH; }
    }
}
