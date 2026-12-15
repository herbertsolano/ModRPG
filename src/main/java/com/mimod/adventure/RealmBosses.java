package com.mimod.adventure;

import com.mimod.DragonRealmMod;
import com.mimod.entity.BigCreatures;
import com.mimod.entity.BossAbilities;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import com.mimod.nether.NetherMobs;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Jefes nuevos de las dimensiones que solo tenían uno: Reino del Dragón (Matriarca Dracónica, Heraldo de Escamas),
 * Abismo Sculk (Guardián del Eco, Tejedor Sculk) y Abismo Marino (Kraken Abisal). Tres fases por vida (más de 2/3, más de 1/3, el resto):
 * cada fase desbloquea un ataque nuevo y ataca más seguido. Salen de su trono ({@code world/Dungeons.REALM_THRONES}).
 */
public final class RealmBosses {
    private RealmBosses() {}

    public static final EntityType<RealmBoss> DRAGON_MATRIARCH = ModEntities.register("dragon_matriarch",
            EntityType.Builder.create(RealmBoss::new, SpawnGroup.MONSTER).dimensions(2.0F, 2.4F).maxTrackingRange(10).makeFireImmune(), 0x8A1E10, 0xF0B040);
    public static final EntityType<RealmBoss> SCALE_HERALD = ModEntities.register("scale_herald",
            EntityType.Builder.create(RealmBoss::new, SpawnGroup.MONSTER).dimensions(1.0F, 2.8F).maxTrackingRange(10).makeFireImmune(), 0x5A1A18, 0xE0C060);
    public static final EntityType<RealmBoss> ECHO_GUARDIAN = ModEntities.register("echo_guardian",
            EntityType.Builder.create(RealmBoss::new, SpawnGroup.MONSTER).dimensions(1.4F, 3.0F).maxTrackingRange(10), 0x0A2430, 0x40F0E0);
    public static final EntityType<RealmBoss> SCULK_WEAVER = ModEntities.register("sculk_weaver",
            EntityType.Builder.create(RealmBoss::new, SpawnGroup.MONSTER).dimensions(1.8F, 1.4F).maxTrackingRange(10), 0x0C1A26, 0x7AE0FF);
    public static final EntityType<RealmBoss> ABYSSAL_KRAKEN = ModEntities.register("abyssal_kraken",
            EntityType.Builder.create(RealmBoss::new, SpawnGroup.MONSTER).dimensions(2.4F, 2.6F).maxTrackingRange(10), 0x3A1040, 0x60FFD0);
    public static final List<EntityType<RealmBoss>> ALL = List.of(DRAGON_MATRIARCH, SCALE_HERALD, ECHO_GUARDIAN, SCULK_WEAVER, ABYSSAL_KRAKEN);

    /** Ticks entre ataques especiales en cada fase. */
    public static final int[] ATTACK_EVERY = {100, 75, 50};

    public static class RealmBoss extends NetherMobs.Brawler {
        private final BossBarSupport bossBar;
        private int cooldown = ATTACK_EVERY[0];

        public RealmBoss(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 150;
            boolean dragon = type == DRAGON_MATRIARCH || type == SCALE_HERALD;
            bossBar = new BossBarSupport(type.getTranslationKey(), dragon ? Formatting.GOLD : type == ABYSSAL_KRAKEN ? Formatting.DARK_PURPLE : Formatting.DARK_AQUA,
                    dragon ? BossBar.Color.RED : type == ABYSSAL_KRAKEN ? BossBar.Color.PURPLE : BossBar.Color.BLUE);
        }

        @Override
        protected void initGoals() {
            super.initGoals();
            // el kraken se queda en el fondo del mar en lugar de flotar a la superficie
            if (getType() == ABYSSAL_KRAKEN) goalSelector.clear(goal -> goal instanceof SwimGoal);
        }

