package com.mimod.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

import java.util.List;
import java.util.Set;

/**
 * Fauna con manías propias (idea de Alex's Mobs): el mapache roba comida de los cofres y la lava antes de comérsela,
 * el pangolín se hace una bola acorazada si le pegas y el topo desentierra cosas y se esconde bajo tierra.
 */
public final class QuirkyFauna {
    public static final Wildlife.Traits RACCOON_TRAITS = new Wildlife.Traits(Set.of(Items.SWEET_BERRIES, Items.APPLE, Items.COD), false, true, false, false, true, 10, 0.3, 0);
    public static final Wildlife.Traits PANGOLIN_TRAITS = new Wildlife.Traits(Set.of(Items.SPIDER_EYE, Items.SWEET_BERRIES), false, false, false, false, false, 14, 0.18, 0);
    public static final Wildlife.Traits MOLE_TRAITS = new Wildlife.Traits(Set.of(Items.BEETROOT_SEEDS, Items.CARROT), false, true, false, false, false, 6, 0.22, 0);

    /** Mapache: busca comida en cofres cercanos y la lava en el agua antes de comérsela. */
    public static class Raccoon extends Wildlife.WildAnimal {
        public int washing;

        public Raccoon(EntityType<? extends Raccoon> type, World world) {
            super(type, world);
        }

        /** Saca una comida de un cofre o barril a 6 bloques. */
        public boolean steal() {
            if (!getMainHandStack().isEmpty()) return false;
            for (BlockPos p : BlockPos.iterateOutwards(getBlockPos(), 6, 2, 6)) {
                if (!(getWorld().getBlockEntity(p) instanceof Inventory inv)) continue;
                for (int i = 0; i < inv.size(); i++) {
                    ItemStack s = inv.getStack(i);
                    if (!s.contains(DataComponentTypes.FOOD)) continue;
                    equipStack(EquipmentSlot.MAINHAND, s.split(1));
                    inv.markDirty();
                    playSound(SoundEvents.BLOCK_BARREL_OPEN, 0.6F, 1.6F);
                    return true;
                }
            }
            return false;
        }

