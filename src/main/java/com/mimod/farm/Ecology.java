package com.mimod.farm;

import com.mimod.DragonRealmMod;
import com.mimod.entity.Wildlife;
import com.mimod.entity.Wildlife.WildAnimal;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TranslucentBlock;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.PlacedFeature;

import java.util.List;
import java.util.Set;

/** Ecología del mundo normal (ideas de Ecologics): cocoteros y cangrejo cocotero, arces con jarabe, conchas, hielo fino e higo chumbo. */
public final class Ecology {
    private Ecology() {}

    static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    static <T extends Block> T block(String name, T block, boolean item) {
        Registry.register(Registries.BLOCK, id(name), block);
        if (item) Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    static Item item(String name, Item item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    static Item food(String name, int nutrition, float saturation, Item remainder) {
        FoodComponent.Builder food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (remainder != null) food.usingConvertsTo(remainder);
        return item(name, new Item(new Item.Settings().food(food.build()).maxCount(remainder == null ? 64 : 16)));
    }

    // ---------------------------------------------------------------- bloques
    /** Coco: cuelga bajo las hojas o el tronco; se cae si no tiene nada encima. */
    public static class CoconutBlock extends Block {
        static final VoxelShape SHAPE = Block.createCuboidShape(4, 6, 4, 12, 16, 12);

        public CoconutBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends Block> getCodec() {
            return createCodec(CoconutBlock::new);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
            return world.getBlockState(pos.up()).isSideSolidFullSquare(world, pos.up(), Direction.DOWN)
                    || world.getBlockState(pos.up()).getBlock() instanceof LeavesBlock;
        }

        @Override
        protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor, net.minecraft.world.WorldAccess world,
                                                       BlockPos pos, BlockPos neighborPos) {
            return direction == Direction.UP && !canPlaceAt(state, world, pos) ? Blocks.AIR.getDefaultState()
                    : super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
        }
    }

    /** Concha: adorno plano en la arena de la playa. */
    public static class ShellBlock extends Block {
        static final VoxelShape SHAPE = Block.createCuboidShape(4, 0, 4, 12, 2, 12);

        public ShellBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends Block> getCodec() {
            return createCodec(ShellBlock::new);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
            return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
        }
    }

    /** Hielo fino: se rompe poco después de pisarlo (agachado no) y deja agua. */
    public static class ThinIceBlock extends TranslucentBlock {
        public ThinIceBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends TranslucentBlock> getCodec() {
            return createCodec(ThinIceBlock::new);
        }

        @Override
        public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
            if (!world.isClient && !entity.bypassesSteppingEffects() && !world.getBlockTickScheduler().isQueued(pos, this))
                world.scheduleBlockTick(pos, this, 12);
            super.onSteppedOn(world, pos, state, entity);
        }

        @Override
        protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            crack(world, pos);
        }

