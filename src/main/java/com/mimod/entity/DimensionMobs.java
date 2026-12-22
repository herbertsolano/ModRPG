package com.mimod.entity;

import com.mimod.DragonRealmMod;
import com.mimod.nether.NetherMobs;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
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
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

/**
 * Tres criaturas nuevas por dimensión (mundo normal, Nether, End, Tierras del Vacío, Reino del Dragón, Abismo de Sculk,
 * Reino del Cielo y Abismo Marino). Una sola clase ({@link Mob}) configurada por {@link Spec}: cuerpo (para el modelo y los
 * sonidos), poder (salto, rayo a distancia, teletransporte, aura o llamar ayuda) y el efecto de su golpe.
 */
public final class DimensionMobs {
    private DimensionMobs() {}

    public enum Body { STALKER, BRUTE, FLOATER, CRAWLER }
    public enum Power { MELEE, LEAP, BOLT, BLINK, AURA, SUMMON }

    /** Ficha de una criatura. {@code effect} null = sin efecto; {@code burns} = prende fuego. */
    public record Spec(String id, Body body, Power power, RegistryEntry<StatusEffect> effect, int amplifier, boolean burns, ParticleEffect particle,
                       double health, double damage, double speed, double armor, int egg1, int egg2, Predicate<BiomeSelectionContext> biomes,
                       boolean water, boolean fire, boolean dark) {}

    public static final Map<EntityType<?>, Spec> SPECS = new LinkedHashMap<>();
    public static final List<EntityType<Mob>> ALL = new ArrayList<>();
    /** Por dimensión (id) → sus 3 criaturas, para el test y el README. */
    public static final Map<String, List<EntityType<Mob>>> BY_DIMENSION = new LinkedHashMap<>();

    private static RegistryKey<Biome> mod(String biome) {
        return RegistryKey.of(RegistryKeys.BIOME, Identifier.of(DragonRealmMod.MOD_ID, biome));
    }

    private static Predicate<BiomeSelectionContext> keys(List<RegistryKey<Biome>> biomes) {
        return BiomeSelectors.includeByKey(biomes);
    }

    private static final Body S = Body.STALKER, B = Body.BRUTE, F = Body.FLOATER, C = Body.CRAWLER;

