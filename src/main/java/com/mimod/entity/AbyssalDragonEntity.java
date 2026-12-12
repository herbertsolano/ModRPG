package com.mimod.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Flutterer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.EnumSet;

/**
 * Dragón Abisal — dragón volador de las Tierras del Vacío con modelo propio.
 * Vuela alto (12 a 24 bloques sobre el suelo), da vueltas sobre su objetivo lanzando un abanico de llamas y cada pocos
 * segundos baja en picado a morder antes de volver a subir.
 */
public class AbyssalDragonEntity extends HostileEntity implements Flutterer {
    private static final int BREATH_COOLDOWN = 100;
    private int breathCooldown = 60;

    public AbyssalDragonEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.moveControl = new SteeringMoveControl();
        this.experiencePoints = 30;
        setNoGravity(true);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 80.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10.0)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 0.7)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(2, new SwoopAttackGoal());
        goalSelector.add(5, new SoarGoal());
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation navigation = new BirdNavigation(this, world);
        navigation.setCanPathThroughDoors(false);
        navigation.setCanSwim(true);
        return navigation;
    }

    /** Hitbox por partes: la cabeza recibe ×1.5, las alas ×0.8 y la cola ×0.6. */
    public static final java.util.List<BigCreatures.PartSpec> PARTS = java.util.List.of(
            new BigCreatures.PartSpec("head", 2.2, 0.8, 0, 1.2F, 1.5F),
            new BigCreatures.PartSpec("wing_r", 0, 0.9, 2.6, 1.4F, 0.8F),
            new BigCreatures.PartSpec("wing_l", 0, 0.9, -2.6, 1.4F, 0.8F),
            new BigCreatures.PartSpec("tail", -2.6, 0.4, 0, 1.0F, 0.6F),
            new BigCreatures.PartSpec("tail_tip", -4.2, 0.3, 0, 0.8F, 0.6F));
    private java.util.List<BigCreatures.Part> parts;
    private int breathTicks;

    public java.util.List<BigCreatures.Part> parts() {
        return parts == null ? java.util.List.of() : parts;
    }

    @Override
    public void remove(RemovalReason reason) {
        BigCreatures.discardParts(parts);
        super.remove(reason);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        parts = BigCreatures.tickParts(this, parts, PARTS);
        if (age % 20 == 0) BigCreatures.scare(this, 16);
        BigCreatures.smash(this);
        if (breathCooldown > 0) breathCooldown--;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !(getWorld() instanceof ServerWorld world)) return;
        double dist = squaredDistanceTo(target);
        Vec3d mouth = getPos().add(getRotationVector().multiply(getWidth())).add(0, getHeight() * 0.6, 0);
        // Cerca: chorro de fuego continuo (2 s). Lejos: ráfaga de bolas de fuego.
        if (breathTicks > 0) {
            breathTicks--;
            if (breathTicks % 2 == 0) BigCreatures.breathe(world, this, mouth, target.getEyePos().subtract(mouth), 10, 3F, BigCreatures.Breath.FIRE);
            return;
        }
        if (breathCooldown > 0 || dist < 9.0 || dist > 24 * 24 || !canSee(target)) return;
        if (dist < 10 * 10) {
            breathTicks = 40;
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 1.5F, 1.2F);
        } else {
            Vec3d aim = target.getEyePos().subtract(mouth).normalize();
            for (int i = 0; i < 5; i++) {
                Vec3d dir = aim.add(random.nextGaussian() * 0.08, random.nextGaussian() * 0.05, random.nextGaussian() * 0.08);
                SmallFireballEntity flame = new SmallFireballEntity(world, this, dir.normalize());
                flame.setPosition(mouth);
                world.spawnEntity(flame);
            }
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.HOSTILE, 1.5F, 0.6F);
        }
        breathCooldown = BREATH_COOLDOWN + random.nextInt(40);
    }

    /**
     * Vuelo dirigido: la velocidad se mezcla con la dirección al destino (sin inercia que lo haga orbitar) y frena al llegar.
     * Con FlightMoveControl se pasaba del punto y daba vueltas alrededor de él.
     */
    private class SteeringMoveControl extends net.minecraft.entity.ai.control.MoveControl {
        SteeringMoveControl() {
            super(AbyssalDragonEntity.this);
        }

        private int stuck;
        private Vec3d last = Vec3d.ZERO;

        @Override
        public void tick() {
            // Empuja contra algo (un muro o el borde de los chunks cargados) sin avanzar: suelta el destino para elegir otro.
            boolean blocked = state == State.MOVE_TO && getVelocity().lengthSquared() > 0.01
                    && getPos().squaredDistanceTo(last) < 0.0025;
            last = getPos();
            stuck = blocked ? stuck + 1 : 0;
            if (stuck > 20) {
                stuck = 0;
                state = State.WAIT;
            }
            if (state != State.MOVE_TO) {
                setVelocity(getVelocity().multiply(0.8));
                return;
            }
            Vec3d to = new Vec3d(targetX - getX(), targetY - getY(), targetZ - getZ());
            double dist = to.length();
            if (dist < 1.0) {
                state = State.WAIT;
                return;
            }
            double max = speed * getAttributeValue(EntityAttributes.GENERIC_FLYING_SPEED);
            Vec3d wanted = to.multiply(Math.min(max, dist * 0.25) / dist); // frena al acercarse
            setVelocity(getVelocity().multiply(0.85).add(wanted.multiply(0.15)));
            float yaw = (float) (net.minecraft.util.math.MathHelper.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
            setYaw(wrapDegrees(getYaw(), yaw, 12.0F));
            bodyYaw = getYaw();
            setForwardSpeed(0);
            setUpwardSpeed(0);
        }
    }

    @Override
    public boolean isInAir() {
        return !isOnGround();
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
    }

    /** Altura del suelo bajo (x, z); en el vacío o bajo techo, una que lo deja a su altura actual. */
    private double groundY(double x, double z) {
        if (getWorld().getDimension().hasCeiling()) return getY() - 12;
        int top = getWorld().getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
        return top <= getWorld().getBottomY() ? getY() - 12 : top;
    }

    private boolean ticks(double x, double z) {
        BlockPos pos = BlockPos.ofFloored(x, getY(), z);
        return getWorld() instanceof net.minecraft.server.world.ServerWorld server ? server.shouldTickEntity(pos) : getWorld().isChunkLoaded(pos);
    }

    /** Sin objetivo: planea a puntos altos al azar. */
    private class SoarGoal extends Goal {
        SoarGoal() {
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            var move = getMoveControl();
            return getTarget() == null && (!move.isMoving() || random.nextInt(60) == 0);
        }

        @Override
        public boolean shouldContinue() {
            return false;
        }

        @Override
        public void start() {
            double x = getX(), z = getZ();
            for (int i = 0; i < 8; i++) { // en un chunk donde no se actualizan las entidades se quedaría congelado
                double tx = getX() + (random.nextDouble() * 2 - 1) * 20;
                double tz = getZ() + (random.nextDouble() * 2 - 1) * 20;
                if (ticks(tx, tz) && ticks((getX() + tx) / 2, (getZ() + tz) / 2)) {
                    x = tx;
                    z = tz;
                    break;
                }
            }
            double y = groundY(x, z) + 12 + random.nextInt(13);
            y = Math.min(y, getWorld().getTopY() - 4);
            getMoveControl().moveTo(x, y, z, 1.0);
        }
    }

    /** Con objetivo: da vueltas 10 bloques por encima (el aliento se lanza solo) y cada tanto baja en picado a morder. */
    private class SwoopAttackGoal extends Goal {
        private int phaseTicks;
        private boolean diving;
        private int biteCooldown;
        private float angle;

        SwoopAttackGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void start() {
            diving = false;
            phaseTicks = 60 + random.nextInt(40);
            angle = random.nextFloat() * 6.28F;
        }

        @Override
        public boolean shouldRunEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().lookAt(target, 30, 30);
            if (biteCooldown > 0) biteCooldown--;
            if (diving) {
                getMoveControl().moveTo(target.getX(), target.getBodyY(0.5), target.getZ(), 1.8);
                double reach = getWidth() * 0.8 + target.getWidth() + 1.5;
                if (biteCooldown == 0 && squaredDistanceTo(target) < reach * reach) {
                    tryAttack(target);
                    biteCooldown = 20;
                    phaseTicks = Math.min(phaseTicks, 10);
                }
                if (--phaseTicks <= 0) {
                    diving = false;
                    phaseTicks = 60 + random.nextInt(40);
                }
            } else {
                // Cambia de lado cada tanto (a izquierda o derecha del objetivo), no da vueltas sin parar.
                if (phaseTicks % 30 == 0 || !getMoveControl().isMoving()) {
                    angle += (random.nextBoolean() ? 1 : -1) * (1.0F + random.nextFloat() * 1.5F);
                    double r = 8 + random.nextInt(6);
                    double x = target.getX() + Math.cos(angle) * r;
                    double z = target.getZ() + Math.sin(angle) * r;
                    double y = Math.min(Math.max(target.getY(), groundY(x, z)) + 6 + random.nextInt(6), getWorld().getTopY() - 4);
                    getMoveControl().moveTo(x, y, z, 1.1);
                }
                if (--phaseTicks <= 0) {
                    diving = true;
                    phaseTicks = 60;
                }
            }
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_PHANTOM_DEATH; }
    @Override protected float getSoundVolume() { return 1.5F; }
    @Override public float getSoundPitch() { return 1.3F; }
}
