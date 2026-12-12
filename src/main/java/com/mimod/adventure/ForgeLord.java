package com.mimod.adventure;

import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import com.mimod.entity.RigPoser;
import com.mimod.item.ModItems;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Señor de la Forja: autómata enano con un martillo enorme y tres fases (idea de los jefes de Cataclysm y Mowzie's Mobs).
 * Cada ataque se anuncia con una pose y partículas antes de golpear: martillazo, giro, embestida y erupción. Se invoca
 * usando una brasa de la forja sobre un alto horno.
 */
public final class ForgeLord {
    public enum Pose {
        NONE(0), SLAM(30), SPIN(40), CHARGE(32), ROAR(30), ERUPT(40);
        public final int ticks;

        Pose(int ticks) {
            this.ticks = ticks;
        }
    }

    public static final EntityType<ForgeLordEntity> FORGE_LORD = ModEntities.register("forge_lord",
            EntityType.Builder.create(ForgeLordEntity::new, SpawnGroup.MONSTER).dimensions(1.6F, 3.0F).eyeHeight(2.6F).makeFireImmune().maxTrackingRange(10),
            0x4A4A52, 0xFF8A2A);
    public static final Item FORGE_EMBER = ModItems.register("forge_ember", new Item(new Item.Settings().rarity(Rarity.RARE).maxCount(16)));

    private ForgeLord() {}

    public static void init() {
        FabricDefaultAttributeRegistry.register(FORGE_LORD, ForgeLordEntity.createAttributes());
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (!player.getStackInHand(hand).isOf(FORGE_EMBER) || !world.getBlockState(pos).isOf(Blocks.BLAST_FURNACE)) return ActionResult.PASS;
            if (world instanceof ServerWorld sw && summon(sw, pos.up()) != null) {
                player.getStackInHand(hand).decrementUnlessCreative(1, player);
                player.sendMessage(Text.translatable("boss.mimod.forge_lord.summoned").formatted(Formatting.GOLD), false);
            }
            return ActionResult.SUCCESS;
        });
    }

    public static ForgeLordEntity summon(ServerWorld world, BlockPos pos) {
        ForgeLordEntity boss = FORGE_LORD.create(world);
        if (boss == null) return null;
        boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        boss.initialize(world, world.getLocalDifficulty(pos), SpawnReason.MOB_SUMMONED, null);
        world.spawnEntity(boss);
        world.spawnParticles(ParticleTypes.LAVA, boss.getX(), boss.getY() + 1, boss.getZ(), 40, 1, 1, 1, 0.1);
        boss.playSound(SoundEvents.BLOCK_ANVIL_LAND, 2F, 0.5F);
        return boss;
    }

    public static class ForgeLordEntity extends HostileEntity implements RigPoser {
        private static final TrackedData<Integer> POSE = DataTracker.registerData(ForgeLordEntity.class, TrackedDataHandlerRegistry.INTEGER);
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.forge_lord", Formatting.GOLD, BossBar.Color.RED);
        public int poseTick, cooldown = 60, phase = 1;
        private float poseStartClient;
        private Vec3d dash = Vec3d.ZERO;
        private final Set<UUID> struck = new HashSet<>();
        public final List<Vec3d> eruptions = new ArrayList<>();

        public ForgeLordEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 300;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 420).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 12)
                    .add(EntityAttributes.GENERIC_ARMOR, 16).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            super.initDataTracker(builder);
            builder.add(POSE, 0);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(3, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        public Pose pose() {
            return Pose.values()[dataTracker.get(POSE)];
        }

        public void start(Pose pose) {
            dataTracker.set(POSE, pose.ordinal());
            poseTick = 0;
            struck.clear();
            eruptions.clear();
            LivingEntity target = getTarget();
            if (pose == Pose.CHARGE && target != null) dash = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
        }

        @Override
        public void onTrackedDataSet(TrackedData<?> data) {
            super.onTrackedDataSet(data);
            if (POSE.equals(data)) poseStartClient = age;
        }

        @Override
        public String rigPose() {
            return pose() == Pose.NONE ? "" : pose().name().toLowerCase();
        }

        @Override
        public float rigPoseProgress(float age) {
            return (age - poseStartClient) / Math.max(1, pose().ticks);
        }

        /** Fase según la vida: 1 (más de 2/3), 2 y 3 (menos de 1/3: más rápido y con erupciones). */
        public int healthPhase() {
            float f = getHealth() / getMaxHealth();
            return f > 2F / 3 ? 1 : f > 1F / 3 ? 2 : 3;
        }

        private float scale() {
            return 1F + 0.25F * (phase - 1);
        }

        private List<PlayerEntity> playersNear(double r) {
            return getWorld().getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(r), p -> !p.isSpectator() && !p.isCreative() && p.isAlive());
        }

        /** Martillazo: onda de choque a 5 bloques que lanza hacia arriba. Devuelve a cuántos alcanzó. */
        public int slam(ServerWorld world) {
            int hits = 0;
            for (PlayerEntity p : playersNear(5)) {
                if (p.squaredDistanceTo(this) > 25) continue;
                p.damage(world.getDamageSources().mobAttack(this), 14 * scale());
                p.addVelocity(0, 0.7, 0);
                p.velocityModified = true;
                hits++;
            }
            world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 8, 2.5, 0.1, 2.5, 0);
            world.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DEEPSLATE.getDefaultState()),
                    getX(), getY() + 0.1, getZ(), 60, 3, 0.1, 3, 0.2);
            playSound(SoundEvents.BLOCK_ANVIL_LAND, 2F, 0.6F);
            return hits;
        }

        /** Avanza la pose actual un tick (golpes en su momento) y la termina al acabar. */
        public void tickPose(ServerWorld world) {
            Pose pose = pose();
            if (pose == Pose.NONE) return;
            int t = poseTick++;
            if (pose != Pose.CHARGE) getNavigation().stop();
            LivingEntity target = getTarget();
            if (target != null) getLookControl().lookAt(target, 30, 30);
            switch (pose) {
                case SLAM -> {
                    if (t < 18 && t % 3 == 0) world.spawnParticles(ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 20, 2.5, 0, 2.5, 0.01);
                    if (t == 18) slam(world);
                }
                case SPIN -> {
                    if (t >= 6 && t % 5 == 0) {
                        for (PlayerEntity p : playersNear(3.5)) {
                            p.damage(world.getDamageSources().mobAttack(this), 6 * scale());
                            Vec3d away = p.getPos().subtract(getPos()).multiply(1, 0, 1).normalize().multiply(0.8);
                            p.addVelocity(away.x, 0.2, away.z);
                            p.velocityModified = true;
                        }
                        world.spawnParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1, getZ(), 6, 2, 0.3, 2, 0);
                        playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
                    }
                }
                case CHARGE -> {
                    if (t < 12) {
                        getNavigation().stop();
                        if (t == 0) playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 1.5F, 1.2F);
                        world.spawnParticles(ParticleTypes.SMOKE, getX(), getY() + 0.3, getZ(), 6, 0.5, 0.1, 0.5, 0.02);
                    } else {
                        setVelocity(dash.x * 0.9, getVelocity().y, dash.z * 0.9);
                        velocityModified = true;
                        for (PlayerEntity p : playersNear(1.2)) {
                            if (!struck.add(p.getUuid())) continue;
                            p.damage(world.getDamageSources().mobAttack(this), 12 * scale());
                            p.addVelocity(dash.x * 1.5, 0.5, dash.z * 1.5);
                            p.velocityModified = true;
                        }
                        if (horizontalCollision) poseTick = pose.ticks;
                    }
                }
                case ROAR -> {
                    if (t == 0) playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 2F, 0.6F);
                    if (t == 10) {
                        for (PlayerEntity p : playersNear(8)) {
                            Vec3d away = p.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
                            p.addVelocity(away.x * 1.4, 0.4, away.z * 1.4);
                            p.velocityModified = true;
                            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), this);
                        }
                        if (phase == 3) addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 600, 0));
                        world.spawnParticles(ParticleTypes.LAVA, getX(), getBodyY(0.6), getZ(), 30, 1, 1, 1, 0.1);
                    }
                }
                case ERUPT -> {
                    if (t == 0) {
                        for (PlayerEntity p : playersNear(20)) eruptions.add(p.getPos());
                        for (int i = 0; i < 3; i++) eruptions.add(getPos().add(random.nextInt(13) - 6, 0, random.nextInt(13) - 6));
                    }
                    if (t < 25 && t % 2 == 0)
                        for (Vec3d e : eruptions) world.spawnParticles(ParticleTypes.FLAME, e.x, e.y + 0.1, e.z, 4, 0.5, 0, 0.5, 0.01);
                    if (t == 25) {
                        for (Vec3d e : eruptions) {
                            world.spawnParticles(ParticleTypes.LAVA, e.x, e.y + 0.5, e.z, 20, 0.4, 1.5, 0.4, 0.1);
                            for (PlayerEntity p : playersNear(24))
                                if (p.getPos().squaredDistanceTo(e) < 2.25) {
                                    p.damage(world.getDamageSources().onFire(), 10 * scale());
                                    p.setOnFireFor(5);
                                }
                        }
                        playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.5F, 0.8F);
                    }
                }
                default -> {}
            }
            if (poseTick >= pose.ticks) {
                dataTracker.set(POSE, Pose.NONE.ordinal());
                cooldown = phase == 3 ? 25 : phase == 2 ? 40 : 60;
            }
        }

        /** Elige el siguiente ataque según la distancia y la fase. */
        public Pose choose(double distance) {
            if (distance < 5) return random.nextBoolean() ? Pose.SLAM : Pose.SPIN;
            if (phase == 3 && random.nextBoolean()) return Pose.ERUPT;
            return phase >= 2 ? Pose.CHARGE : Pose.SLAM;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            bossBar.update(this);
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (age % 20 == 0) com.mimod.entity.BigCreatures.scare(this, 16);
            int now = healthPhase();
            if (now > phase && pose() == Pose.NONE) {
                phase = now;
                start(Pose.ROAR);
            }
            if (pose() != Pose.NONE) {
                tickPose(world);
                return;
            }
            LivingEntity target = getTarget();
            if (target != null && --cooldown <= 0) {
                Pose next = choose(distanceTo(target));
                if (next != Pose.SLAM || distanceTo(target) < 6) start(next);
            }
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (source.isOf(net.minecraft.entity.damage.DamageTypes.FALL)) return false;
            return super.damage(source, pose() == Pose.SPIN ? amount * 0.5F : amount); // girando, el martillo lo cubre
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_IRON_GOLEM_STEP; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_IRON_GOLEM_DEATH; }

        @Override
        public void writeCustomDataToNbt(net.minecraft.nbt.NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putInt("Phase", phase);
        }

        @Override
        public void readCustomDataFromNbt(net.minecraft.nbt.NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            phase = Math.max(1, nbt.getInt("Phase"));
        }
    }
}
