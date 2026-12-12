package com.mimod.dusk;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.Map;
import java.util.function.Supplier;

/** Arbustos de bayas de mena (cobre, hierro), tendedero de secado y frasco de luciérnagas. */
public final class DuskFarm {
    private DuskFarm() {}

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static final Item COPPER_NUGGET = Registry.register(Registries.ITEM, id("copper_nugget"), new Item(new Item.Settings()));
    public static final Item JERKY = Registry.register(Registries.ITEM, id("jerky"), new Item(new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(7).saturationModifier(0.9F).build())));

    public static final OreBerryBush COPPER_BERRY_BUSH = block("copper_berry_bush", new OreBerryBush(() -> COPPER_NUGGET, bushSettings()));
    public static final OreBerryBush IRON_BERRY_BUSH = block("iron_berry_bush", new OreBerryBush(() -> Items.IRON_NUGGET, bushSettings()));
    public static final DryingRackBlock DRYING_RACK = block("drying_rack",
            new DryingRackBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.0F).nonOpaque()));
    public static final Block FIREFLY_JAR = Registry.register(Registries.BLOCK, id("firefly_jar"), new FireflyJarBlock(
            AbstractBlock.Settings.copy(Blocks.GLASS).strength(0.3F).luminance(s -> 15).nonOpaque()));
    public static final Item FIREFLY_JAR_ITEM = Registry.register(Registries.ITEM, id("firefly_jar"), new BlockItem(FIREFLY_JAR, new Item.Settings()));
    public static final BlockEntityType<RackEntity> RACK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("drying_rack"),
            BlockEntityType.Builder.create(RackEntity::new, DRYING_RACK).build());

    /** Qué se seca en el tendedero. */
    public static final Map<Item, Item> DRYING = Map.of(Items.BEEF, JERKY, Items.PORKCHOP, JERKY, Items.MUTTON, JERKY,
            Items.CHICKEN, JERKY, Items.RABBIT, JERKY, Items.ROTTEN_FLESH, Items.LEATHER, Items.KELP, Items.DRIED_KELP,
            Items.WET_SPONGE, Items.SPONGE);
    /** Ticks que tarda en secarse (un minuto). */
    public static final int DRY_TICKS = 1200;

    private static AbstractBlock.Settings bushSettings() {
        return AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).strength(0.5F).ticksRandomly();
    }

    public static void init() {}

    /** Arbusto de bayas de mena: crece mejor a oscuras (bajo los árboles o en cuevas); maduro, da pepitas al usarlo. */
    public static class OreBerryBush extends PlantBlock {
        public static final IntProperty AGE = Properties.AGE_3;
        private static final VoxelShape SMALL = Block.createCuboidShape(3, 0, 3, 13, 8, 13), BIG = Block.createCuboidShape(1, 0, 1, 15, 16, 15);
        private final Supplier<Item> drop;

        public OreBerryBush(Supplier<Item> drop, Settings settings) {
            super(settings);
            this.drop = drop;
            setDefaultState(getStateManager().getDefaultState().with(AGE, 0));
        }

        @Override
        protected MapCodec<? extends PlantBlock> getCodec() {
            return createCodec(s -> new OreBerryBush(drop, s));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(AGE);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return state.get(AGE) == 0 ? SMALL : BIG;
        }

        /** Sobre tierra, musgo o piedra. */
        @Override
        protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
            return floor.isSideSolidFullSquare(world, pos, net.minecraft.util.math.Direction.UP);
        }

        @Override
        protected boolean hasRandomTicks(BlockState state) {
            return state.get(AGE) < 3;
        }

        @Override
        protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            if (state.get(AGE) < 3 && random.nextInt(world.getLightLevel(pos) < 10 ? 3 : 10) == 0) {
                world.setBlockState(pos, state.with(AGE, state.get(AGE) + 1), Block.NOTIFY_LISTENERS);
            }
        }

        /** Recoge las bayas: de 1 a 3 pepitas y vuelve a la edad 1. Devuelve cuántas dio (0 si no estaba madura). */
        public int harvest(World world, BlockPos pos, BlockState state) {
            if (state.get(AGE) < 3) return 0;
            int count = 1 + world.random.nextInt(3);
            Block.dropStack(world, pos, new ItemStack(drop.get(), count));
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1F, 0.8F);
            world.setBlockState(pos, state.with(AGE, 1), Block.NOTIFY_LISTENERS);
            return count;
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (state.get(AGE) < 3) return ActionResult.PASS;
            if (!world.isClient) harvest(world, pos, state);
            return ActionResult.success(world.isClient);
        }
    }

    /** Tendedero: cuelga una pieza; pasado {@link #DRY_TICKS} se seca (carne → cecina, carne podrida → cuero…). */
    public static class DryingRackBlock extends BlockWithEntity {
        private static final VoxelShape SHAPE = Block.createCuboidShape(0, 0, 6, 16, 16, 10);
        private static final VoxelShape SHAPE_X = Block.createCuboidShape(6, 0, 0, 10, 16, 16);

        public DryingRackBlock(Settings settings) {
            super(settings);
            setDefaultState(getStateManager().getDefaultState().with(Properties.HORIZONTAL_FACING, net.minecraft.util.math.Direction.NORTH));
        }

        @Override
        protected MapCodec<DryingRackBlock> getCodec() {
            return createCodec(DryingRackBlock::new);
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(Properties.HORIZONTAL_FACING);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(Properties.HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return state.get(Properties.HORIZONTAL_FACING).getAxis() == net.minecraft.util.math.Direction.Axis.Z ? SHAPE : SHAPE_X;
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!(world.getBlockEntity(pos) instanceof RackEntity rack) || !rack.item.isEmpty() || !DRYING.containsKey(stack.getItem()))
                return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!world.isClient) {
                rack.hang(stack.copyWithCount(1));
                stack.decrementUnlessCreative(1, player);
            }
            return ItemActionResult.success(world.isClient);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!(world.getBlockEntity(pos) instanceof RackEntity rack) || rack.item.isEmpty()) return ActionResult.PASS;
            if (!world.isClient) {
                if (!player.giveItemStack(rack.item)) player.dropItem(rack.item, false);
                rack.hang(ItemStack.EMPTY);
            }
            return ActionResult.success(world.isClient);
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof RackEntity rack && !rack.item.isEmpty())
                Block.dropStack(world, pos, rack.item);
            super.onStateReplaced(state, world, pos, newState, moved);
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new RackEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : validateTicker(type, RACK_ENTITY, RackEntity::tick);
        }
    }

    public static class RackEntity extends BlockEntity {
        public ItemStack item = ItemStack.EMPTY;
        public int progress;

        public RackEntity(BlockPos pos, BlockState state) {
            super(RACK_ENTITY, pos, state);
        }

        public void hang(ItemStack stack) {
            item = stack;
            progress = 0;
            markDirty();
            if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }

        /** Avanza {@code ticks} el secado (los tests lo llaman directamente). */
        public void dry(int ticks) {
            Item result = DRYING.get(item.getItem());
            if (result == null) return;
            progress += ticks;
            if (progress >= DRY_TICKS) {
                hang(new ItemStack(result));
                if (world instanceof ServerWorld sw) sw.spawnParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0);
            }
        }

        public static void tick(World world, BlockPos pos, BlockState state, RackEntity rack) {
            if (!rack.item.isEmpty()) rack.dry(1);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            if (!item.isEmpty()) nbt.put("Item", item.encode(registries));
            nbt.putInt("Progress", progress);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            item = nbt.contains("Item") ? ItemStack.fromNbtOrEmpty(registries, nbt.getCompound("Item")) : ItemStack.EMPTY;
            progress = nbt.getInt("Progress");
        }

        @Override
        public net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket toUpdatePacket() {
            return net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket.create(this);
        }

        @Override
        public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
            return createNbt(registries);
        }
    }

    /** Frasco de luciérnagas: luz 15 y destellos. */
    public static class FireflyJarBlock extends Block {
        private static final VoxelShape SHAPE = Block.createCuboidShape(4, 0, 4, 12, 11, 12);

        public FireflyJarBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
            world.addParticle(ParticleTypes.GLOW, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.2 + random.nextDouble() * 0.4,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0, 0);
        }
    }

}
