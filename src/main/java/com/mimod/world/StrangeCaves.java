package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Cuevas raras del mundo normal (idea de Alex's Caves): imantadas (frías), tóxicas (secas) y primitivas (cálidas).
 * Cada una tiene su roca, su mena, su criatura ({@link com.mimod.entity.DimensionMobs}) y su objeto. JSON: tools/gen_caves.py.
 */
public final class StrangeCaves {
    private StrangeCaves() {}

    public static final RegistryKey<Biome> MAGNETIC = biome("magnetic_caves"), TOXIC = biome("toxic_caves"), PRIMAL = biome("primal_caves");
    public static final List<RegistryKey<Biome>> ALL = List.of(MAGNETIC, TOXIC, PRIMAL);

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static RegistryKey<Biome> biome(String name) {
        return RegistryKey.of(RegistryKeys.BIOME, id(name));
    }

    // ---------------------------------------------------------------- bloques y objetos
    private static AbstractBlock.Settings rock(int light) {
        return AbstractBlock.Settings.create().strength(1.5F, 6).requiresTool().sounds(BlockSoundGroup.DEEPSLATE).luminance(s -> light);
    }

    public static final Block MAGNETITE = block("magnetite", new Block(rock(0)));
    public static final Block MAGNETITE_ORE = block("magnetite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(1, 4), rock(3).strength(3, 3)));
    public static final Block TOXIC_ROCK = block("toxic_rock", new ToxicBlock(rock(4)));
    public static final Block TOXIC_ORE = block("toxic_ore", new ExperienceDroppingBlock(UniformIntProvider.create(1, 4), rock(9).strength(3, 3)));
    public static final Block AMBER_ORE = block("amber_ore", new ExperienceDroppingBlock(UniformIntProvider.create(2, 5), rock(5).strength(3, 3)));

    public static final Item MAGNETITE_SHARD = item("magnetite_shard", new Item(new Item.Settings()));
    public static final Item TOXIC_CRYSTAL = item("toxic_crystal", new Item(new Item.Settings()));
    public static final Item AMBER = item("amber", new Item(new Item.Settings()));
    public static final Item MAGNETIC_GAUNTLET = item("magnetic_gauntlet", new GauntletItem(new Item.Settings().maxDamage(250)));
    public static final Item TOXIC_FLASK = item("toxic_flask", new FlaskItem(new Item.Settings().maxCount(16)));

    private static Block block(String name, Block block) {
        Registry.register(Registries.BLOCK, id(name), block);
        item(name, new BlockItem(block, new Item.Settings()));
        return block;
    }

    private static Item item(String name, Item item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    public static List<Item> items() {
        return List.of(MAGNETITE.asItem(), MAGNETITE_ORE.asItem(), MAGNETITE_SHARD, MAGNETIC_GAUNTLET, TOXIC_ROCK.asItem(), TOXIC_ORE.asItem(),
                TOXIC_CRYSTAL, TOXIC_FLASK, AMBER_ORE.asItem(), AMBER, com.mimod.entity.Mounts.RAPTOR_EGG);
    }

    /** Roca tóxica: envenena a quien la pisa sin botas (agachado no pasa nada). Los monstruos son inmunes. */
    public static class ToxicBlock extends Block {
        public ToxicBlock(Settings settings) {
            super(settings);
        }

        @Override
        public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
            if (!world.isClient && entity instanceof LivingEntity living && !(entity instanceof Monster) && !living.bypassesSteppingEffects()
                    && living.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET).isEmpty() && !living.hasStatusEffect(StatusEffects.POISON))
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60));
            super.onSteppedOn(world, pos, state, entity);
        }
    }

    // ---------------------------------------------------------------- objetos con uso
    public static final double GAUNTLET_RANGE = 12;

    /** Guantelete imantado: atrae objetos y monstruos; agachado, los empuja lejos. */
    public static class GauntletItem extends Item {
        public GauntletItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            if (world instanceof ServerWorld sw) {
                pulse(sw, player, player.isSneaking());
                stack.damage(1, player, LivingEntity.getSlotForHand(hand));
                player.getItemCooldownManager().set(this, 60);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable(getTranslationKey() + ".desc").formatted(Formatting.GRAY));
        }
    }

    /** Pulso magnético alrededor del jugador; devuelve cuántas entidades movió. */
    public static int pulse(ServerWorld world, PlayerEntity player, boolean push) {
        int moved = 0;
        for (Entity e : world.getOtherEntities(player, player.getBoundingBox().expand(GAUNTLET_RANGE),
                e -> e instanceof ItemEntity || e instanceof Monster && e instanceof LivingEntity)) {
            Vec3d away = e.getPos().subtract(player.getPos());
            double distance = Math.max(1, away.length());
            Vec3d direction = away.multiply(1 / distance);
            double force = push ? 1.6 * (1 - distance / (GAUNTLET_RANGE * 2)) : -Math.min(1.4, distance * 0.16);
            if (e instanceof LivingEntity living)
                force *= 1 - living.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
            e.setVelocity(direction.x * force, 0.25, direction.z * force);
            e.velocityModified = true;
            moved++;
        }
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getBodyY(0.5), player.getZ(), 40, 1.5, 0.8, 1.5, 0.3);
        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.8F, push ? 0.7F : 1.5F);
        return moved;
    }

    /** Frasco tóxico: deja una nube venenosa donde miras (hasta 16 bloques). */
    public static class FlaskItem extends Item {
        public FlaskItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            if (!world.isClient) {
                HitResult hit = player.raycast(16, 1, false);
                cloud(world, player, hit.getPos());
                stack.decrementUnlessCreative(1, player);
                player.getItemCooldownManager().set(this, 30);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable(getTranslationKey() + ".desc").formatted(Formatting.GRAY));
        }
    }

    public static AreaEffectCloudEntity cloud(World world, LivingEntity owner, Vec3d pos) {
        AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, pos.x, pos.y, pos.z);
        cloud.setOwner(owner);
        cloud.setRadius(3.5F);
        cloud.setDuration(160);
        cloud.setWaitTime(5);
        cloud.setRadiusGrowth(-0.01F);
        cloud.addEffect(new StatusEffectInstance(StatusEffects.POISON, 120, 1));
        cloud.addEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 160, 0));
        world.spawnEntity(cloud);
        world.playSound(null, BlockPos.ofFloored(pos), SoundEvents.ENTITY_SPLASH_POTION_BREAK, SoundCategory.PLAYERS, 1, 0.8F);
        return cloud;
    }

    // ---------------------------------------------------------------- generación
    /** Cubre de {@code rock} la piedra que da al aire y pone menas y, encima, a veces {@code plant}. */
    public record PatchConfig(BlockState rock, BlockState ore, List<BlockState> plants) implements FeatureConfig {
        public static final Codec<PatchConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("rock").forGetter(PatchConfig::rock), BlockState.CODEC.fieldOf("ore").forGetter(PatchConfig::ore),
                BlockState.CODEC.listOf().optionalFieldOf("plants", List.of()).forGetter(PatchConfig::plants)).apply(i, PatchConfig::new));
    }

    public static class PatchFeature extends Feature<PatchConfig> {
        public PatchFeature() {
            super(PatchConfig.CODEC);
        }

        @Override
        public boolean generate(FeatureContext<PatchConfig> context) {
            return patch(context.getWorld(), context.getOrigin(), context.getRandom(), context.getConfig(), 6) > 0;
        }
    }

    public static final Feature<PatchConfig> PATCH = Registry.register(Registries.FEATURE, id("cave_patch"), new PatchFeature());

    public static int patch(StructureWorldAccess world, BlockPos origin, Random random, PatchConfig config, int radius) {
        if (!world.getBlockState(origin).isAir()) return 0;
        int placed = 0;
        for (BlockPos p : BlockPos.iterate(origin.add(-radius, -radius, -radius), origin.add(radius, radius, radius))) {
            double d = p.getSquaredDistance(origin);
            if (d > radius * radius || d > (radius - 1) * (radius - 1) && random.nextBoolean()) continue;
            if (!world.getBlockState(p).isIn(BlockTags.BASE_STONE_OVERWORLD) || !exposed(world, p)) continue;
            world.setBlockState(p, random.nextInt(18) == 0 ? config.ore() : config.rock(), Block.NOTIFY_LISTENERS);
            placed++;
            BlockPos up = p.up();
            if (!config.plants().isEmpty() && random.nextInt(4) == 0 && world.getBlockState(up).isAir()) {
                BlockState plant = config.plants().get(random.nextInt(config.plants().size()));
                if (plant.canPlaceAt(world, up)) world.setBlockState(up, plant, Block.NOTIFY_LISTENERS);
            }
        }
        return placed;
    }

    private static boolean exposed(StructureWorldAccess world, BlockPos pos) {
        for (Direction d : Direction.values()) if (world.getBlockState(pos.offset(d)).isAir()) return true;
        return false;
    }

    /** Añade los tres biomas a los puntos del ruido, junto a las cuevas frondosas de vanilla (mismas profundidades). */
    public static void addTo(RegistryKey<Biome> biome, Consumer<Pair<MultiNoiseUtil.NoiseHypercube, RegistryKey<Biome>>> parameters) {
        if (biome != BiomeKeys.LUSH_CAVES) return;
        var any = MultiNoiseUtil.ParameterRange.of(-1, 1);
        var depth = MultiNoiseUtil.ParameterRange.of(0.2F, 0.9F);
        var low = MultiNoiseUtil.ParameterRange.of(-1, -0.6F);
        parameters.accept(Pair.of(MultiNoiseUtil.createNoiseHypercube(low, any, any, any, depth, any, 0), MAGNETIC));
        parameters.accept(Pair.of(MultiNoiseUtil.createNoiseHypercube(any, low, any, any, depth, any, 0), TOXIC));
        parameters.accept(Pair.of(MultiNoiseUtil.createNoiseHypercube(MultiNoiseUtil.ParameterRange.of(0.6F, 1), any, any, any, depth, any, 0), PRIMAL));
    }

    public static void init() {}
}
