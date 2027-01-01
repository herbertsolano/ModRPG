package com.mimod.entity;

import com.mimod.world.ModParticles;
import com.mimod.world.PlayerHome;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static com.mimod.DragonRealmMod.id;

/**
 * Técnicas para criaturas grandes (inspiradas en Ice and Fire, código propio):
 * aliento en cono, miedo de aldeanos y animales, destrucción de bloques blandos y hitbox por partes.
 */
public final class BigCreatures {
    private BigCreatures() {}

    public enum Breath { FIRE, ICE, WATER, LIGHTNING }

    // ------------------------------------------------------------------ aliento

    /** Chorro en cono desde {@code mouth}: daña y quema (o congela) lo que haya delante hasta {@code range} bloques. */
    public static int breathe(ServerWorld world, LivingEntity source, Vec3d mouth, Vec3d dir, double range, float damage, Breath kind) {
        dir = dir.normalize();
        ParticleEffect particle = kind == Breath.FIRE ? ModParticles.DRAGON_FLAME : kind == Breath.WATER ? ParticleTypes.BUBBLE
                : kind == Breath.LIGHTNING ? ModParticles.SPARK : ModParticles.FROST;
        for (double d = 0.5; d < range; d += 0.7) {
            Vec3d p = mouth.add(dir.multiply(d));
            double spread = d * 0.12;
            world.spawnParticles(particle, p.x, p.y, p.z, 3, spread, spread, spread, 0.02);
        }
        int hit = 0;
        Entity owner = source instanceof Tameable t ? t.getOwner() : null;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, new Box(mouth, mouth).expand(range), e -> e.isAlive() && e != source
                && e != owner && !source.hasPassenger(e) && !(e instanceof Tameable t && t.getOwner() != null && t.getOwner() == owner))) {
            Vec3d to = e.getBoundingBox().getCenter().subtract(mouth);
            double len = to.length();
            if (len > range || len < 0.01 || to.normalize().dotProduct(dir) < 0.9) continue; // ~25°
            e.damage(kind == Breath.FIRE ? world.getDamageSources().inFire() : kind == Breath.WATER ? world.getDamageSources().drown()
                    : kind == Breath.LIGHTNING ? world.getDamageSources().lightningBolt() : world.getDamageSources().freeze(), damage);
            if (kind == Breath.FIRE) e.setOnFireFor(4);
            else if (kind == Breath.LIGHTNING) e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 0)); // descarga: aturde
            else if (kind == Breath.WATER) { // chorro de agua: empuja lejos
                e.addVelocity(dir.x * 1.2, 0.3, dir.z * 1.2);
                e.velocityModified = true;
            }
            else {
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
                if (e.canFreeze()) e.setFrozenTicks(Math.max(e.getFrozenTicks(), 200));
            }
            hit++;
        }
        return hit;
    }

    // ------------------------------------------------------------------ miedo

    /** Rutas nuevas por susto: buscar camino es lo más caro del mod cuando hay muchos animales cerca. */
    public static final int MAX_PATHS = 12;

    /** Aldeanos y animales cercanos huyen de {@code source} (cada vez que se llama, unos 1-2 s de huida). */
    public static int scare(MobEntity source, double radius) {
        int fled = 0, paths = 0;
        for (PathAwareEntity e : source.getWorld().getEntitiesByClass(PathAwareEntity.class, source.getBoundingBox().expand(radius),
                e -> (e instanceof MerchantEntity || e instanceof AnimalEntity && !(e instanceof Tameable t && t.getOwner() != null)) && e != source)) {
            var going = e.getNavigation().getTargetPos();
            if (!e.getNavigation().isIdle() && going != null && going.getSquaredDistance(source.getPos()) > e.squaredDistanceTo(source) + 4) {
                fled++; // ya va alejándose
                continue;
            }
            if (++paths > MAX_PATHS) break;
            Vec3d away = e.getPos().subtract(source.getPos()).multiply(1, 0, 1);
            if (away.lengthSquared() < 0.01) away = new Vec3d(1, 0, 0);
            Vec3d to = e.getPos().add(away.normalize().multiply(4)); // se recalcula cada segundo: sigue huyendo
            if (e.getNavigation().startMovingTo(to.x, e.getY(), to.z, 1.5)) fled++;
        }
        return fled;
    }

    // ------------------------------------------------------------------ destrucción

    /** Si choca de frente, rompe hasta 6 bloques blandos (dureza ≤ 2, sin cofres) a su paso. Respeta mobGriefing. */
    public static int smash(MobEntity mob) {
        if (!(mob.getWorld() instanceof ServerWorld world) || !mob.horizontalCollision
                || !world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return 0;
        Box box = mob.getBoundingBox().expand(0.6, 0, 0.6).offset(mob.getRotationVector().multiply(0.6, 0, 0.6));
        int broken = 0;
        for (BlockPos p : BlockPos.iterate(BlockPos.ofFloored(box.minX, box.minY + 0.5, box.minZ), BlockPos.ofFloored(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = world.getBlockState(p);
            float hardness = state.getHardness(world, p);
            if (PlayerHome.protects(world, p)) continue;
            if (state.isAir() || hardness < 0 || hardness > 2.0F || world.getBlockEntity(p) != null || !state.getFluidState().isEmpty()) continue;
            world.breakBlock(p, true, mob);
            if (++broken >= 6) break;
        }
        return broken;
    }

    // ------------------------------------------------------------------ hitbox por partes

    public static final EntityType<Part> PART = Registry.register(Registries.ENTITY_TYPE, id("creature_part"),
            EntityType.Builder.<Part>create(Part::new, SpawnGroup.MISC).dimensions(1F, 1F).disableSummon().disableSaving()
                    .maxTrackingRange(10).trackingTickInterval(1).build());

    public static void init() {}

    /** Descripción de una parte: desplazamiento (delante, arriba, lado) relativo al cuerpo y multiplicador de daño. */
    public record PartSpec(String name, double forward, double up, double side, float size, float damageMultiplier) {}

    /** Partes reales que siguen al cuerpo y le pasan el daño; se crean y mueven desde {@link #tickParts}. */
    public static class Part extends Entity {
        private static final TrackedData<Float> SIZE = DataTracker.registerData(Part.class, TrackedDataHandlerRegistry.FLOAT);
        private LivingEntity owner;
        private float multiplier = 1F;

        public Part(EntityType<?> type, World world) {
            super(type, world);
            noClip = true;
        }

        public void setSize(float size) {
            dataTracker.set(SIZE, size);
        }

        public LivingEntity owner() {
            return owner;
        }

        public float multiplier() {
            return multiplier;
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            builder.add(SIZE, 1F);
        }

        @Override
        public void onTrackedDataSet(TrackedData<?> data) {
            if (SIZE.equals(data)) calculateDimensions();
            super.onTrackedDataSet(data);
        }

        @Override
        public EntityDimensions getDimensions(EntityPose pose) {
            float s = dataTracker.get(SIZE);
            return EntityDimensions.changing(s, s);
        }

        @Override
        public void tick() {
            super.tick();
            if (!getWorld().isClient && (owner == null || owner.isRemoved() || !owner.isAlive())) discard();
        }

        @Override
        public boolean canHit() {
            return true;
        }

        @Override
        public boolean isPartOf(Entity entity) {
            return this == entity || owner == entity;
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (owner == null || isInvulnerableTo(source) || source.getAttacker() == owner) return false;
            return owner.damage(source, amount * multiplier);
        }

        @Override public boolean shouldSave() { return false; }
        @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
        @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
    }

    /** Crea las partes la primera vez y las coloca alrededor del cuerpo según su giro. Llamar cada tick en el servidor. */
    public static List<Part> tickParts(LivingEntity body, List<Part> parts, List<PartSpec> specs) {
        return tickParts(body, parts, specs, spec -> around(body, spec));
    }

    /** Como la anterior, con {@code at} = dónde van los pies de cada parte. */
    public static List<Part> tickParts(LivingEntity body, List<Part> parts, List<PartSpec> specs, Function<PartSpec, Vec3d> at) {
        if (!(body.getWorld() instanceof ServerWorld world)) return parts;
        if (parts == null || parts.isEmpty() || parts.get(0).isRemoved()) {
            parts = new ArrayList<>();
            for (PartSpec spec : specs) {
                Part part = new Part(PART, world);
                part.owner = body;
                part.multiplier = spec.damageMultiplier();
                part.setSize(spec.size() * body.getScale());
                part.setPosition(at.apply(spec));
                world.spawnEntity(part);
                parts.add(part);
            }
        }
        for (int i = 0; i < parts.size(); i++) {
            Vec3d pos = at.apply(specs.get(i));
            parts.get(i).refreshPositionAndAngles(pos.x, pos.y, pos.z, body.getYaw(), 0F);
        }
        return parts;
    }

    private static Vec3d around(LivingEntity body, PartSpec spec) {
        float yaw = body.bodyYaw * MathHelper.RADIANS_PER_DEGREE;
        double s = body.getScale();
        double fx = -MathHelper.sin(yaw), fz = MathHelper.cos(yaw);
        double x = body.getX() + (fx * spec.forward() - fz * spec.side()) * s;
        double z = body.getZ() + (fz * spec.forward() + fx * spec.side()) * s;
        return new Vec3d(x, body.getY() + spec.up() * s, z);
    }

    public static void discardParts(List<Part> parts) {
        if (parts != null) parts.forEach(Entity::discard);
    }
}
