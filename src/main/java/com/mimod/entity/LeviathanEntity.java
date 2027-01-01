package com.mimod.entity;

import com.mimod.world.ModParticles;
import com.mimod.world.Waves;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.ai.control.LookControl;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Leviatán: el terror del Abismo Marino, una serpiente de unos 50 bloques. Primero acecha en la oscuridad; luego nada en círculos
 * alrededor de su presa y ataca con poses que avisan antes ({@link Pose}): embestida que atrapa en las fauces, chorro abisal,
 * salto desde el fondo que rompe barcos, coletazo, remolino y rugido. Tres fases; en la última pierde las placas del lomo.
 * El cuerpo sigue a la cabeza ({@link SerpentBody}) y se golpea por partes: cabeza ×1,5, cuerpo ×0,7, cola ×0,5; con la boca abierta, ×1,5.
 */
public class LeviathanEntity extends HostileEntity implements Boss, RigPoser, RigPartHider, SerpentBody.Owner {
    public static final double WHIRLPOOL_RADIUS = 26;
    /** Tramos del cuerpo y largo de cada uno en bloques (11 píxeles del modelo a escala 4). */
    public static final int SEGMENTS = 16;
    public static final double SEGMENT = 2.75;
    public static final int STALK = 300;

    /** Ataques: duración y momento (ticks) en que golpean; hasta entonces solo avisan. */
    public enum Pose {
        NONE(0, 0), ROAR(40, 8), LUNGE(48, 20), GRIP(90, 0), JET(70, 22), BREACH(130, 60), LASH(30, 14), MAELSTROM(120, 10);
        public final int ticks, strike;

        Pose(int ticks, int strike) {
            this.ticks = ticks;
            this.strike = strike;
        }
    }

    /** En las partes del cuerpo, {@code forward} es el nudo del que cuelgan (negativo = las fauces). */
    public static final List<BigCreatures.PartSpec> PARTS = List.of(
            new BigCreatures.PartSpec("head", -1, 0, 0, 1.1F, 1.5F), new BigCreatures.PartSpec("neck", 1, 0, 0, 1.2F, 1.0F),
            new BigCreatures.PartSpec("body", 3, 0, 0, 1.25F, 0.7F), new BigCreatures.PartSpec("body2", 5, 0, 0, 1.2F, 0.7F),
            new BigCreatures.PartSpec("body3", 7, 0, 0, 1.05F, 0.7F), new BigCreatures.PartSpec("body4", 9, 0, 0, 0.9F, 0.7F),
            new BigCreatures.PartSpec("tail", 11, 0, 0, 0.75F, 0.5F), new BigCreatures.PartSpec("tail2", 13, 0, 0, 0.6F, 0.5F),
            new BigCreatures.PartSpec("tail3", 15, 0, 0, 0.8F, 0.5F));

