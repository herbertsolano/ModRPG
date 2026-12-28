package com.mimod.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.EatGrassGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.FleeEntityGoal;
import net.minecraft.entity.ai.goal.FollowParentGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.MoveToTargetPosGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.BiomeKeys;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Fauna realista: ciervos, osos pardos, focas, monos y cocodrilos. Andan en manada, tienen hambre (los herbívoros
 * pastan o comen bayas; los depredadores cazan), huyen del jugador (agachado te dejan acercarte) y de sus depredadores.
 * El camello vanilla aparece solo en el desierto.
 */
public final class Wildlife {
    private Wildlife() {}

    /** Cómo se comporta cada especie. */
    public record Traits(Set<Item> food, boolean herd, boolean fleesPlayers, boolean aggressive, boolean eatsGrass, boolean eatsBerries,
                         double health, double speed, double damage) {}

    /** Hambre: sube cada tick; comer la baja a cero. Con hambre ≥ HUNGRY, los depredadores cazan. */
    public static final int HUNGRY = 2400;

    public static class WildAnimal extends AnimalEntity {
        public int hunger;
        private static final TrackedData<Boolean> SADDLED = DataTracker.registerData(
                WildAnimal.class, TrackedDataHandlerRegistry.BOOLEAN);
        /** Capibara domado: dueño y si está sentado. */
        public UUID friend;
        public boolean sitting;

        public WildAnimal(EntityType<? extends AnimalEntity> type, World world) {
            super(type, world);
            this.hunger = world.random.nextInt(HUNGRY);
        }

        /** Por tipo (initGoals corre dentro del constructor padre, antes que cualquier campo propio). */
        public Traits traits() {
            return TRAITS.get(getType());
        }

        public boolean isHungry() {
            return hunger >= HUNGRY;
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            super.initDataTracker(builder);
            builder.add(SADDLED, false);
        }

        /** Avestruz (rápida) y alce (aguanta golpes: da Resistencia al jinete) se montan con silla. */
        public boolean canBeSaddled() {
            return (getType() == OSTRICH || getType() == MOOSE) && !isBaby();
        }

        public boolean isSaddled() {
            return dataTracker.get(SADDLED);
        }

        public void setSaddled(boolean saddled) {
            dataTracker.set(SADDLED, saddled);
            if (saddled) setPersistent();
        }

        /** Domesticado: con silla o capibara con dueño. Ya no huye ni ataca al jugador. */
        public boolean isTamedByPlayer() {
            return isSaddled() || friend != null;
        }

        public PlayerEntity friendPlayer() {
            return friend == null ? null : getWorld().getPlayerByUuid(friend);
        }

        @Override
        public ActionResult interactMob(PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            boolean client = getWorld().isClient;
            if (canBeSaddled() && !isSaddled() && stack.isOf(Items.SADDLE)) {
                if (!client) {
                    setSaddled(true);
                    stack.decrementUnlessCreative(1, player);
                    playSound(SoundEvents.ENTITY_HORSE_SADDLE, 1F, 1F);
                }
                return ActionResult.success(client);
            }
            if (isSaddled() && stack.isEmpty() && !hasPassengers() && !player.isSneaking()) {
                if (!client) player.startRiding(this);
                return ActionResult.success(client);
            }
            if (getType() == CAPYBARA && friend == null && stack.isOf(Items.MELON_SLICE) && !isBaby()) {
                if (!client) {
                    stack.decrementUnlessCreative(1, player);
                    tame(player, random.nextInt(3) == 0);
                }
                return ActionResult.success(client);
            }
            if (getType() == CAPYBARA && player.getUuid().equals(friend) && stack.isEmpty()) {
                if (!client) {
                    sitting = !sitting;
                    getNavigation().stop();
                }
                return ActionResult.success(client);
            }
            return super.interactMob(player, hand);
        }

        /** Intenta domar al capibara; si {@code success}, se vuelve mascota del jugador. */
        public void tame(PlayerEntity player, boolean success) {
            if (success) {
                friend = player.getUuid();
                setPersistent();
                getNavigation().stop();
            }
            getWorld().sendEntityStatus(this, success ? (byte) 7 : (byte) 6);
        }