        /** 0, 1 o 2 según la vida que le queda. */
        public int phase() {
            float f = getHealth() / getMaxHealth();
            return f > 2F / 3 ? 0 : f > 1F / 3 ? 1 : 2;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getBodyY(0.5), getZ(), 1, 0, 0, 0, 0);
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || --cooldown > 0) return;
            int phase = phase();
            cooldown = ATTACK_EVERY[phase];
            ability(world, random.nextInt(phase + 1), target);
        }

        /** Ataque especial {@code index} (0..2; cada fase desbloquea el siguiente). Devuelve cuántas criaturas alcanzó o invocó. */
        public int ability(ServerWorld world, int index, LivingEntity target) {
            EntityType<?> type = getType();
            if (type == DRAGON_MATRIARCH) return switch (index) {
                case 0 -> BigCreatures.breathe(world, this, getEyePos(), target.getEyePos().subtract(getEyePos()), 12, 8F, BigCreatures.Breath.FIRE);
                case 1 -> summon(world, "wyrmling", 2);
                default -> {
                    for (int i = 0; i < 3; i++) {
                        BossAbilities.dragonFireball(world, this, target.getPos().add(random.nextGaussian() * 3, 12, random.nextGaussian() * 3), target);
                    }
                    yield 3;
                }
            };
            if (type == SCALE_HERALD) return switch (index) {
                case 0 -> {
                    Vec3d dash = target.getPos().subtract(getPos()).normalize().multiply(1.6);
                    setVelocity(dash.x, 0.3, dash.z);
                    velocityModified = true;
                    yield hit(world, 4, 7F, p -> p.setOnFireFor(4));
                }
                case 1 -> {
                    int n = players(world, 7).size();
                    BossAbilities.shockwave(this, world, 7, 9F, 1.4, 0.6);
                    yield n;
                }
                default -> {
                    world.spawnParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 120, 4, 0.2, 4, 0.02);
                    yield hit(world, 8, 6F, p -> p.setOnFireFor(8));
                }
            };
            if (type == ECHO_GUARDIAN) return switch (index) {
                case 0 -> sonicBoom(world, target);
                case 1 -> {
                    int n = hit(world, 16, 0F, p -> p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 160, 0), this));
                    yield n + summon(world, "echo_crawler", 2);
                }
                default -> {
                    int n = 0;
                    for (PlayerEntity p : players(world, 18)) n += sonicBoom(world, p);
                    yield n;
                }
            };
            if (type == SCULK_WEAVER) return switch (index) {
                case 0 -> {
                    BlockPos feet = target.getBlockPos();
                    if (world.getBlockState(feet).isAir()) world.setBlockState(feet, Blocks.COBWEB.getDefaultState());
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1), this);
                    yield 1;
                }
                case 1 -> {
                    Vec3d behind = target.getPos().subtract(target.getRotationVector().multiply(2));
                    world.spawnParticles(ParticleTypes.SCULK_SOUL, getX(), getBodyY(0.5), getZ(), 30, 0.5, 1, 0.5, 0.05);
                    requestTeleport(behind.x, target.getY(), behind.z);
                    target.damage(getDamageSources().mobAttack(this), 8F);
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 1), this);
                    yield 1;
                }
                default -> {
                    int n = hit(world, 9, 4F, p -> {});
                    heal(5F * n);
                    world.spawnParticles(ParticleTypes.SCULK_CHARGE_POP, getX(), getBodyY(0.5), getZ(), 60, 4, 1, 4, 0.02);
                    yield n;
                }
            };
            // kraken abisal
            return switch (index) {
                case 0 -> {
                    world.spawnParticles(ParticleTypes.SQUID_INK, getX(), getBodyY(0.5), getZ(), 120, 5, 2, 5, 0.05);
                    yield hit(world, 10, 2F, p -> {
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0), this);
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1), this);
                    });
                }
                case 1 -> hit(world, 14, 5F, p -> {
                    Vec3d pull = getPos().subtract(p.getPos()).normalize().multiply(1.2);
                    p.setVelocity(pull.x, pull.y + 0.2, pull.z);
                    p.velocityModified = true;
                });
                default -> {
                    int n = players(world, 7).size();
                    BossAbilities.shockwave(this, world, 7, 10F, 1.6, 0.4);
                    world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY(), getZ(), 150, 4, 2, 4, 0.2);
                    yield n + summon(world, "minecraft:drowned", 3);
                }
            };
        }

        private List<PlayerEntity> players(ServerWorld world, double radius) {
            return world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(radius), p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
        }

        private int hit(ServerWorld world, double radius, float damage, java.util.function.Consumer<PlayerEntity> extra) {
            var players = players(world, radius);
            for (PlayerEntity p : players) {
                if (damage > 0) p.damage(getDamageSources().mobAttack(this), damage);
                extra.accept(p);
            }
            return players.size();
        }

        private int sonicBoom(ServerWorld world, LivingEntity target) {
            Vec3d from = getPos().add(0, 1.6, 0), dir = target.getEyePos().subtract(from);
            for (int i = 1; i < (int) dir.length() + 3; i++) {
                Vec3d p = from.add(dir.normalize().multiply(i));
                world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            playSound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 3F, 1F);
            target.damage(world.getDamageSources().sonicBoom(this), 10F);
            return 1;
        }

        private int summon(ServerWorld world, String id, int count) {
            BossBarSupport.summon(world, this, Registries.ENTITY_TYPE.get(id.contains(":") ? Identifier.of(id) : Identifier.of(DragonRealmMod.MOD_ID, id)), count);
            return count;
        }

        @Override public boolean isPushedByFluids() { return getType() != ABYSSAL_KRAKEN; }
        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
    }

    private static DefaultAttributeContainer.Builder attributes(double health, double damage, double armor, double speed) {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage).add(EntityAttributes.GENERIC_ARMOR, armor)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.95)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(DRAGON_MATRIARCH, attributes(700, 15, 14, 0.25));
        FabricDefaultAttributeRegistry.register(SCALE_HERALD, attributes(600, 16, 16, 0.3));
        FabricDefaultAttributeRegistry.register(ECHO_GUARDIAN, attributes(650, 14, 12, 0.26));
        FabricDefaultAttributeRegistry.register(SCULK_WEAVER, attributes(560, 12, 10, 0.32));
        FabricDefaultAttributeRegistry.register(ABYSSAL_KRAKEN, attributes(720, 15, 12, 0.3));
    }
}
