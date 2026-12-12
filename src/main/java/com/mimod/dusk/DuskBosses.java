package com.mimod.dusk;

import com.mimod.entity.BigCreatures;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import com.mimod.entity.RigPartHider;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Jefes del Bosque del Ocaso, en orden (ver {@link DuskForest.Boss}): naga (serpiente por segmentos), liche del ocaso
 * (se divide en copias falsas), rey minotauro (fin del laberinto), hidra (pierde y regenera cabezas; el fuego cauteriza)
 * y reina de las nieves (escudos de hielo que hay que romper). Idea de Twilight Forest; código y arte propios.
 */
public final class DuskBosses {
    private DuskBosses() {}

    public static final EntityType<NagaEntity> NAGA = ModEntities.register("naga",
            EntityType.Builder.create(NagaEntity::new, SpawnGroup.MONSTER).dimensions(1.8F, 1.6F).maxTrackingRange(10), 0x327A3C, 0xC8BE6E);
    public static final EntityType<DuskLichEntity> DUSK_LICH = ModEntities.register("dusk_lich",
            EntityType.Builder.create(DuskLichEntity::new, SpawnGroup.MONSTER).dimensions(0.8F, 2.6F).maxTrackingRange(10), 0x3C1E5A, 0xFAA05A);
    public static final EntityType<MinotaurKingEntity> MINOTAUR_KING = ModEntities.register("minotaur_king",
            EntityType.Builder.create(MinotaurKingEntity::new, SpawnGroup.MONSTER).dimensions(1.4F, 3.4F).maxTrackingRange(10), 0x6E4628, 0xE6BE3C);
    public static final EntityType<HydraEntity> HYDRA = ModEntities.register("hydra",
            EntityType.Builder.create(HydraEntity::new, SpawnGroup.MONSTER).dimensions(3.6F, 3.2F).maxTrackingRange(12), 0x3C5A46, 0xFF7820);
    public static final EntityType<SnowQueenEntity> SNOW_QUEEN = ModEntities.register("snow_queen",
            EntityType.Builder.create(SnowQueenEntity::new, SpawnGroup.MONSTER).dimensions(0.8F, 2.5F).maxTrackingRange(10), 0x96C8F0, 0xEBF0FA);
    public static final EntityType<IceShieldEntity> ICE_SHIELD = ModEntities.register("ice_shield",
            EntityType.Builder.create(IceShieldEntity::new, SpawnGroup.MISC).dimensions(0.8F, 1.4F).maxTrackingRange(10), 0xAADCFF, 0xFFFFFF);
    public static final EntityType<MinotaurEntity> MINOTAUR = ModEntities.register("minotaur",
            EntityType.Builder.create(MinotaurEntity::new, SpawnGroup.MONSTER).dimensions(0.9F, 2.6F).maxTrackingRange(8), 0x6E4628, 0x1E140F);