        /** Con comida en la mano: si toca agua la lava un rato y luego se la come. */
        public void wash() {
            if (getMainHandStack().isEmpty()) return;
            boolean water = isTouchingWater() || getWorld().getFluidState(getBlockPos()).isIn(FluidTags.WATER)
                    || getWorld().getFluidState(getBlockPos().down()).isIn(FluidTags.WATER);
            washing += water ? 10 : 1; // sin agua cerca acaba comiéndosela sucia, pero tarda
            if (getWorld() instanceof ServerWorld sw && water)
                sw.spawnParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 4, 0.2, 0.1, 0.2, 0.05);
            if (washing >= 60 && (water || washing >= 400)) {
                equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                hunger = 0;
                heal(4);
                washing = 0;
                playSound(SoundEvents.ENTITY_GENERIC_EAT, 0.8F, 1.3F);
            }
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (age % 10 == 0) wash();
            if (age % 200 == 0 && hunger > Wildlife.HUNGRY / 2) steal();
        }
    }

    /** Pangolín: al recibir un golpe se enrolla; enrollado casi no recibe daño ni se mueve. */
    public static class Pangolin extends Wildlife.WildAnimal {
        private static final TrackedData<Integer> ROLLED = DataTracker.registerData(Pangolin.class, TrackedDataHandlerRegistry.INTEGER);

        public Pangolin(EntityType<? extends Pangolin> type, World world) {
            super(type, world);
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            super.initDataTracker(builder);
            builder.add(ROLLED, 0);
        }

        public boolean rolled() {
            return dataTracker.get(ROLLED) > 0;
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (!getWorld().isClient && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                if (rolled()) amount *= 0.2F;
                dataTracker.set(ROLLED, 100);
            }
            return super.damage(source, amount);
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            int rolled = dataTracker.get(ROLLED);
            if (rolled > 0) {
                dataTracker.set(ROLLED, rolled - 1);
                getNavigation().stop();
                setVelocity(0, getVelocity().y, 0);
            }
        }
    }

    /** Topo: de vez en cuando desentierra algo; si un jugador se acerca, se esconde bajo tierra. */
    public static class Mole extends Wildlife.WildAnimal {
        public static final List<Item> FINDS = List.of(Items.FLINT, Items.CLAY_BALL, Items.BONE, Items.POTATO, Items.FLINT,
                Items.CLAY_BALL, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.EMERALD);
        public int hidden;

        public Mole(EntityType<? extends Mole> type, World world) {
            super(type, world);
        }

        public boolean diggable() {
            return getWorld().getBlockState(getBlockPos().down()).isIn(BlockTags.DIRT);
        }

        /** Desentierra un objeto (lo raro, más raro). */
        public boolean dig() {
            if (!diggable() || getWorld().isClient) return false;
            int roll = random.nextInt(FINDS.size() * FINDS.size());
            dropStack(new ItemStack(FINDS.get((int) Math.sqrt(roll))));
            if (getWorld() instanceof ServerWorld sw)
                sw.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIRT.getDefaultState()),
                        getX(), getY() + 0.1, getZ(), 12, 0.3, 0.1, 0.3, 0.1);
            playSound(SoundEvents.BLOCK_ROOTED_DIRT_BREAK, 0.8F, 1.0F);
            return true;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (hidden > 0 && --hidden == 0) setInvisible(false);
            if (age % 20 == 0 && hidden == 0 && diggable()) {
                PlayerEntity near = getWorld().getClosestPlayer(this, 4);
                if (near != null && !near.isSneaking() && !near.isCreative()) {
                    hidden = 100;
                    setInvisible(true);
                    getNavigation().stop();
                    dig();
                }
            }
            if (age % 1200 == 600 && random.nextInt(3) == 0) dig();
        }

        @Override
        public boolean isInvulnerable() {
            return hidden > 0 || super.isInvulnerable();
        }
    }

    public static final EntityType<Raccoon> RACCOON = Wildlife.animal("raccoon", Raccoon::new, RACCOON_TRAITS, 0.6F, 0.6F, 0x6A6A6A, 0x1E1E1E);
    public static final EntityType<Pangolin> PANGOLIN = Wildlife.animal("pangolin", Pangolin::new, PANGOLIN_TRAITS, 0.7F, 0.6F, 0x8A6A42, 0x4A3420);
    public static final EntityType<Mole> MOLE = Wildlife.animal("mole", Mole::new, MOLE_TRAITS, 0.5F, 0.4F, 0x2A2A30, 0xE8A0A8);

    private QuirkyFauna() {}

    public static void init() {
        FabricDefaultAttributeRegistry.register(RACCOON, Wildlife.attributes(RACCOON_TRAITS));
        FabricDefaultAttributeRegistry.register(PANGOLIN, Wildlife.attributes(PANGOLIN_TRAITS));
        FabricDefaultAttributeRegistry.register(MOLE, Wildlife.attributes(MOLE_TRAITS));
        Wildlife.spawn(RACCOON, s -> s.isIn(BlockTags.ANIMALS_SPAWNABLE_ON));
        Wildlife.spawn(PANGOLIN, s -> s.isIn(BlockTags.ANIMALS_SPAWNABLE_ON) || s.isOf(Blocks.COARSE_DIRT));
        Wildlife.spawn(MOLE, s -> s.isIn(BlockTags.DIRT));
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.includeByKey(BiomeKeys.SWAMP)),
                SpawnGroup.CREATURE, RACCOON, 5, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_SAVANNA).or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE)),
                SpawnGroup.CREATURE, PANGOLIN, 4, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.PLAINS, BiomeKeys.MEADOW, BiomeKeys.FLOWER_FOREST, BiomeKeys.SUNFLOWER_PLAINS),
                SpawnGroup.CREATURE, MOLE, 5, 1, 2);
    }
}