    static {
        var ow = List.of(BiomeKeys.DARK_FOREST, BiomeKeys.PLAINS, BiomeKeys.FOREST, BiomeKeys.BIRCH_FOREST);
        add("overworld", new Spec("grave_wraith", F, Power.BOLT, StatusEffects.WITHER, 0, false, ParticleTypes.SOUL, 26, 4, 0.26, 2, 0x2A3A3A, 0x8AF0E0, keys(ow), false, false, true));
        add("overworld", new Spec("highland_troll", B, Power.MELEE, StatusEffects.SLOWNESS, 1, false, ParticleTypes.CLOUD, 60, 9, 0.24, 6, 0x6A7058, 0x3A3A2A,
                keys(List.of(BiomeKeys.WINDSWEPT_HILLS, BiomeKeys.STONY_PEAKS, BiomeKeys.GROVE, BiomeKeys.TAIGA, BiomeKeys.OLD_GROWTH_PINE_TAIGA)), false, false, true));
        add("overworld", new Spec("thorn_stalker", S, Power.LEAP, StatusEffects.POISON, 0, false, ParticleTypes.SPORE_BLOSSOM_AIR, 24, 5, 0.32, 2, 0x2E5A1E, 0x9AD040,
                keys(List.of(BiomeKeys.JUNGLE, BiomeKeys.BAMBOO_JUNGLE, BiomeKeys.SPARSE_JUNGLE, BiomeKeys.DARK_FOREST)), false, false, true));
        add("the_nether", new Spec("ember_imp", F, Power.BOLT, null, 0, true, ParticleTypes.FLAME, 22, 4, 0.3, 2, 0x8A2A10, 0xFFB030,
                keys(List.of(BiomeKeys.NETHER_WASTES, BiomeKeys.CRIMSON_FOREST)), false, true, false));
        add("the_nether", new Spec("basalt_brute", B, Power.MELEE, StatusEffects.SLOWNESS, 1, true, ParticleTypes.LAVA, 70, 10, 0.23, 8, 0x3A3638, 0xFF7020,
                keys(List.of(BiomeKeys.BASALT_DELTAS, BiomeKeys.NETHER_WASTES)), false, true, false));
        add("the_nether", new Spec("soul_crawler", C, Power.LEAP, StatusEffects.WEAKNESS, 0, false, ParticleTypes.SOUL_FIRE_FLAME, 28, 6, 0.3, 4, 0x3A2A20, 0x50E0F0,
                keys(List.of(BiomeKeys.SOUL_SAND_VALLEY, BiomeKeys.WARPED_FOREST)), false, true, false));
        var end = List.of(BiomeKeys.END_HIGHLANDS, BiomeKeys.END_MIDLANDS, BiomeKeys.END_BARRENS, BiomeKeys.SMALL_END_ISLANDS);
        add("the_end", new Spec("ender_crawler", C, Power.BLINK, StatusEffects.LEVITATION, 0, false, ParticleTypes.PORTAL, 32, 6, 0.3, 4, 0x1A1028, 0xD080FF, keys(end), false, false, false));
        add("the_end", new Spec("end_sentinel", B, Power.BOLT, StatusEffects.LEVITATION, 0, false, ParticleTypes.END_ROD, 60, 8, 0.22, 10, 0xE8E4B0, 0x8A50C0, keys(end), false, false, false));
        add("the_end", new Spec("chorus_wisp", F, Power.AURA, StatusEffects.SLOWNESS, 1, false, ParticleTypes.REVERSE_PORTAL, 24, 4, 0.28, 2, 0x8A5A8A, 0xF0C8F0, keys(end), false, false, false));
        add("void_lands", new Spec("void_prowler", S, Power.LEAP, StatusEffects.WEAKNESS, 0, false, ParticleTypes.WITCH, 34, 7, 0.33, 4, 0x24103A, 0xC070FF, keys(List.of(mod("void_forest"))), false, false, false));
        add("void_lands", new Spec("ashen_brute", B, Power.MELEE, StatusEffects.BLINDNESS, 0, false, ParticleTypes.ASH, 70, 10, 0.23, 8, 0x4A4448, 0xA8A0A0, keys(List.of(mod("ashen_wastes"))), false, false, false));
        add("void_lands", new Spec("prism_wisp", F, Power.BOLT, StatusEffects.MINING_FATIGUE, 1, false, ParticleTypes.END_ROD, 26, 5, 0.28, 3, 0x70D8F0, 0xFFFFFF, keys(List.of(mod("crystal_fields"))), false, false, false));
        var dragon = List.of(mod("dragon_highlands"));
        add("dragon_realm", new Spec("drake_warrior", B, Power.MELEE, null, 0, true, ParticleTypes.FLAME, 80, 11, 0.25, 10, 0x7A2A18, 0xE0A030, keys(dragon), false, true, false));
        add("dragon_realm", new Spec("wyrmling", S, Power.LEAP, null, 0, true, ParticleTypes.SMALL_FLAME, 30, 6, 0.34, 4, 0xA03018, 0xF0C040, keys(dragon), false, true, false));
        add("dragon_realm", new Spec("scale_shaman", F, Power.SUMMON, StatusEffects.WEAKNESS, 0, true, ParticleTypes.FLAME, 40, 6, 0.26, 4, 0x5A1A40, 0xFF8040, keys(dragon), false, true, false));
        add("sculk_abyss", new Spec("echo_crawler", C, Power.LEAP, StatusEffects.DARKNESS, 0, false, ParticleTypes.SCULK_SOUL, 34, 7, 0.3, 4, 0x0A1E26, 0x30D0E0, keys(List.of(mod("sculk_caverns"), mod("echo_hollows"))), false, false, false));
        add("sculk_abyss", new Spec("sculk_horror", B, Power.AURA, StatusEffects.DARKNESS, 0, false, ParticleTypes.SCULK_CHARGE_POP, 90, 12, 0.22, 10, 0x0C2030, 0x40F0E0, keys(List.of(mod("silent_depths"), mod("sculk_caverns"))), false, false, false));
        add("sculk_abyss", new Spec("resonant_wisp", F, Power.BOLT, StatusEffects.SLOWNESS, 1, false, ParticleTypes.SONIC_BOOM, 26, 6, 0.28, 3, 0x1A3A4A, 0x9AF8FF, keys(List.of(mod("echo_hollows"), mod("silent_depths"))), false, false, false));
        add("sky_realm", new Spec("storm_harpy", F, Power.BOLT, StatusEffects.WEAKNESS, 0, false, ParticleTypes.ELECTRIC_SPARK, 28, 6, 0.32, 3, 0x6A6A8A, 0xF0E060, keys(List.of(mod("sky_islands"))), false, false, false));
        add("sky_realm", new Spec("cloud_ram", S, Power.LEAP, StatusEffects.LEVITATION, 0, false, ParticleTypes.CLOUD, 40, 7, 0.3, 5, 0xF0F0F8, 0xA0B0D0, keys(List.of(mod("sky_gardens"), mod("sky_islands"))), false, false, false));
        add("sky_realm", new Spec("frost_sprite", F, Power.AURA, StatusEffects.SLOWNESS, 2, false, ParticleTypes.SNOWFLAKE, 24, 5, 0.3, 2, 0xD0F0FF, 0x5090D0, keys(List.of(mod("frost_spires"))), false, false, false));
        add("sea_abyss", new Spec("abyss_angler", S, Power.BOLT, StatusEffects.BLINDNESS, 0, false, ParticleTypes.GLOW, 34, 7, 0.3, 4, 0x10202A, 0x60FFD0, keys(List.of(mod("abyssal_trench"))), true, false, false));
        add("sea_abyss", new Spec("coral_brute", B, Power.MELEE, StatusEffects.POISON, 1, false, ParticleTypes.BUBBLE, 70, 10, 0.25, 8, 0xC04060, 0xF0A040, keys(List.of(mod("coral_depths"))), true, false, false));
        // Fantasma: solo en los cementerios malditos (sin aparición por bioma).
        add(null, new Spec("cemetery_ghost", F, Power.AURA, StatusEffects.WEAKNESS, 0, false, ParticleTypes.SOUL, 20, 4, 0.25, 0, 0xD8E8F0, 0x80C0D0,
                ctx -> false, false, false, true));
        // Cuevas raras del mundo normal (ver world/StrangeCaves).
        add(null, new Spec("lodestone_brute", B, Power.MELEE, StatusEffects.SLOWNESS, 1, false, ParticleTypes.ELECTRIC_SPARK, 50, 8, 0.23, 10, 0x4A5468, 0x96BEF0,
                keys(List.of(mod("magnetic_caves"))), false, false, true));
        add(null, new Spec("toxic_crawler", C, Power.BOLT, StatusEffects.POISON, 0, false, ParticleTypes.ITEM_SLIME, 28, 5, 0.3, 3, 0x42542C, 0xBEFF46,
                keys(List.of(mod("toxic_caves"))), false, false, true));
        add(null, new Spec("primal_stalker", S, Power.LEAP, StatusEffects.WEAKNESS, 0, false, ParticleTypes.CRIT, 34, 7, 0.33, 3, 0xA07840, 0xF0E8D0,
                keys(List.of(mod("primal_caves"))), false, false, true));
        add("sea_abyss", new Spec("trench_crab", C, Power.MELEE, StatusEffects.WEAKNESS, 1, false, ParticleTypes.BUBBLE, 40, 8, 0.27, 12, 0x6A2A1A, 0xF07040, keys(List.of(mod("abyssal_trench"), mod("coral_depths"))), true, false, false));
    }