    public static EntityType<? extends MobEntity> type(DuskForest.Boss boss) {
        return switch (boss) {
            case NAGA -> NAGA;
            case DUSK_LICH -> DUSK_LICH;
            case MINOTAUR_KING -> MINOTAUR_KING;
            case HYDRA -> HYDRA;
            case SNOW_QUEEN -> SNOW_QUEEN;
        };
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(NAGA, boss(200, 9, 0.3, 8));
        FabricDefaultAttributeRegistry.register(DUSK_LICH, boss(220, 6, 0.26, 4));
        FabricDefaultAttributeRegistry.register(MINOTAUR_KING, boss(320, 14, 0.3, 10));
        FabricDefaultAttributeRegistry.register(HYDRA, boss(400, 12, 0.22, 12));
        FabricDefaultAttributeRegistry.register(SNOW_QUEEN, boss(300, 8, 0.25, 6));
        FabricDefaultAttributeRegistry.register(ICE_SHIELD, MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 16)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0));
        FabricDefaultAttributeRegistry.register(MINOTAUR, HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27).add(EntityAttributes.GENERIC_ARMOR, 4));
    }

    private static DefaultAttributeContainer.Builder boss(double health, double damage, double speed, double armor) {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed).add(EntityAttributes.GENERIC_ARMOR, armor)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
    }

    /**
     * Rayo instantáneo desde los ojos de {@code shooter} en la dirección {@code dir}: daña a la primera criatura que cruza.
     * Lo usan los jefes y los objetos de jefe (cetros, tomo). Devuelve a quién dio (o null).
     */
    public static LivingEntity beam(LivingEntity shooter, Vec3d dir, double range, float damage, ParticleEffect particle) {
        if (!(shooter.getWorld() instanceof ServerWorld world)) return null;
        Vec3d from = shooter.getEyePos(), step = dir.normalize();
        for (double d = 0.5; d < range; d += 0.5) {
            Vec3d at = from.add(step.multiply(d));
            if (((int) (d * 2)) % 2 == 0) world.spawnParticles(particle, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
            if (!world.getBlockState(net.minecraft.util.math.BlockPos.ofFloored(at)).getCollisionShape(world, net.minecraft.util.math.BlockPos.ofFloored(at)).isEmpty()) return null;
            List<LivingEntity> hit = world.getEntitiesByClass(LivingEntity.class, new Box(at, at).expand(0.4),
                    e -> e != shooter && e.isAlive() && !(e instanceof IceShieldEntity s && s.owner == shooter));
            if (!hit.isEmpty()) {
                LivingEntity target = hit.get(0);
                target.damage(shooter instanceof PlayerEntity p ? world.getDamageSources().playerAttack(p)
                        : world.getDamageSources().indirectMagic(shooter, shooter), damage);
                return target;
            }
        }
        return null;
    }

    /** Base de los jefes: barra, sin desaparecer y avance de los jugadores cercanos al morir. */
    public abstract static class DuskBoss extends HostileEntity {
        protected final BossBarSupport bossBar;
        public final DuskForest.Boss boss;

        protected DuskBoss(EntityType<? extends HostileEntity> type, World world, DuskForest.Boss boss, Formatting color, BossBar.Color barColor) {
            super(type, world);
            this.boss = boss;
            bossBar = new BossBarSupport("entity.mimod." + boss.id, color, barColor);
            experiencePoints = 200;
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(3, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        /** Para los jefes falsos (copias del liche): no cuentan. */
        protected boolean real() {
            return true;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (real() && bossBar.tick(this)) {
                addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 0));
                onPhaseTwo();
            }
        }

        protected void onPhaseTwo() {}

        @Override
        public void onDeath(DamageSource source) {
            super.onDeath(source);
            if (real() && getWorld() instanceof ServerWorld world) credit(world, this, boss);
        }

        @Override protected boolean shouldDropLoot() { return real() && super.shouldDropLoot(); }
        @Override public boolean shouldDropXp() { return real() && super.shouldDropXp(); }
        @Override public boolean cannotDespawn() { return true; }
        @Override public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource source) { return false; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); if (real()) bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
    }

    /** Todos los jugadores a 64 bloques avanzan en la cadena de jefes. Devuelve cuántos. */
    public static int credit(ServerWorld world, Entity boss, DuskForest.Boss which) {
        List<? extends PlayerEntity> players = world.getPlayers(p -> p.squaredDistanceTo(boss) < 64 * 64);
        for (PlayerEntity p : players) DuskForest.defeated(p, which);
        return players.size();
    }

    // ------------------------------------------------------------------ naga
    /** Naga: serpiente con 4 segmentos que reciben golpes; embiste cada pocos segundos y aprieta (lentitud) al morder. */
    public static class NagaEntity extends DuskBoss {
        private static final List<BigCreatures.PartSpec> SEGMENTS = List.of(
                new BigCreatures.PartSpec("seg1", -1.6, 0.2, 0, 1.4F, 0.8F), new BigCreatures.PartSpec("seg2", -3.0, 0.2, 0, 1.3F, 0.8F),
                new BigCreatures.PartSpec("seg3", -4.3, 0.1, 0, 1.1F, 0.8F), new BigCreatures.PartSpec("seg4", -5.4, 0.1, 0, 0.9F, 0.8F));
        private List<BigCreatures.Part> parts;
        private int charge = 100;

        public NagaEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world, DuskForest.Boss.NAGA, Formatting.GREEN, BossBar.Color.GREEN);
        }

        /** Embestida hacia el objetivo. */
        public void charge(LivingEntity target) {
            Vec3d dir = target.getPos().subtract(getPos()).normalize();
            setVelocity(dir.x * 1.3, 0.25, dir.z * 1.3);
            velocityModified = true;
            playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 1.5F, 1.4F);
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            parts = BigCreatures.tickParts(this, parts, SEGMENTS);
            LivingEntity target = getTarget();
            if (target != null && target.isAlive() && --charge <= 0 && distanceTo(target) < 16) {
                charge(target);
                charge = BossBarSupport.phaseTwo(this) ? 60 : 110;
            }
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
            return hit;
        }

        @Override
        public void remove(RemovalReason reason) {
            BigCreatures.discardParts(parts);
            super.remove(reason);
        }
    }

    // ------------------------------------------------------------------ liche del ocaso
    /** Liche del ocaso: lanza rayos; cada cierto tiempo se teletransporta y deja copias falsas que mueren de un golpe. */
    public static class DuskLichEntity extends DuskBoss {
        private boolean decoy;
        private int bolt = 40, split = 160, life = 300;

        public DuskLichEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world, DuskForest.Boss.DUSK_LICH, Formatting.LIGHT_PURPLE, BossBar.Color.PURPLE);
        }

        public boolean isDecoy() {
            return decoy;
        }

        @Override
        protected boolean real() {
            return !decoy;
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        /** Se teletransporta cerca y crea {@code count} copias falsas a su alrededor. Devuelve las copias. */
        public List<DuskLichEntity> split(ServerWorld world, int count) {
            List<DuskLichEntity> copies = new ArrayList<>();
            world.spawnParticles(ParticleTypes.PORTAL, getX(), getBodyY(0.5), getZ(), 40, 0.5, 1, 0.5, 0.2);
            for (int i = 0; i < count; i++) {
                DuskLichEntity copy = DUSK_LICH.create(world);
                if (copy == null) continue;
                copy.decoy = true;
                double a = i * MathHelper.TAU / count;
                copy.refreshPositionAndAngles(getX() + Math.cos(a) * 4, getY(), getZ() + Math.sin(a) * 4, getYaw(), 0);
                copy.setHealth(1);
                copy.setTarget(getTarget());
                world.spawnEntity(copy);
                copies.add(copy);
            }
            requestTeleport(getX() + random.nextInt(9) - 4, getY(), getZ() + random.nextInt(9) - 4);
            playSound(SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.5F, 0.8F);
            return copies;
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (decoy && !getWorld().isClient && !isRemoved()) {
                if (getWorld() instanceof ServerWorld world) world.spawnParticles(ParticleTypes.POOF, getX(), getBodyY(0.5), getZ(), 12, 0.3, 0.6, 0.3, 0.02);
                discard();
                return true;
            }
            return super.damage(source, amount);
        }

        @Override
        protected void onPhaseTwo() {
            if (getWorld() instanceof ServerWorld world) split(world, 4);
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (decoy && --life <= 0) {
                discard();
                return;
            }
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) return;
            getLookControl().lookAt(target);
            if (--bolt <= 0 && canSee(target)) {
                beam(this, target.getEyePos().subtract(getEyePos()), 24, decoy ? 1F : 7F, ParticleTypes.WITCH);
                bolt = decoy ? 50 : 35;
            }
            if (!decoy && --split <= 0) {
                split(world, BossBarSupport.phaseTwo(this) ? 4 : 2);
                split = 220;
            }
            if (distanceTo(target) > 10) getNavigation().startMovingTo(target, 1.0);
            else if (distanceTo(target) < 5) getNavigation().stop();
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putBoolean("Decoy", decoy);
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            decoy = nbt.getBoolean("Decoy");
            if (decoy) discard(); // las copias no sobreviven a una recarga
        }
    }

    // ------------------------------------------------------------------ rey minotauro y minotauros
    /** Embestida común: velocidad hacia el objetivo y golpe si llega. */
    private static void bullCharge(MobEntity mob, LivingEntity target, double speed) {
        Vec3d dir = target.getPos().subtract(mob.getPos()).multiply(1, 0, 1).normalize();
        mob.setVelocity(dir.x * speed, 0.1, dir.z * speed);
        mob.velocityModified = true;
        mob.playSound(SoundEvents.ENTITY_RAVAGER_STEP, 1.5F, 0.6F);
    }

    public static class MinotaurEntity extends HostileEntity {
        private int charge = 80;

        public MinotaurEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 15;
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(3, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            LivingEntity target = getTarget();
            if (target != null && --charge <= 0 && distanceTo(target) < 10 && canSee(target)) {
                bullCharge(this, target, 0.9);
                charge = 100;
            }
        }
    }

    /** Rey minotauro: embiste, golpea el suelo (onda) y en la segunda fase llama a minotauros. */
    public static class MinotaurKingEntity extends DuskBoss {
        private int charge = 80, slam = 120, summon = 300;

        public MinotaurKingEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world, DuskForest.Boss.MINOTAUR_KING, Formatting.GOLD, BossBar.Color.YELLOW);
        }

        /** Golpe al suelo: daño y empujón a los jugadores a 5 bloques. Devuelve a cuántos alcanzó. */
        public int slam(ServerWorld world) {
            List<PlayerEntity> hit = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(5), p -> !p.isSpectator() && !p.isCreative());
            for (PlayerEntity p : hit) {
                p.damage(world.getDamageSources().mobAttack(this), 10F);
                Vec3d push = p.getPos().subtract(getPos()).normalize();
                p.addVelocity(push.x * 1.2, 0.6, push.z * 1.2);
                p.velocityModified = true;
            }
            world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 3, 1.5, 0.1, 1.5, 0);
            playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.5F, 0.7F);
            return hit.size();
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) return;
            boolean angry = BossBarSupport.phaseTwo(this);
            if (--charge <= 0 && distanceTo(target) < 14 && canSee(target)) {
                bullCharge(this, target, 1.3);
                charge = angry ? 60 : 90;
            }
            if (--slam <= 0 && distanceTo(target) < 5) {
                slam(world);
                slam = angry ? 80 : 120;
            }
            if (angry && --summon <= 0) {
                BossBarSupport.summon(world, this, MINOTAUR, 2);
                summon = 400;
            }
        }
    }

    // ------------------------------------------------------------------ hidra
    /**
     * Hidra: tres cabezas que escupen fuego. Cada 45 de daño pierde una cabeza; a los 10 s le vuelve a crecer
     * salvo que la hidra estuviera ardiendo o el golpe fuera de fuego (el muñón queda cauterizado).
     * Con más cabezas recibe menos daño.
     */
    public static class HydraEntity extends DuskBoss implements RigPartHider {
        private static final TrackedData<Integer> HEADS = DataTracker.registerData(HydraEntity.class, TrackedDataHandlerRegistry.INTEGER);
        public static final int MAX_HEADS = 3, REGROW = 200;
        public static final float HEAD_DAMAGE = 45F;
        private float wound;
        private int burned, regrowAt = -1, spit = 50;

        public HydraEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world, DuskForest.Boss.HYDRA, Formatting.DARK_GREEN, BossBar.Color.GREEN);
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            super.initDataTracker(builder);
            builder.add(HEADS, MAX_HEADS);
        }

        public int heads() {
            return dataTracker.get(HEADS);
        }

        public int burned() {
            return burned;
        }

        @Override
        public boolean hidesRigPart(String name) {
            return name.startsWith("neck_") && Integer.parseInt(name.substring(5)) > heads();
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            float scaled = amount * (0.4F + 0.2F * (MAX_HEADS - heads()));
            boolean hurt = super.damage(source, scaled);
            if (hurt && !getWorld().isClient && heads() > 0) {
                wound += scaled;
                if (wound >= HEAD_DAMAGE) {
                    wound = 0;
                    dataTracker.set(HEADS, heads() - 1);
                    if (isOnFire() || source.isIn(DamageTypeTags.IS_FIRE)) burned++;
                    regrowAt = age + REGROW;
                    playSound(SoundEvents.ENTITY_ENDER_DRAGON_HURT, 2F, 0.6F);
                }
            }
            return hurt;
        }

        /** Hace crecer una cabeza si toca y el muñón no está cauterizado. Devuelve true si creció. */
        public boolean regrow() {
            if (heads() >= MAX_HEADS - burned) return false;
            dataTracker.set(HEADS, heads() + 1);
            regrowAt = heads() < MAX_HEADS - burned ? age + REGROW : -1;
            playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5F, 1.2F);
            return true;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (regrowAt >= 0 && age >= regrowAt) regrow();
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || heads() == 0) return;
            if (--spit <= 0 && canSee(target)) {
                for (int i = 0; i < heads(); i++) {
                    Vec3d dir = target.getEyePos().subtract(getEyePos()).add(random.nextGaussian(), 0, random.nextGaussian());
                    SmallFireballEntity ball = new SmallFireballEntity(world, this, dir.normalize());
                    ball.setPosition(getX() + (i - 1) * 1.2, getEyeY() + 1, getZ());
                    world.spawnEntity(ball);
                }
                playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 2F, 0.5F);
                spit = BossBarSupport.phaseTwo(this) ? 35 : 55;
            }
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putInt("Heads", heads());
            nbt.putInt("Burned", burned);
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            if (nbt.contains("Heads")) dataTracker.set(HEADS, nbt.getInt("Heads"));
            burned = nbt.getInt("Burned");
            if (heads() < MAX_HEADS - burned) regrowAt = REGROW;
        }
    }

    // ------------------------------------------------------------------ reina de las nieves
    /** Reina de las nieves: mientras le quede algún escudo de hielo no recibe daño. Rayos helados y estallido de escarcha. */
    public static class SnowQueenEntity extends DuskBoss {
        public static final int SHIELDS = 4;
        private final List<IceShieldEntity> shields = new ArrayList<>();
        private int bolt = 50, burst = 160, rebuild = -1;

        public SnowQueenEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world, DuskForest.Boss.SNOW_QUEEN, Formatting.AQUA, BossBar.Color.BLUE);
        }

        public List<IceShieldEntity> shields() {
            shields.removeIf(s -> s.isRemoved() || !s.isAlive());
            return shields;
        }

        /** Crea los escudos que falten. Devuelve cuántos hay. */
        public int raiseShields(ServerWorld world) {
            for (int i = shields().size(); i < SHIELDS; i++) {
                IceShieldEntity shield = ICE_SHIELD.create(world);
                if (shield == null) continue;
                shield.owner = this;
                shield.slot = i;
                shield.orbit();
                world.spawnEntity(shield);
                shields.add(shield);
            }
            playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 2F, 0.6F);
            return shields.size();
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (!getWorld().isClient && !shields().isEmpty() && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                playSound(SoundEvents.BLOCK_GLASS_HIT, 1.5F, 1.2F);
                if (source.getAttacker() instanceof PlayerEntity p)
                    p.sendMessage(net.minecraft.text.Text.translatable("dusk.mimod.shielded").formatted(Formatting.AQUA), true);
                return false;
            }
            return super.damage(source, amount);
        }

        /** Estallido de escarcha: daño, congelación y empujón a los jugadores a 7 bloques. Devuelve a cuántos alcanzó. */
        public int frostBurst(ServerWorld world) {
            List<PlayerEntity> hit = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(7), p -> !p.isSpectator() && !p.isCreative());
            for (PlayerEntity p : hit) {
                p.damage(world.getDamageSources().freeze(), 6F);
                p.setFrozenTicks(p.getMinFreezeDamageTicks() + 100);
                p.addVelocity(0, 0.5, 0);
                p.velocityModified = true;
            }
            world.spawnParticles(ParticleTypes.SNOWFLAKE, getX(), getBodyY(0.5), getZ(), 80, 3, 1, 3, 0.05);
            return hit.size();
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (age == 1 || age % 20 == 0 && shields().isEmpty() && rebuild < 0) {
                if (age == 1) raiseShields(world);
                else rebuild = age + (BossBarSupport.phaseTwo(this) ? 300 : 600);
            }
            if (rebuild >= 0 && age >= rebuild) {
                raiseShields(world);
                rebuild = -1;
            }
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) return;
            if (--bolt <= 0 && canSee(target)) {
                LivingEntity hit = beam(this, target.getEyePos().subtract(getEyePos()), 24, 6F, ParticleTypes.SNOWFLAKE);
                if (hit != null) hit.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
                bolt = 40;
            }
            if (--burst <= 0 && distanceTo(target) < 7) {
                frostBurst(world);
                burst = BossBarSupport.phaseTwo(this) ? 100 : 160;
            }
        }

        @Override
        public void remove(RemovalReason reason) {
            shields().forEach(Entity::discard);
            super.remove(reason);
        }
    }

    /** Cristal que gira alrededor de la reina; si no tiene reina, desaparece. */
    public static class IceShieldEntity extends MobEntity {
        SnowQueenEntity owner;
        int slot;

        public IceShieldEntity(EntityType<? extends MobEntity> type, World world) {
            super(type, world);
            setNoGravity(true);
        }

        void orbit() {
            if (owner == null) return;
            double a = owner.age * 0.05 + slot * MathHelper.TAU / SnowQueenEntity.SHIELDS;
            refreshPositionAndAngles(owner.getX() + Math.cos(a) * 2.5, owner.getY() + 1, owner.getZ() + Math.sin(a) * 2.5, 0, 0);
        }

        @Override
        public void tick() {
            super.tick();
            if (getWorld().isClient) return;
            if (owner == null || owner.isRemoved()) {
                discard();
                return;
            }
            orbit();
        }

        @Override public boolean shouldSave() { return false; }
        @Override public boolean isPushable() { return false; }
        @Override protected void pushAway(Entity entity) {}
        @Override public boolean cannotDespawn() { return true; }
    }
}