        public static void crack(World world, BlockPos pos) {
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 0.8F, 1.4F);
            world.setBlockState(pos, Blocks.WATER.getDefaultState());
        }
    }

    /** Con un frasco de cristal sobre un tronco de arce ({@link Farming#MAPLE_LOG}) se saca jarabe un tercio de las veces. */
    public static boolean tap(World world, BlockPos pos, PlayerEntity player, ItemStack bottle) {
        world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.7F, 1.2F);
        if (world.random.nextInt(3) != 0) return false;
        bottle.decrementUnlessCreative(1, player);
        if (!player.getInventory().insertStack(new ItemStack(MAPLE_SYRUP))) player.dropItem(new ItemStack(MAPLE_SYRUP), false);
        return true;
    }

    public static final CoconutBlock COCONUT = block("coconut", new CoconutBlock(AbstractBlock.Settings.copy(Blocks.MELON).strength(0.6F).nonOpaque()), true);
    public static final ShellBlock SEASHELL = block("seashell", new ShellBlock(AbstractBlock.Settings.copy(Blocks.BONE_BLOCK).strength(0.2F).noCollision().nonOpaque()), true);
    public static final ThinIceBlock THIN_ICE = block("thin_ice", new ThinIceBlock(AbstractBlock.Settings.copy(Blocks.ICE).strength(0.1F).dropsNothing()), true);

    // ---------------------------------------------------------------- objetos
    public static final Item COCONUT_SLICE = food("coconut_slice", 3, 0.4F, null);
    public static final Item MAPLE_SYRUP = food("maple_syrup", 4, 0.5F, Items.GLASS_BOTTLE);
    public static final Item PANCAKES = food("pancakes", 9, 0.9F, null);
    public static final Item CRAB_MEAT = food("crab_meat", 2, 0.2F, null);
    public static final Item COOKED_CRAB = food("cooked_crab", 6, 0.7F, null);
    public static final Item CRAB_CLAW = item("crab_claw", new Item(new Item.Settings()));
    public static final Item PRICKLY_PEAR = food("prickly_pear", 2, 0.3F, null);
    public static final Item COOKED_PRICKLY_PEAR = food("cooked_prickly_pear", 5, 0.6F, null);

    // ---------------------------------------------------------------- fauna
    public static final Wildlife.Traits CRAB_TRAITS = new Wildlife.Traits(Set.of(COCONUT_SLICE.asItem(), Items.COD), false, false, false, false, false, 12, 0.22, 3);
    public static final EntityType<WildAnimal> COCONUT_CRAB = Wildlife.animal("coconut_crab", CRAB_TRAITS, 0.9F, 0.5F, 0xC0402A, 0x6A3A2A);

    static RegistryKey<PlacedFeature> placed(String name) {
        return RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(name));
    }

    public static List<Item> items() {
        return List.of(COCONUT.asItem(), COCONUT_SLICE, SEASHELL.asItem(), CRAB_MEAT, COOKED_CRAB, CRAB_CLAW, MAPLE_SYRUP, PANCAKES, THIN_ICE.asItem(), PRICKLY_PEAR, COOKED_PRICKLY_PEAR);
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(COCONUT_CRAB, Wildlife.attributes(CRAB_TRAITS));
        Wildlife.spawn(COCONUT_CRAB, s -> s.isOf(Blocks.SAND) || s.isIn(net.minecraft.registry.tag.BlockTags.ANIMALS_SPAWNABLE_ON));
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.BEACH), SpawnGroup.CREATURE, COCONUT_CRAB, 6, 1, 2);
        // ardillas y pingüinos del Bosque del Ocaso también en el mundo normal
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_FOREST), SpawnGroup.CREATURE, com.mimod.dusk.DuskFauna.SQUIRREL, 6, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS, BiomeKeys.ICE_SPIKES, BiomeKeys.SNOWY_BEACH),
                SpawnGroup.CREATURE, com.mimod.dusk.DuskFauna.PENGUIN, 5, 2, 4);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.BEACH), GenerationStep.Feature.VEGETAL_DECORATION, placed("palm_tree"));
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.BEACH, BiomeKeys.SNOWY_BEACH), GenerationStep.Feature.VEGETAL_DECORATION,
                placed("seashells"));
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.GLASS_BOTTLE) || !world.getBlockState(hit.getBlockPos()).isOf(Farming.MAPLE_LOG)) return net.minecraft.util.ActionResult.PASS;
            if (!world.isClient) tap(world, hit.getBlockPos(), player, stack);
            return net.minecraft.util.ActionResult.success(world.isClient);
        });
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.FROZEN_RIVER, BiomeKeys.SNOWY_PLAINS, BiomeKeys.SNOWY_TAIGA, BiomeKeys.ICE_SPIKES),
                GenerationStep.Feature.TOP_LAYER_MODIFICATION, placed("thin_ice"));
        // higo chumbo al romper un cactus
        RegistryKey<net.minecraft.loot.LootTable> cactus = Blocks.CACTUS.getLootTableKey();
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
            if (key.equals(cactus) && source.isBuiltin())
                builder.pool(LootPool.builder().with(ItemEntry.builder(PRICKLY_PEAR)).conditionally(RandomChanceLootCondition.builder(0.25F)));
        });
    }
}