    private static void add(String dimension, Spec spec) {
        float[] size = switch (spec.body()) {
            case STALKER -> new float[] {1.0F, 1.1F};
            case BRUTE -> new float[] {1.1F, 2.6F};
            case FLOATER -> new float[] {0.8F, 1.7F};
            case CRAWLER -> new float[] {1.4F, 0.8F};
        };
        EntityType.Builder<Mob> builder = EntityType.Builder.create(Mob::new, SpawnGroup.MONSTER).dimensions(size[0], size[1]).maxTrackingRange(8);
        if (spec.fire()) builder.makeFireImmune();
        EntityType<Mob> type = ModEntities.register(spec.id(), builder, spec.egg1(), spec.egg2());
        SPECS.put(type, spec);
        ALL.add(type);
        if (ghost(spec)) GHOST = type;
        if (dimension != null) BY_DIMENSION.computeIfAbsent(dimension, d -> new ArrayList<>()).add(type);
    }

    public static EntityType<Mob> GHOST;

    public static boolean ghost(Spec spec) {
        return spec.id().equals("cemetery_ghost");
    }

    public static Spec spec(EntityType<?> type) {
        return SPECS.get(type);
    }

    public static void init() {
        ALL.forEach(type -> {
            Spec spec = spec(type);
            FabricDefaultAttributeRegistry.register(type, attributes(spec));
            if (spec.water()) {
                SpawnRestriction.register(type, SpawnLocationTypes.IN_WATER, Heightmap.Type.OCEAN_FLOOR,
                        (t, world, reason, pos, random) -> world.getFluidState(pos).isIn(FluidTags.WATER));
            } else {
                SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                        spec.dark() ? HostileEntity::canSpawnInDark : HostileEntity::canSpawnIgnoreLightLevel);
            }
            if (!ghost(spec)) BiomeModifications.addSpawn(spec.biomes(), SpawnGroup.MONSTER, type, spec.dark() ? 25 : 30, 1, 2);
        });
    }

    /** Mini-jefes: el triple de vida, más grandes, barra de jefe y golpe al suelo más a menudo. */
    public static final java.util.Set<String> MINI_BOSSES = java.util.Set.of("highland_troll", "sculk_horror");

    public static boolean miniBoss(Spec spec) {
        return MINI_BOSSES.contains(spec.id());
    }

    public static double maxHealth(Spec spec) {
        return spec.health() * (miniBoss(spec) ? 3 : 1);
    }

    private static DefaultAttributeContainer.Builder attributes(Spec spec) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, maxHealth(spec))
                .add(EntityAttributes.GENERIC_SCALE, miniBoss(spec) ? 1.5 : 1.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, spec.damage() * (miniBoss(spec) ? 1.5 : 1))
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, spec.speed())
                .add(EntityAttributes.GENERIC_ARMOR, spec.armor())
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, spec.body() == Body.BRUTE ? 0.6 : 0.1);
    }

    /** Aplica el golpe de {@code spec} a {@code target} (efecto y/o fuego). */
    public static void afflict(Spec spec, LivingEntity source, LivingEntity target) {
        if (spec.effect() != null) target.addStatusEffect(new StatusEffectInstance(spec.effect(), spec.effect() == StatusEffects.LEVITATION ? 30 : 100,
                spec.amplifier()), source);
        if (spec.burns()) target.setOnFireFor(4);
    }

    public static class Mob extends NetherMobs.Brawler {
        private int cooldown = 40;
        private int special = 100;
        private boolean summoned;
        private net.minecraft.entity.boss.ServerBossBar bossBar;

        private net.minecraft.entity.boss.ServerBossBar bossBar() {
            if (bossBar == null && miniBoss(spec())) bossBar = new net.minecraft.entity.boss.ServerBossBar(getDisplayName(),
                    net.minecraft.entity.boss.BossBar.Color.RED, net.minecraft.entity.boss.BossBar.Style.NOTCHED_10);
            return bossBar;
        }

        @Override
        public void onStartedTrackingBy(net.minecraft.server.network.ServerPlayerEntity player) {
            super.onStartedTrackingBy(player);
            if (bossBar() != null) bossBar().addPlayer(player);
        }

        @Override
        public void onStoppedTrackingBy(net.minecraft.server.network.ServerPlayerEntity player) {
            super.onStoppedTrackingBy(player);
            if (bossBar() != null) bossBar().removePlayer(player);
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            boolean hurt = super.damage(source, amount);
            // Flotantes: paso sombrío, a veces se esfuman y reaparecen a un lado al recibir un golpe.
            if (hurt && isAlive() && spec().body() == Body.FLOATER && getWorld() instanceof ServerWorld world && random.nextFloat() < 0.3F) {
                world.spawnParticles(spec().particle(), getX(), getBodyY(0.5), getZ(), 20, 0.3, 0.6, 0.3, 0.05);
                teleport(getX() + random.nextGaussian() * 4, getY(), getZ() + random.nextGaussian() * 4, true);
            }
            return hurt;
        }

        public Mob(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 10;
            Spec spec = DimensionMobs.spec(type);
            if (spec != null && spec.water()) setPathfindingPenalty(PathNodeType.WATER, 0);
            if (spec != null && ghost(spec)) setNoGravity(true);
        }

        public Spec spec() {
            return DimensionMobs.spec(getType());
        }

        @Override
        protected void initGoals() {
            Spec spec = DimensionMobs.spec(getType());
            if (spec == null || !spec.water()) {
                super.initGoals();
                return;
            }
            // Acuáticas: sin SwimGoal (andan por el fondo y nadan hacia su presa en mobTick).
            goalSelector.add(2, new MeleeAttackGoal(this, 1.1, false));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.8));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) afflict(spec(), this, living);
            return hit;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            Spec spec = spec();
            LivingEntity target = getTarget();
            if (spec.water() && isTouchingWater() && target != null) { // nadar hacia la presa
                Vec3d to = target.getPos().subtract(getPos()).normalize().multiply(0.05);
                setVelocity(getVelocity().add(to));
            }
            if (ghost(spec) && haunt(world, target)) return;
            if (cooldown > 0) cooldown--;
            if (special > 0) special--;
            if (bossBar() != null) bossBar().setPercent(getHealth() / getMaxHealth());
            if (target != null && target.isAlive() && special <= 0) signature(world, spec, target);
            if (spec.power() == Power.AURA && age % 30 == 0) {
                world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(4), p -> !p.isCreative() && !p.isSpectator())
                        .forEach(p -> afflict(spec, this, p));
                world.spawnParticles(spec.particle(), getX(), getBodyY(0.5), getZ(), 12, 2, 0.5, 2, 0.01);
            }
            if (target == null || !target.isAlive() || cooldown > 0) return;
            double dist = distanceTo(target);
            switch (spec.power()) {
                case LEAP -> {
                    if (dist > 3 && dist < 10 && isOnGround()) {
                        Vec3d to = target.getPos().subtract(getPos()).normalize();
                        setVelocity(to.x * 1.0, 0.45, to.z * 1.0);
                        velocityModified = true;
                        cooldown = 60;
                    }
                }
                case BOLT, SUMMON -> {
                    if (dist < 16 && dist > 2.5 && canSee(target)) {
                        bolt(world, spec, target);
                        cooldown = 50;
                    }
                    if (spec.power() == Power.SUMMON && !summoned && getHealth() < getMaxHealth() / 2) {
                        summoned = true;
                        callHelp(world);
                    }
                }
                case BLINK -> {
                    if (dist > 6) {
                        world.spawnParticles(spec.particle(), getX(), getBodyY(0.5), getZ(), 30, 0.4, 0.8, 0.4, 0.2);
                        Vec3d near = target.getPos().add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2);
                        teleport(near.x, target.getY(), near.z, true);
                        playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1F, 1.2F);
                        cooldown = 80;
                    }
                }
                default -> {}
            }
        }

        /** Fantasma: flota hacia su presa atravesando el aire, sube y baja despacio y se desvanece al sol. true = desapareció. */
        public boolean haunt(ServerWorld world, LivingEntity target) {
            if (world.isDay() && world.isSkyVisible(getBlockPos())) {
                world.spawnParticles(ParticleTypes.SOUL, getX(), getBodyY(0.5), getZ(), 25, 0.3, 0.6, 0.3, 0.03);
                discard();
                return true;
            }
            Vec3d drift = new Vec3d(0, Math.sin(age * 0.08) * 0.01, 0);
            if (target != null) drift = drift.add(target.getEyePos().subtract(getPos()).normalize().multiply(0.035));
            setVelocity(getVelocity().multiply(0.9).add(drift));
            if (age % 10 == 0) world.spawnParticles(ParticleTypes.SOUL, getX(), getBodyY(0.3), getZ(), 1, 0.2, 0.3, 0.2, 0.01);
            return false;
        }

        /** Ataque propio de cada cuerpo: golpe al suelo (bruto), aullido de caza (acechador), red pegajosa (reptador),
         *  lluvia de chispas (flotante). Devuelve true si lo hizo. */
        public boolean signature(ServerWorld world, Spec spec, LivingEntity target) {
            double dist = distanceTo(target);
            boolean done = switch (spec.body()) {
                case BRUTE -> {
                    if (dist > 4.5 || !isOnGround()) yield false;
                    for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(4, 1, 4), e -> e != this && !(e instanceof Mob))) {
                        e.damage(world.getDamageSources().mobAttack(this), (float) spec.damage());
                        e.addVelocity(0, 0.6, 0);
                        e.velocityModified = true;
                    }
                    world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 6, 2, 0.1, 2, 0);
                    playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 1.2F, 0.8F);
                    yield true;
                }
                case STALKER -> {
                    for (Mob ally : world.getEntitiesByClass(Mob.class, getBoundingBox().expand(10), m -> m.getType() == getType()))
                        ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 120, 1));
                    playSound(SoundEvents.ENTITY_WOLF_HOWL, 1.2F, 1.1F);
                    yield true;
                }
                case CRAWLER -> {
                    if (dist > 10 || !canSee(target)) yield false;
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 3), this);
                    world.spawnParticles(ParticleTypes.ITEM_COBWEB, target.getX(), target.getY() + 0.5, target.getZ(), 30, 0.4, 0.4, 0.4, 0.05);
                    playSound(SoundEvents.ENTITY_SPIDER_STEP, 1.2F, 0.6F);
                    yield true;
                }
                case FLOATER -> {
                    if (dist > 14 || !canSee(target)) yield false;
                    for (int i = 0; i < 3; i++) {
                        double x = target.getX() + random.nextGaussian(), z = target.getZ() + random.nextGaussian();
                        world.spawnParticles(spec.particle(), x, target.getY() + 3, z, 15, 0.1, 1.5, 0.1, 0.02);
                    }
                    if (target.damage(world.getDamageSources().indirectMagic(this, this), (float) spec.damage() * 0.5F)) afflict(spec, this, target);
                    yield true;
                }
            };
            if (done) special = miniBoss(spec) ? 80 : 160;
            return done;
        }

        /** Rayo a distancia: línea de partículas y daño mágico + su efecto. */
        public void bolt(ServerWorld world, Spec spec, LivingEntity target) {
            Vec3d from = getEyePos(), to = target.getEyePos().subtract(0, 0.3, 0);
            Vec3d step = to.subtract(from);
            for (int i = 0; i <= 16; i++) {
                Vec3d p = from.add(step.multiply(i / 16.0));
                world.spawnParticles(spec.particle(), p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
            }
            DamageSource source = world.getDamageSources().indirectMagic(this, this);
            if (target.damage(source, (float) spec.damage() * 0.75F)) afflict(spec, this, target);
            playSound(SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1F, 1.3F);
        }

        /** Con media vida llama a dos criaturas de su dimensión que no sean como ella. */
        private void callHelp(ServerWorld world) {
            for (var entry : BY_DIMENSION.entrySet()) {
                if (!entry.getValue().contains(getType())) continue;
                for (EntityType<Mob> type : entry.getValue()) {
                    if (type == getType()) continue;
                    MobEntity helper = type.create(world);
                    if (helper == null) continue;
                    helper.refreshPositionAndAngles(getX() + random.nextGaussian(), getY(), getZ() + random.nextGaussian(), getYaw(), 0);
                    helper.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null);
                    helper.setTarget(getTarget());
                    world.spawnEntity(helper);
                }
            }
            world.spawnParticles(spec().particle(), getX(), getBodyY(0.5), getZ(), 40, 1, 1, 1, 0.1);
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return switch (spec().body()) {
                case STALKER -> SoundEvents.ENTITY_WOLF_GROWL;
                case BRUTE -> SoundEvents.ENTITY_RAVAGER_AMBIENT;
                case FLOATER -> SoundEvents.ENTITY_VEX_AMBIENT;
                case CRAWLER -> SoundEvents.ENTITY_SPIDER_AMBIENT;
            };
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return switch (spec().body()) {
                case STALKER -> SoundEvents.ENTITY_WOLF_HURT;
                case BRUTE -> SoundEvents.ENTITY_RAVAGER_HURT;
                case FLOATER -> SoundEvents.ENTITY_VEX_HURT;
                case CRAWLER -> SoundEvents.ENTITY_SPIDER_HURT;
            };
        }

        @Override
        protected SoundEvent getDeathSound() {
            return spec().body() == Body.BRUTE ? SoundEvents.ENTITY_RAVAGER_DEATH : spec().body() == Body.FLOATER ? SoundEvents.ENTITY_VEX_DEATH
                    : SoundEvents.ENTITY_SPIDER_DEATH;
        }

        @Override
        public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
            return spec().body() != Body.FLOATER && super.handleFallDamage(fallDistance, damageMultiplier, damageSource);
        }
    }
}