        @Override
        public void handleStatus(byte status) {
            if (status == 7 || status == 6) {
                var particle = status == 7 ? ParticleTypes.HEART : ParticleTypes.SMOKE;
                for (int i = 0; i < 7; i++) getWorld().addParticle(particle, getParticleX(1), getRandomBodyY() + 0.5, getParticleZ(1),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            } else super.handleStatus(status);
        }

        @Override
        public LivingEntity getControllingPassenger() {
            return isSaddled() && getFirstPassenger() instanceof PlayerEntity player ? player : null;
        }

        @Override
        protected void tickControlled(PlayerEntity rider, Vec3d input) {
            super.tickControlled(rider, input);
            setRotation(rider.getYaw(), rider.getPitch() * 0.5F);
            prevYaw = bodyYaw = headYaw = getYaw();
            if (getType() == MOOSE && !getWorld().isClient && age % 20 == 0) {
                rider.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.RESISTANCE, 40, 0, true, false));
            }
        }

        @Override
        protected Vec3d getControlledMovementInput(PlayerEntity rider, Vec3d input) {
            return new Vec3d(rider.sidewaysSpeed * 0.5, 0, rider.forwardSpeed < 0 ? rider.forwardSpeed * 0.3 : rider.forwardSpeed);
        }

        @Override
        protected float getSaddledSpeed(PlayerEntity rider) {
            return (float) getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) * (getType() == OSTRICH ? 1.15F : 1F);
        }

        @Override
        protected void dropInventory() {
            super.dropInventory();
            if (isSaddled()) dropItem(Items.SADDLE);
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (getType() != CAPYBARA || friend == null || age % 10 != 0) return;
            PlayerEntity owner = friendPlayer();
            if (owner == null || sitting) return;
            double d = squaredDistanceTo(owner);
            if (d > 24 * 24) refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), getYaw(), getPitch());
            else if (d > 5 * 5) getNavigation().startMovingTo(owner, 1.2);
            // Su calma contagia: cerca del dueño le da Regeneración suave cada 30 s.
            if (d < 8 * 8 && age % 600 == 0) owner.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.REGENERATION, 100, 0));
        }

        @Override
        public boolean canImmediatelyDespawn(double distanceSquared) {
            return !isTamedByPlayer() && super.canImmediatelyDespawn(distanceSquared);
        }

        /** Come: baja el hambre y cura un poco. */
        public void eat() {
            hunger = 0;
            heal(4F);
        }

        @Override
        protected void initGoals() {
            Traits traits = traits();
            goalSelector.add(0, new SwimGoal(this));
            if (traits.aggressive()) {
                goalSelector.add(1, new MeleeAttackGoal(this, 1.3, true));
                targetSelector.add(1, new RevengeGoal(this));
                targetSelector.add(2, new ActiveTargetGoal<>(this, LivingEntity.class, 20, true, false,
                        e -> isHungry() && !isTamedByPlayer() && isPrey(getType(), e.getType())));
            } else {
                goalSelector.add(1, new EscapeDangerGoal(this, 1.6));
                goalSelector.add(2, new FleeEntityGoal<>(this, LivingEntity.class, 10F, 1.2, 1.6,
                        e -> isPrey(e.getType(), getType())));
            }
            if (traits.fleesPlayers()) {
                goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 8F, 1.2, 1.6,
                        e -> !isTamedByPlayer() && !e.isSneaking() && !((PlayerEntity) e).isCreative() && !isTempting((PlayerEntity) e)));
            }
            goalSelector.add(3, new AnimalMateGoal(this, 1.0));
            goalSelector.add(4, new TemptGoal(this, 1.1, this::isBreedingItem, false));
            goalSelector.add(5, new FollowParentGoal(this, 1.1));
            if (traits.herd()) goalSelector.add(5, new HerdGoal(this));
            if (traits.eatsGrass()) goalSelector.add(6, new EatGrassGoal(this));
            if (traits.eatsBerries()) goalSelector.add(6, new EatBerriesGoal(this));
            goalSelector.add(7, new WanderAroundFarGoal(this, 1.0));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 6F));
            goalSelector.add(9, new LookAroundGoal(this));
        }

        private boolean isTempting(PlayerEntity player) {
            return isBreedingItem(player.getMainHandStack()) || isBreedingItem(player.getOffHandStack());
        }

        @Override
        public void tickMovement() {
            super.tickMovement();
            if (!getWorld().isClient && hunger < HUNGRY * 2) hunger++;
        }

        @Override
        public void onEatingGrass() {
            eat();
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living && !living.isAlive()) eat();
            return hit;
        }

        @Override
        public boolean isBreedingItem(ItemStack stack) {
            return traits().food().contains(stack.getItem());
        }

        @Override
        public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
            return (PassiveEntity) getType().create(world);
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putInt("Hunger", hunger);
            nbt.putBoolean("Saddled", isSaddled());
            if (friend != null) nbt.putUuid("Friend", friend);
            nbt.putBoolean("Sitting", sitting);
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            hunger = nbt.getInt("Hunger");
            setSaddled(nbt.getBoolean("Saddled"));
            friend = nbt.containsUuid("Friend") ? nbt.getUuid("Friend") : null;
            sitting = nbt.getBoolean("Sitting");
        }
    }

    /** Si se aleja más de 10 bloques de los suyos, vuelve hacia el centro de la manada. */
    public static class HerdGoal extends Goal {
        private final WildAnimal animal;
        private Vec3d center;

        public HerdGoal(WildAnimal animal) {
            this.animal = animal;
            setControls(EnumSet.of(Control.MOVE));
        }

        public static Vec3d herdCenter(WildAnimal animal) {
            List<WildAnimal> herd = animal.getWorld().getEntitiesByClass(WildAnimal.class, animal.getBoundingBox().expand(24),
                    a -> a != animal && a.getType() == animal.getType());
            if (herd.isEmpty()) return null;
            Vec3d sum = Vec3d.ZERO;
            for (WildAnimal a : herd) sum = sum.add(a.getPos());
            return sum.multiply(1.0 / herd.size());
        }

        @Override
        public boolean canStart() {
            if (animal.age % 20 != 0) return false;
            center = herdCenter(animal);
            return center != null && center.squaredDistanceTo(animal.getPos()) > 100;
        }

        @Override
        public void start() {
            animal.getNavigation().startMovingTo(center.x, center.y, center.z, 1.1);
        }

        @Override
        public boolean shouldContinue() {
            return !animal.getNavigation().isIdle() && center.squaredDistanceTo(animal.getPos()) > 25;
        }
    }

    /** Busca un arbusto de bayas maduro y se las come. */
    public static class EatBerriesGoal extends MoveToTargetPosGoal {
        private final WildAnimal animal;

        public EatBerriesGoal(WildAnimal animal) {
            super(animal, 1.0, 12, 2);
            this.animal = animal;
        }

        @Override
        public boolean canStart() {
            return animal.hunger > HUNGRY / 2 && super.canStart();
        }

        @Override
        protected boolean isTargetPos(WorldView world, BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            return state.isOf(Blocks.SWEET_BERRY_BUSH) && state.get(SweetBerryBushBlock.AGE) >= 2;
        }

        @Override
        public void tick() {
            super.tick();
            if (hasReached()) {
                World world = animal.getWorld();
                BlockState state = world.getBlockState(targetPos);
                if (isTargetPos(world, targetPos)) {
                    world.setBlockState(targetPos, state.with(SweetBerryBushBlock.AGE, 1), 2);
                    animal.eat();
                }
            }
        }
    }

    /** ¿{@code predator} caza a {@code prey}? */
    public static boolean isPrey(EntityType<?> predator, EntityType<?> prey) {
        if (predator == BROWN_BEAR) return prey == DEER || prey == EntityType.SALMON || prey == EntityType.COD || prey == EntityType.RABBIT;
        if (predator == CROCODILE) return prey == DEER || prey == MONKEY || prey == EntityType.CHICKEN || prey == EntityType.PIG
                || prey == EntityType.RABBIT || prey == EntityType.SHEEP || prey == CAPYBARA;
        if (predator == SEAL) return prey == EntityType.COD || prey == EntityType.SALMON;
        if (predator == EntityType.WOLF || predator == EntityType.POLAR_BEAR) return prey == DEER || prey == SEAL || prey == CAPYBARA || prey == OSTRICH;
        return false;
    }

    public static EntityType<WildAnimal> animal(String name, Traits traits, float width, float height, int egg1, int egg2) {
        return animal(name, WildAnimal::new, traits, width, height, egg1, egg2);
    }

    /** Animal con clase propia (comportamientos únicos, ver {@link QuirkyFauna}). */
    public static <T extends WildAnimal> EntityType<T> animal(String name, EntityType.EntityFactory<T> factory, Traits traits, float width, float height, int egg1, int egg2) {
        EntityType<T> type = ModEntities.register(name, EntityType.Builder.<T>create(factory, SpawnGroup.CREATURE)
                .dimensions(width, height).maxTrackingRange(10), egg1, egg2);
        TRAITS.put(type, traits);
        return type;
    }

    private static final Map<EntityType<?>, Traits> TRAITS = new HashMap<>();

    public static final Traits DEER_TRAITS = new Traits(Set.of(Items.WHEAT, Items.APPLE), true, true, false, true, false, 14, 0.3, 0);
    public static final Traits BEAR_TRAITS = new Traits(Set.of(Items.SWEET_BERRIES, Items.SALMON, Items.HONEY_BOTTLE), false, false, true, false, true, 36, 0.27, 6);
    public static final Traits SEAL_TRAITS = new Traits(Set.of(Items.COD, Items.SALMON), true, true, false, false, false, 16, 0.2, 0);
    public static final Traits MONKEY_TRAITS = new Traits(Set.of(Items.MELON_SLICE, Items.APPLE, Items.COCOA_BEANS), true, true, false, false, true, 10, 0.32, 0);
    public static final Traits CROCODILE_TRAITS = new Traits(Set.of(Items.CHICKEN, Items.BEEF, Items.PORKCHOP), false, false, true, false, false, 30, 0.22, 7);

    public static final EntityType<WildAnimal> DEER = animal("deer", DEER_TRAITS, 0.9F, 1.6F, 0x8A5A32, 0xE8D8B8);
    public static final EntityType<WildAnimal> BROWN_BEAR = animal("brown_bear", BEAR_TRAITS, 1.3F, 1.3F, 0x5A3A20, 0x2A1A10);
    public static final EntityType<WildAnimal> SEAL = animal("seal", SEAL_TRAITS, 0.9F, 0.6F, 0x7A8088, 0x3A3E44);
    public static final EntityType<WildAnimal> MONKEY = animal("monkey", MONKEY_TRAITS, 0.6F, 0.9F, 0x6A4628, 0xD8B890);
    public static final EntityType<WildAnimal> CROCODILE = animal("crocodile", CROCODILE_TRAITS, 1.2F, 0.6F, 0x3A5A28, 0xA8B060);
    public static final Traits BOAR_TRAITS = new Traits(Set.of(Items.CARROT, Items.POTATO, Items.BEETROOT), true, false, true, false, true, 20, 0.28, 4);
    public static final Traits OSTRICH_TRAITS = new Traits(Set.of(Items.WHEAT_SEEDS, Items.MELON_SEEDS), true, true, false, true, false, 16, 0.38, 0);
    public static final Traits MOOSE_TRAITS = new Traits(Set.of(Items.WHEAT, Items.KELP), false, false, true, true, false, 40, 0.24, 7);
    public static final Traits CAPYBARA_TRAITS = new Traits(Set.of(Items.MELON_SLICE, Items.SUGAR_CANE, Items.APPLE), true, false, false, true, false, 14, 0.22, 0);
    public static final EntityType<WildAnimal> BOAR = animal("boar", BOAR_TRAITS, 0.9F, 0.9F, 0x5A3E2A, 0xD8D0C0);
    public static final EntityType<WildAnimal> OSTRICH = animal("ostrich", OSTRICH_TRAITS, 0.8F, 2.0F, 0x2A2420, 0xF0E8E0);
    public static final EntityType<WildAnimal> MOOSE = animal("moose", MOOSE_TRAITS, 1.3F, 2.1F, 0x4A3020, 0xC8B080);
    public static final EntityType<WildAnimal> CAPYBARA = animal("capybara", CAPYBARA_TRAITS, 0.8F, 0.8F, 0x9A6A40, 0x5A3A22);
    public static final List<EntityType<WildAnimal>> ALL = List.of(DEER, BROWN_BEAR, SEAL, MONKEY, CROCODILE, BOAR, OSTRICH, MOOSE, CAPYBARA);

    public static DefaultAttributeContainer.Builder attributes(Traits t) {
        var builder = AnimalEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, t.health())
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, t.speed()).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24);
        if (t.aggressive()) builder.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, t.damage());
        return builder;
    }

    public static <T extends WildAnimal> void spawn(EntityType<T> type, Predicate<BlockState> ground) {
        SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t, world, reason, pos, random) -> ground.test(world.getBlockState(pos.down())));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(DEER, attributes(DEER_TRAITS));
        FabricDefaultAttributeRegistry.register(BROWN_BEAR, attributes(BEAR_TRAITS));
        FabricDefaultAttributeRegistry.register(SEAL, attributes(SEAL_TRAITS));
        FabricDefaultAttributeRegistry.register(MONKEY, attributes(MONKEY_TRAITS));
        FabricDefaultAttributeRegistry.register(CROCODILE, attributes(CROCODILE_TRAITS));
        FabricDefaultAttributeRegistry.register(BOAR, attributes(BOAR_TRAITS));
        FabricDefaultAttributeRegistry.register(OSTRICH, attributes(OSTRICH_TRAITS).add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0));
        FabricDefaultAttributeRegistry.register(MOOSE, attributes(MOOSE_TRAITS).add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6));
        FabricDefaultAttributeRegistry.register(CAPYBARA, attributes(CAPYBARA_TRAITS));
        Predicate<BlockState> grass = s -> s.isIn(BlockTags.ANIMALS_SPAWNABLE_ON);
        spawn(DEER, grass);
        spawn(BROWN_BEAR, grass);
        spawn(MONKEY, grass);
        spawn(BOAR, grass);
        spawn(OSTRICH, grass);
        spawn(MOOSE, s -> grass.test(s) || s.isOf(Blocks.SNOW_BLOCK) || s.isOf(Blocks.PODZOL));
        spawn(CAPYBARA, s -> grass.test(s) || s.isOf(Blocks.MUD) || s.isOf(Blocks.DIRT));
        spawn(SEAL, s -> s.isOf(Blocks.SNOW_BLOCK) || s.isOf(Blocks.SAND) || s.isOf(Blocks.GRAVEL) || s.isIn(BlockTags.ICE) || grass.test(s));
        spawn(CROCODILE, s -> grass.test(s) || s.isOf(Blocks.MUD) || s.isOf(Blocks.MUDDY_MANGROVE_ROOTS) || s.isOf(Blocks.DIRT));
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_TAIGA)),
                SpawnGroup.CREATURE, DEER, 10, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_TAIGA).or(BiomeSelectors.includeByKey(BiomeKeys.DARK_FOREST,
                BiomeKeys.OLD_GROWTH_BIRCH_FOREST)), SpawnGroup.CREATURE, BROWN_BEAR, 4, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_BEACH, BiomeKeys.FROZEN_RIVER, BiomeKeys.FROZEN_OCEAN,
                BiomeKeys.DEEP_FROZEN_OCEAN, BiomeKeys.ICE_SPIKES), SpawnGroup.CREATURE, SEAL, 10, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_JUNGLE), SpawnGroup.CREATURE, MONKEY, 12, 3, 5);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP), SpawnGroup.CREATURE, CROCODILE, 6, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.DESERT), SpawnGroup.CREATURE, EntityType.CAMEL, 2, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_TAIGA)), SpawnGroup.CREATURE, BOAR, 6, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_SAVANNA), SpawnGroup.CREATURE, OSTRICH, 10, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_TAIGA).or(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS)),
                SpawnGroup.CREATURE, MOOSE, 4, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP, BiomeKeys.RIVER, BiomeKeys.JUNGLE),
                SpawnGroup.CREATURE, CAPYBARA, 8, 2, 4);
    }
}