    private static final TrackedData<Integer> POSE = DataTracker.registerData(LeviathanEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.leviathan", Formatting.DARK_AQUA, BossBar.Color.BLUE);
    private final SerpentBody body = new SerpentBody(SEGMENTS, SEGMENT);
    private final Set<UUID> struck = new HashSet<>();
    private List<BigCreatures.Part> parts;
    private int phase = 1, poseTick, cooldown = 60, stalk, lost, stuck;
    private float poseStartClient, struggle;
    private boolean airborne;
    private Pose last = Pose.NONE;
    private Vec3d dash = Vec3d.ZERO, vortex = Vec3d.ZERO, lastPos = Vec3d.ZERO, roaming;
    private PlayerEntity gripped;

    public LeviathanEntity(EntityType<? extends LeviathanEntity> type, World world) {
        super(type, world);
        experiencePoints = 600;
        ignoreCameraFrustum = true;     // el cuerpo se ve aunque la cabeza quede fuera de la pantalla
        lookControl = new LookControl(this) {
            @Override
            public void tick() {}       // mira hacia donde nada
        };
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 1024)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 18).add(EntityAttributes.GENERIC_ARMOR, 16).add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 6)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_SCALE, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 96);
    }

    // ------------------------------------------------------------------ aparición

    /** Nace solo muy de vez en cuando: 1 de cada 8 intentos, con 12 bloques de agua encima y sin otro a menos de 160. */
    public static boolean canSpawn(EntityType<? extends LeviathanEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        if (world.getDifficulty() == Difficulty.PEACEFUL || !world.getFluidState(pos).isIn(FluidTags.WATER)) return false;
        if (reason != SpawnReason.NATURAL && reason != SpawnReason.CHUNK_GENERATION) return true;
        for (int dy = 3; dy <= 12; dy += 3) if (!world.getFluidState(pos.up(dy)).isIn(FluidTags.WATER)) return false;
        return random.nextInt(8) == 0 && world.getEntitiesByClass(LeviathanEntity.class, new Box(pos).expand(160), e -> true).isEmpty();
    }

    /** Sale de lo hondo a 30-44 bloques de {@code player} y lo acecha; null si no hay agua profunda alrededor. */
    public static LeviathanEntity appear(ServerWorld world, PlayerEntity player) {
        for (int i = 0; i < 24; i++) {
            double angle = world.random.nextDouble() * MathHelper.TAU, dist = 30 + world.random.nextInt(15);
            int x = MathHelper.floor(player.getX() + Math.cos(angle) * dist), z = MathHelper.floor(player.getZ() + Math.sin(angle) * dist);
            int top = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z), floor = world.getTopY(Heightmap.Type.OCEAN_FLOOR, x, z);
            if (top - floor < 14) continue;
            return Waves.place(world, ModEntities.LEVIATHAN, new BlockPos(x, MathHelper.clamp(player.getBlockY() - 14, floor + 3, top - 6), z), l -> l.setTarget(player));
        }
        return null;
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
        if (reason == SpawnReason.NATURAL || reason == SpawnReason.CHUNK_GENERATION || reason == SpawnReason.EVENT) stalk = STALK;
        return super.initialize(world, difficulty, reason, data);
    }

    @Override public boolean canSpawn(WorldView world) { return world.doesNotIntersectEntities(this); }
    @Override public boolean canSpawn(WorldAccess world, SpawnReason reason) { return true; }
    @Override public boolean canImmediatelyDespawn(double distanceSquared) { return getTarget() == null && distanceSquared > 96 * 96; }

    // ------------------------------------------------------------------ poses

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(POSE, 0);
    }

    public Pose pose() {
        return Pose.values()[dataTracker.get(POSE)];
    }

    public void start(Pose pose) {
        if (pose() == Pose.GRIP && pose != Pose.GRIP) release();
        dataTracker.set(POSE, pose.ordinal());
        poseTick = 0;
        airborne = false;
        struck.clear();
        if (pose == Pose.NONE) cooldown = 50 - 14 * phase + random.nextInt(20);
        else if (getTarget() != null) vortex = getTarget().getPos();
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (POSE.equals(data)) poseStartClient = age;
    }

    @Override public String rigPose() { return pose() == Pose.NONE ? "" : pose().name().toLowerCase(); }
    @Override public float rigPoseProgress(float age) { return (age - poseStartClient) / Math.max(1, pose().ticks); }
    @Override public boolean hidesRigPart(String name) { return name.startsWith("plate_") && healthPhase() == 3; }
    @Override public SerpentBody serpent() { return body; }
    @Override public BossBarSupport bossBar() { return bossBar; }
    @Override public boolean stays() { return false; }

    /** Fase según la vida: 1 (más de 2/3), 2 (remolinos y esbirros) y 3 (sin placas: más rápido, pero más blando). */
    public int healthPhase() {
        float f = getHealth() / getMaxHealth();
        return f > 2F / 3 ? 1 : f > 1F / 3 ? 2 : 3;
    }

    // ------------------------------------------------------------------ cuerpo y movimiento

    public Vec3d center() {
        return getPos().add(0, getHeight() / 2, 0);
    }

    /** Punto entre los colmillos. */
    public Vec3d mouth() {
        return center().add(getRotationVector().multiply(1.3 * getScale()));
    }

    @Override
    public void tick() {
        super.tick();
        body.tick(this);
    }

    /** Nada con la cabeza por delante: gira poco a poco hacia {@code to} y avanza hacia donde mira. */
    private void swim(Vec3d to, double speed, float turn) {
        Vec3d way = to.subtract(center());
        if (horizontalCollision) way = way.add(0, 10, 0);
        face(way, turn);
        setVelocity(getVelocity().multiply(0.8).add(getRotationVector().multiply(speed * 0.2)));
        stuck = getPos().squaredDistanceTo(lastPos) < 0.01 && speed > 0.3 ? stuck + 1 : 0;
        lastPos = getPos();
        if (stuck > 20) {   // encajado en el fondo: sale hacia arriba
            stuck = 0;
            addVelocity(random.nextGaussian() * 0.3, 0.8, random.nextGaussian() * 0.3);
        }
    }

    private void face(Vec3d way, float turn) {
        if (way.lengthSquared() < 0.01) return;
        float yaw = (float) (MathHelper.atan2(way.z, way.x) * MathHelper.DEGREES_PER_RADIAN) - 90F;
        float pitch = (float) -(MathHelper.atan2(way.y, way.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN);
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), yaw, turn));
        setPitch(MathHelper.stepUnwrappedAngleTowards(getPitch(), pitch, turn));
        bodyYaw = headYaw = getYaw();
    }

    /** El sitio con agua más cercano a {@code to} al que puede ir: ni en el lodo ni fuera del mar (atado a un trono, cerca de él). */
    private Vec3d waters(Vec3d to) {
        if (hasPositionTarget()) {
            Vec3d core = getPositionTarget().toCenterPos();
            Vec3d off = to.subtract(core);
            double far = Math.max(1, off.horizontalLength() / 10);
            return core.add(off.x / far, MathHelper.clamp(off.y, 2, 7), off.z / far);
        }
        for (double f = 1; f > 0.1; f -= 0.25) {
            Vec3d at = center().lerp(to, f);
            int x = MathHelper.floor(at.x), z = MathHelper.floor(at.z);
            int top = getWorld().getTopY(Heightmap.Type.WORLD_SURFACE, x, z), floor = getWorld().getTopY(Heightmap.Type.OCEAN_FLOOR, x, z);
            if (top - floor >= 6) return new Vec3d(at.x, MathHelper.clamp(at.y, floor + 3, top - 2.5), at.z);
        }
        return center();
    }

    @Override
    public void travel(Vec3d input) {
        if (isLogicalSideForUpdatingMovement()) {
            move(MovementType.SELF, getVelocity());
            setVelocity(!isTouchingWater() ? getVelocity().multiply(0.98).add(0, -0.07, 0)
                    : isDead() ? getVelocity().multiply(0.9).add(0, -0.02, 0) : getVelocity().multiply(0.97));
        }
        updateLimbs(false);
    }

    // ------------------------------------------------------------------ cerebro

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        placeParts();
        bossBar.visible(stalk == 0 && (getTarget() instanceof PlayerEntity || getHealth() < getMaxHealth()));
        if (bossBar.tick(this)) {
            BossBarSupport.summon(world, this, ModEntities.VOID_GUARDIAN, 2);
            BossBarSupport.summon(world, this, EntityType.DROWNED, 3);
        }
        if (age % 10 == 0) pickTarget(world);
        if (healthPhase() > phase) {
            phase = healthPhase();
            stalk = 0;
            if (phase == 3) {
                sound(SoundEvents.ITEM_SHIELD_BREAK, 4F, 0.5F);
                for (Vec3d at : body.nodes(this, 1F)) spray(world, ParticleTypes.CRIT, at.add(0, 2, 0), 12, 1.5);
            }
            start(Pose.ROAR);
        }
        if (!isTouchingWater() && pose() != Pose.BREACH) strand(world);
        else if (stalk > 0) stalk(world);
        else if (pose() == Pose.NONE) prowl(world);
        else tickPose(world);
    }

    /** Coloca las partes golpeables sobre los nudos del cuerpo. */
    public List<BigCreatures.Part> placeParts() {
        Vec3d[] nodes = body.nodes(this, 1F);
        parts = BigCreatures.tickParts(this, parts, PARTS, spec -> {
            int i = (int) spec.forward();
            Vec3d at = i < 0 ? mouth().subtract(getRotationVector()) : nodes[i].lerp(nodes[i + 1], 0.5);
            return at.subtract(0, spec.size() * getScale() / 2, 0);
        });
        return parts;
    }

    private boolean huntable(PlayerEntity p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    /** Persigue al jugador más cercano que esté en el agua o en un barco (o que lo haya herido); sin jugadores, caza peces y calamares. */
    private void pickTarget(ServerWorld world) {
        LivingEntity target = getTarget();
        Predicate<Entity> inSea = e -> e.isTouchingWater() || e.hasVehicle() || hasPositionTarget();
        if (target != null) {
            boolean gone = !target.isAlive() || target.getWorld() != world || squaredDistanceTo(target) > 96 * 96 || target instanceof PlayerEntity p && !huntable(p);
            lost = inSea.test(target) ? 0 : lost + 10;
            if (!gone && lost < 240) return;
            setTarget(null);
            if (pose() != Pose.NONE) start(Pose.NONE);
        }
        PlayerEntity player = world.getClosestPlayer(getX(), getY(), getZ(), 72, e -> e instanceof PlayerEntity p && huntable(p) && inSea.test(p));
        lost = 0;
        if (player != null) setTarget(player);
        else if (random.nextInt(30) == 0) setTarget(world.getClosestEntity(world.getEntitiesByClass(WaterCreatureEntity.class, getBoundingBox().expand(40), LivingEntity::isAlive),
                TargetPredicate.DEFAULT, this, getX(), getY(), getZ()));
    }

    /** Acecho: da vueltas lejos, en lo hondo, mientras la presa oye que algo se acerca. */
    private void stalk(ServerWorld world) {
        LivingEntity prey = getTarget();
        if (!(prey instanceof PlayerEntity player)) {
            roam();
            return;
        }
        circle(player, 34, -9, 0.45);
        if (stalk % 80 == 0) {
            world.playSound(null, player.getBlockPos(), stalk > 160 ? SoundEvents.ENTITY_WARDEN_NEARBY_CLOSE : SoundEvents.ENTITY_WARDEN_NEARBY_CLOSER, SoundCategory.HOSTILE, 3F, 0.4F);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0), this);
            player.sendMessage(Text.translatable("leviathan.mimod.watch").formatted(Formatting.DARK_AQUA, Formatting.ITALIC), true);
        }
        if (--stalk <= 0 || squaredDistanceTo(player) < 14 * 14) {
            stalk = 0;
            start(Pose.ROAR);
        }
    }

    private void roam() {
        if (roaming == null || roaming.squaredDistanceTo(center()) < 64 || age % 300 == 0)
            roaming = center().add(random.nextGaussian() * 30, random.nextGaussian() * 8, random.nextGaussian() * 30);
        swim(waters(roaming), 0.35, 3F);
    }

    /** Nada en círculo alrededor de {@code prey}, adelantándose siempre un poco. */
    private void circle(LivingEntity prey, double radius, double height, double speed) {
        Vec3d off = center().subtract(prey.getPos());
        double angle = MathHelper.atan2(off.z, off.x) + 0.6;
        swim(waters(prey.getPos().add(Math.cos(angle) * radius, height + 3 * MathHelper.sin(age * 0.03F), Math.sin(angle) * radius)), speed, 5F);
    }

    private void prowl(ServerWorld world) {
        LivingEntity prey = getTarget();
        if (prey == null) {
            roam();
            return;
        }
        circle(prey, hasPositionTarget() ? 8 : 18, -2, 0.55 + 0.1 * phase);
        if (--cooldown > 0) return;
        last = choose(world, prey);
        start(last);
    }

    /** Elige ataque según dónde esté la presa; nunca repite el anterior si hay otro. */
    public Pose choose(ServerWorld world, LivingEntity prey) {
        List<Pose> options = new ArrayList<>(List.of(Pose.JET));
        if (prey.isTouchingWater() || prey.hasVehicle()) options.addAll(List.of(Pose.LUNGE, Pose.LUNGE));
        if (nearBody(prey) < 7) options.addAll(List.of(Pose.LASH, Pose.LASH));
        if (!hasPositionTarget() && prey.getY() - world.getTopY(Heightmap.Type.OCEAN_FLOOR, prey.getBlockX(), prey.getBlockZ()) > 14)
            options.addAll(prey.hasVehicle() ? List.of(Pose.BREACH, Pose.BREACH, Pose.BREACH) : List.of(Pose.BREACH));
        if (phase > 1 && prey.isTouchingWater()) options.add(Pose.MAELSTROM);
        if (options.stream().anyMatch(o -> o != last)) options.removeIf(o -> o == last);
        return options.get(random.nextInt(options.size()));
    }

    private double nearBody(Entity e) {
        double best = 999;
        Vec3d[] nodes = body.nodes(this, 1F);
        for (int i = 4; i < nodes.length; i++) best = Math.min(best, nodes[i].distanceTo(e.getPos()));
        return best;
    }

    /** Fuera del agua: se revuelca hacia el mar. */
    private void strand(ServerWorld world) {
        if (pose() != Pose.NONE) start(Pose.NONE);
        if (!isOnGround() || age % 15 != 0) return;
        Vec3d to = waters(center().add(random.nextGaussian() * 20, 0, random.nextGaussian() * 20)).subtract(center()).multiply(1, 0, 1).normalize();
        setVelocity(to.x * 0.7, 0.6, to.z * 0.7);
        face(to, 60F);
        bite(world);
        struck.clear();
    }

    /** Avanza el ataque actual un tick. */
    public void tickPose(ServerWorld world) {
        Pose pose = pose();
        LivingEntity prey = getTarget();
        int t = ++poseTick;
        Vec3d aim = prey == null ? mouth().add(getRotationVector().multiply(8)) : prey.getBoundingBox().getCenter();
        switch (pose) {
            case ROAR -> {
                swim(aim, 0.1, 6F);
                if (t == pose.strike) roar(world);
                if (t == 20 && phase > 1) BossBarSupport.summon(world, this, EntityType.DROWNED, phase);
            }
            case LUNGE -> {
                if (t == 1) sound(SoundEvents.ENTITY_WARDEN_ROAR, 5F, 0.6F);
                if (t < pose.strike) {
                    swim(aim, 0.05, 14F);
                    if (t % 3 == 0) spray(world, ParticleTypes.BUBBLE, mouth(), 25, 2);
                } else if (t < 38) {
                    if (t == pose.strike) dash = aim.add(prey == null ? Vec3d.ZERO : prey.getVelocity().multiply(6)).subtract(center()).normalize();
                    boolean leashed = hasPositionTarget() && getPositionTarget().getSquaredDistance(getPos()) > 18 * 18;
                    setVelocity(leashed ? Vec3d.ZERO : dash.multiply(1.35 + 0.15 * phase));
                    face(dash, 30F);
                    spray(world, ParticleTypes.BUBBLE, center(), 12, 2);
                    bite(world);
                }
            }
            case GRIP -> grip(world, t);
            case JET -> {
                swim(aim, 0.05, t < pose.strike ? 10F : 2.4F);
                if (t == 1) sound(SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 5F, 0.6F);
                if (t < pose.strike) spray(world, ParticleTypes.GLOW, mouth(), 6, 1.2);
                else if (t % 3 == 0) jet(world);
            }
            case BREACH -> breach(world, prey, t);
            case LASH -> {
                swim(center().add(getRotationVector().rotateY(1.2F).multiply(10)), 0.7, 12F);
                if (t == pose.strike) lash(world);
            }
            case MAELSTROM -> {
                double angle = age * 0.16;
                swim(waters(vortex.add(Math.cos(angle) * 11, 0, Math.sin(angle) * 11)), 1.0, 10F);
                if (t >= pose.strike) swirl(world, t);
            }
            default -> {}
        }
        if (pose() == pose && t >= pose.ticks) start(pose == Pose.MAELSTROM ? Pose.LUNGE : Pose.NONE);
    }

    // ------------------------------------------------------------------ ataques

    private float power(double times) {
        return (float) (getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) * times * (1 + 0.15 * (phase - 1)));
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        getWorld().playSound(null, getBlockPos(), sound, SoundCategory.HOSTILE, volume, pitch);
    }

    private static void spray(ServerWorld world, ParticleEffect particle, Vec3d at, int count, double spread) {
        world.spawnParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.1);
    }

    /** A quién alcanza en {@code box}: jugadores, su presa y cualquier criatura que no sea otro monstruo; cada uno una vez por ataque. */
    private List<LivingEntity> victims(Box box, Predicate<LivingEntity> hit) {
        List<LivingEntity> out = getWorld().getEntitiesByClass(LivingEntity.class, box, e -> e != this && e.isAlive() && !hasPassenger(e)
                && (e == getTarget() || !(e instanceof Monster)) && !(e instanceof PlayerEntity p && !huntable(p)) && hit.test(e) && !struck.contains(e.getUuid()));
        out.forEach(e -> struck.add(e.getUuid()));
        return out;
    }

    private void push(LivingEntity e, Vec3d v) {
        e.addVelocity(v.x, v.y, v.z);
        e.velocityModified = true;
    }

    /** Cierra las fauces: daña, rompe barcos y, si puede, se queda con un jugador entre los dientes. Devuelve a cuántos mordió. */
    public int bite(ServerWorld world) {
        Box jaws = Box.of(mouth(), 5, 5, 5);
        wreck(world, jaws.expand(1));
        List<LivingEntity> bitten = victims(jaws, e -> true);
        for (LivingEntity e : bitten) {
            e.damage(getDamageSources().mobAttack(this), power(1.1));
            push(e, pose() == Pose.BREACH ? new Vec3d(0, 1.1, 0) : getRotationVector().multiply(0.8).add(0, 0.2, 0));
            if (pose() == Pose.LUNGE && e instanceof PlayerEntity p && p.isAlive() && gripped == null && random.nextInt(4) < phase) grab(p);
        }
        if (!bitten.isEmpty()) sound(SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, 4F, 0.4F);
        return bitten.size();
    }

    /** Atrapa a un jugador en las fauces y se lo lleva al fondo. */
    public boolean grab(PlayerEntity player) {
        if (!player.startRiding(this, true)) return false;
        start(Pose.GRIP);
        gripped = player;
        struggle = 0;
        return true;
    }

    public PlayerEntity gripped() {
        return gripped;
    }

    private void grip(ServerWorld world, int t) {
        if (gripped == null || !huntable(gripped) || gripped.isRemoved() || gripped.getWorld() != world || struggle >= 30) {
            start(Pose.NONE);
            return;
        }
        if (gripped.getVehicle() != this) gripped.startRiding(this, true);    // agacharse no basta para soltarse
        Vec3d ahead = getRotationVector().multiply(1, 0, 1).normalize().multiply(8);
        swim(waters(center().add(ahead).add(0, -8, 0)), 0.7, 5F);
        if (t % 15 == 0) {
            gripped.damage(getDamageSources().mobAttack(this), power(0.25));
            sound(SoundEvents.ENTITY_PHANTOM_BITE, 3F, 0.4F);
        }
        if (t % 20 == 2) gripped.sendMessage(Text.translatable("leviathan.mimod.grip").formatted(Formatting.RED, Formatting.BOLD), true);
    }

    private void release() {
        PlayerEntity player = gripped;
        gripped = null;
        if (player == null || player.getVehicle() != this) return;
        player.stopRiding();
        push(player, getRotationVector().multiply(0.8).add(0, 0.5, 0));
    }

    /** Chorro abisal: un rayo recto de agua a presión de hasta 32 bloques que se detiene en las paredes. Devuelve a cuántos alcanzó. */
    public int jet(ServerWorld world) {
        Vec3d from = mouth(), look = getRotationVector();
        Vec3d to = world.raycast(new RaycastContext(from, from.add(look.multiply(32)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this)).getPos();
        double reach = from.distanceTo(to);
        for (double d = 0; d < reach; d += 1.2) {
            Vec3d at = from.add(look.multiply(d));
            world.spawnParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 5, 0.5, 0.5, 0.5, 0.2);
            world.spawnParticles(ParticleTypes.GLOW, at.x, at.y, at.z, 1, 0.3, 0.3, 0.3, 0);
        }
        sound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 2F, 1.4F);
        struck.clear();
        var hit = victims(new Box(from, to).expand(2), e -> e.getBoundingBox().expand(1.6).raycast(from, to).isPresent());
        for (LivingEntity e : hit) if (e.damage(getDamageSources().mobAttack(this), power(0.4))) push(e, look.multiply(0.9));
        return hit.size();
    }

    /** Salto: se hunde bajo la presa (burbujas a sus pies) y sube disparado con la boca abierta; al caer levanta una ola. */
    private void breach(ServerWorld world, LivingEntity prey, int t) {
        int rise = pose().strike;
        if (t < rise) {
            if (prey == null) {
                start(Pose.NONE);
                return;
            }
            Vec3d under = waters(prey.getPos().add(0, -20, 0));
            swim(under, 1.1, 12F);
            if (t % 4 == 0) world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, prey.getX(), prey.getY() - 3, prey.getZ(), 30, 2.5, 1, 2.5, 0.3);
            if (t % 14 == 0) world.playSound(null, prey.getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 3F, 0.6F + t * 0.01F);
            if (t > 25 && under.squaredDistanceTo(center()) < 36) poseTick = rise - 1;
            return;
        }
        if (t == rise) {
            dash = (prey == null ? new Vec3d(0, 1, 0) : prey.getPos().subtract(center()).normalize().add(0, 0.6, 0)).normalize();
            sound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 6F, 0.4F);
        }
        if (!isTouchingWater()) airborne = true;
        else if (airborne) {
            splash(world);
            start(Pose.NONE);
            return;
        } else if (t < rise + 26) setVelocity(dash.multiply(1.5));
        face(getVelocity(), 25F);
        if (t < rise + 40) bite(world);
    }

    /** Ola al caer: golpea y aparta a 10 bloques. */
    public int splash(ServerWorld world) {
        struck.clear();
        var hit = victims(getBoundingBox().expand(10), e -> true);
        for (LivingEntity e : hit) {
            e.damage(getDamageSources().mobAttack(this), power(0.5));
            push(e, e.getPos().subtract(getPos()).multiply(1, 0, 1).normalize().multiply(1.4).add(0, 0.6, 0));
        }
        wreck(world, getBoundingBox().expand(5));
        spray(world, ParticleTypes.SPLASH, center().add(0, 2, 0), 400, 6);
        spray(world, ParticleTypes.CLOUD, center().add(0, 2, 0), 60, 5);
        sound(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 6F, 0.4F);
        return hit.size();
    }

    /** Coletazo: todo lo que esté a menos de 5 bloques de medio cuerpo hacia atrás sale despedido. */
    public int lash(ServerWorld world) {
        int hits = 0;
        Vec3d[] nodes = body.nodes(this, 1F);
        for (int i = 4; i < nodes.length; i++) {
            Vec3d at = nodes[i];
            for (LivingEntity e : victims(Box.of(at, 10, 10, 10), v -> v.getBoundingBox().getCenter().distanceTo(at) < 5)) {
                e.damage(getDamageSources().mobAttack(this), power(0.8));
                push(e, e.getPos().subtract(at).normalize().multiply(1.6).add(0, 0.4, 0));
                hits++;
            }
            wreck(world, Box.of(at, 5, 5, 5));
            spray(world, ParticleTypes.BUBBLE, at, 20, 2.5);
        }
        sound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 5F, 0.3F);
        return hits;
    }

    /** Remolino: arrastra hacia el leviatán a los jugadores cercanos y les da fatiga de minería. Devuelve cuántos atrapó. */
    public int whirlpool(ServerWorld world) {
        return drag(world, getPos(), 0.9);
    }

    private int drag(ServerWorld world, Vec3d eye, double force) {
        var caught = world.getEntitiesByClass(PlayerEntity.class, new Box(eye, eye).expand(WHIRLPOOL_RADIUS), p -> huntable(p) && !p.hasVehicle());
        for (PlayerEntity player : caught) {
            Vec3d pull = eye.subtract(player.getPos()).normalize().multiply(force);
            push(player, new Vec3d(pull.x - pull.z * 0.5, pull.y * 0.5, pull.z + pull.x * 0.5));    // hacia el ojo y girando
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 200, 1), this);
        }
        return caught.size();
    }

    private void swirl(ServerWorld world, int t) {
        if (t % 4 == 0) drag(world, vortex, 0.16);
        for (int arm = 0; arm < 3; arm++) for (int i = 1; i < 9; i++) {     // tres brazos en espiral
            double a = t * 0.25 + arm * MathHelper.TAU / 3 + i * 0.35, r = i * 1.8;
            world.spawnParticles(ParticleTypes.BUBBLE, vortex.x + Math.cos(a) * r, vortex.y + i * 0.7, vortex.z + Math.sin(a) * r, 2, 0.2, 0.2, 0.2, 0);
        }
        if (t % 30 == 10) sound(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 4F, 0.5F);
        if (t % 10 != 0) return;
        struck.clear();
        for (LivingEntity e : victims(new Box(vortex, vortex).expand(4), e -> true)) e.damage(getDamageSources().mobAttack(this), power(0.25));
        wreck(world, new Box(vortex, vortex).expand(5));
    }

    /** Rugido: oscuridad y lentitud a quien lo oiga de cerca. */
    public int roar(ServerWorld world) {
        sound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 8F, 0.35F);
        sound(SoundEvents.ENTITY_WARDEN_ROAR, 8F, 0.5F);
        spray(world, ParticleTypes.BUBBLE, mouth(), 200, 4);
        var heard = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(48), this::huntable);
        for (PlayerEntity p : heard) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 120, 0), this);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), this);
        }
        return heard.size();
    }

    /** Barcos: los botes se rompen de un golpe; los navíos y aeronaves aguantan tres. */
    public int wreck(ServerWorld world, Box box) {
        if (!world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return 0;
        var boats = world.getOtherEntities(this, box, e -> (e instanceof BoatEntity || e instanceof Vessels.Vessel) && struck.add(e.getUuid()));
        boats.forEach(boat -> boat.damage(getDamageSources().mobAttack(this), boat instanceof BoatEntity ? 20F : 1.8F));
        return boats.size();
    }

    // ------------------------------------------------------------------ daño y muerte

    /** Con las fauces abiertas se le ve la garganta. */
    public boolean mouthOpen() {
        return pose() == Pose.JET || pose() == Pose.ROAR || pose() == Pose.LUNGE;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (mouthOpen()) amount *= 1.5F;
        if (healthPhase() == 3) amount *= 1.35F;
        if (!super.damage(source, amount)) return false;
        if (pose() == Pose.GRIP) struggle += amount;
        if (stalk > 0 && isAlive()) {
            stalk = 0;
            start(Pose.ROAR);
        }
        if (source.getAttacker() instanceof PlayerEntity p && huntable(p) && !(getTarget() instanceof PlayerEntity)) setTarget(p);
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.isOf(DamageTypes.IN_WALL) || source.isOf(DamageTypes.DROWN) || super.isInvulnerableTo(source);
    }

    /** Muere despacio: se hunde entre luces durante 3 segundos. */
    @Override
    protected void updatePostDeath() {
        deathTime++;
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (gripped != null) release();
        Vec3d[] nodes = body.nodes(this, 1F);
        Vec3d at = nodes[Math.min(nodes.length - 1, deathTime * nodes.length / 60)];
        spray(world, ParticleTypes.GLOW, at, 30, 2);
        spray(world, ModParticles.SHADE, at, 10, 2);
        if (deathTime % 20 == 1) sound(SoundEvents.ENTITY_ELDER_GUARDIAN_DEATH, 5F, 0.4F);
        if (deathTime >= 60 && !isRemoved()) remove(RemovalReason.KILLED);
    }

    @Override
    public void remove(RemovalReason reason) {
        BigCreatures.discardParts(parts);
        super.remove(reason);
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        return mouth().subtract(getPos()).subtract(0, 1, 0);
    }

    @Override public Box getVisibilityBoundingBox() { return getBoundingBox().expand(SEGMENTS * SEGMENT); }
    @Override public boolean handleFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean isPushedByFluids() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canUsePortals(boolean allowVehicles) { return false; }
    @Override protected float getSoundVolume() { return 4F; }
    @Override public float getSoundPitch() { return 0.4F + random.nextFloat() * 0.1F; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_ELDER_GUARDIAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_ENDER_DRAGON_GROWL; }
}
