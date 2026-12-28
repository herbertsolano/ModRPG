package com.mimod.decor;

import com.mimod.block.EntityBlock;
import com.mimod.block.FacingBlock;
import com.mimod.block.ShapedBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.Generic3x3ContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/** Decoraciones con función: silla (sentarse), lámpara (se enciende), cesto (9 huecos) y chimenea (regenera cerca). */
public final class Decorations {
    private Decorations() {}

    public static final ChairBlock CHAIR = block("oak_chair", new ChairBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque()));
    public static final LampBlock LAMP = block("standing_lamp", new LampBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque()
            .luminance(s -> s.get(LampBlock.LIT) ? 15 : 0)));
    public static final BasketBlock BASKET = block("basket", new BasketBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque()));
    public static final FireplaceBlock FIREPLACE = block("fireplace", new FireplaceBlock(AbstractBlock.Settings.copy(Blocks.BRICKS)
            .luminance(s -> 15)));
    public static final List<Block> BLOCKS = List.of(CHAIR, LAMP, BASKET, FIREPLACE);

    public static final BlockEntityType<BasketEntity> BASKET_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("basket"),
            BlockEntityType.Builder.create(BasketEntity::new, BASKET).build());
    public static final EntityType<SeatEntity> SEAT = Registry.register(Registries.ENTITY_TYPE, id("seat"),
            EntityType.Builder.<SeatEntity>create(SeatEntity::new, SpawnGroup.MISC).dimensions(0.01F, 0.01F).disableSummon()
                    .maxTrackingRange(10).build());

    private static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void init() {
        SleepingBags.init();
        Supplies.init();
    }

    // ------------------------------------------------------------------ silla

    public static class ChairBlock extends FacingBlock {
        public ChairBlock(Settings settings) {
            super(settings, createCuboidShape(2, 0, 2, 14, 10, 14));
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient) return ActionResult.SUCCESS;
            return sit(world, pos, player) ? ActionResult.CONSUME : ActionResult.PASS;
        }
    }

    /** Sienta al jugador en la silla (un asiento invisible que desaparece al levantarse). */
    public static boolean sit(World world, BlockPos pos, PlayerEntity player) {
        if (player.hasVehicle() || !world.getEntitiesByClass(SeatEntity.class, new Box(pos), e -> true).isEmpty()) return false;
        SeatEntity seat = new SeatEntity(SEAT, world);
        seat.setPosition(pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5);
        world.spawnEntity(seat);
        return player.startRiding(seat, true);
    }

    public static class SeatEntity extends Entity {
        public SeatEntity(EntityType<?> type, World world) {
            super(type, world);
            noClip = true;
        }

        @Override
        public void tick() {
            super.tick();
            if (!getWorld().isClient && (!hasPassengers() || !(getWorld().getBlockState(getBlockPos()).getBlock() instanceof ChairBlock))) discard();
        }

        @Override protected void initDataTracker(DataTracker.Builder builder) {}
        @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
        @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
    }

    // ------------------------------------------------------------------ lámpara

    public static class LampBlock extends ShapedBlock {
        public static final BooleanProperty LIT = Properties.LIT;

        public LampBlock(Settings settings) {
            super(settings, createCuboidShape(4, 0, 4, 12, 16, 12));
            setDefaultState(getDefaultState().with(LIT, true));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            world.setBlockState(pos, state.cycle(LIT), Block.NOTIFY_ALL);
            world.playSound(player, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.5F, state.get(LIT) ? 0.5F : 0.6F);
            return ActionResult.success(world.isClient);
        }
    }

    // ------------------------------------------------------------------ cesto

    public static class BasketBlock extends EntityBlock {
        public BasketBlock(Settings settings) {
            super(settings, createCuboidShape(2, 0, 2, 14, 10, 14), BasketEntity::new);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient && world.getBlockEntity(pos) instanceof BasketEntity basket) player.openHandledScreen(basket);
            return ActionResult.success(world.isClient);
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            ItemScatterer.onStateReplaced(state, newState, world, pos);
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    public static class BasketEntity extends LootableContainerBlockEntity {
        private DefaultedList<ItemStack> items = DefaultedList.ofSize(9, ItemStack.EMPTY);

        public BasketEntity(BlockPos pos, BlockState state) {
            super(BASKET_ENTITY, pos, state);
        }

        @Override public int size() { return 9; }
        @Override protected DefaultedList<ItemStack> getHeldStacks() { return items; }
        @Override protected void setHeldStacks(DefaultedList<ItemStack> stacks) { items = stacks; }
        @Override protected Text getContainerName() { return Text.translatable("block.mimod.basket"); }

        /** Objetos que se ven dentro del cesto (los dibuja el cliente). */
        public List<ItemStack> shown() {
            return items.stream().filter(stack -> !stack.isEmpty()).toList();
        }

        @Override
        public void markDirty() {
            super.markDirty();
            if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }

        @Override
        public BlockEntityUpdateS2CPacket toUpdatePacket() {
            return BlockEntityUpdateS2CPacket.create(this);
        }

        @Override
        public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
            return createNbt(registries);
        }

        @Override
        protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
            return new Generic3x3ContainerScreenHandler(syncId, playerInventory, this);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            if (!writeLootTable(nbt)) Inventories.writeNbt(nbt, items, registries);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            items = DefaultedList.ofSize(9, ItemStack.EMPTY);
            if (!readLootTable(nbt)) Inventories.readNbt(nbt, items, registries);
        }
    }

    // ------------------------------------------------------------------ chimenea

    public static class FireplaceBlock extends FacingBlock {
        public static final int RADIUS = 6;

        public FireplaceBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
            world.scheduleBlockTick(pos, this, 40);
        }

        /** Cada 2 s: Regeneración I a los jugadores a menos de 6 bloques (descansar junto al fuego). */
        @Override
        protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            warm(world, pos);
            world.scheduleBlockTick(pos, this, 40);
        }

        public static void warm(World world, BlockPos pos) {
            for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, new Box(pos).expand(RADIUS), p -> true)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, true, true));
            }
        }

        @Override
        public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
            world.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.05, 0);
            if (random.nextInt(6) == 0) world.playSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                    SoundCategory.BLOCKS, 0.6F, 1F, false);
        }
    }
}
