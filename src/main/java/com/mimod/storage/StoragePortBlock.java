package com.mimod.storage;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Importador y exportador de la red (idea de Refined Storage, código propio): miran a un contenedor que no forma parte de la red.
 * El importador mete su contenido en la red; el exportador saca de la red el objeto del filtro y lo deja en él.
 * Filtro: clic derecho con un objeto; agachado con la mano vacía lo borra. Sin filtro, el importador lo coge todo.
 */
public class StoragePortBlock extends BlockWithEntity {
    public static final DirectionProperty FACING = Properties.FACING;
    public static final int INTERVAL = 10, BATCH = 8;
    public final boolean exporter;

    public StoragePortBlock(boolean exporter, Settings settings) {
        super(settings);
        this.exporter = exporter;
        setDefaultState(getStateManager().getDefaultState().with(FACING, net.minecraft.util.math.Direction.NORTH));
    }

    @Override
    protected MapCodec<StoragePortBlock> getCodec() {
        return exporter ? Storage.EXPORTER_CODEC : Storage.IMPORTER_CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Mira al bloque sobre el que se colocó. */
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getSide().getOpposite());
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    /** ¿Algún puerto mira a esta posición? Entonces ese contenedor no es de la red. */
    public static boolean isTarget(BlockView world, BlockPos pos) {
        for (var dir : net.minecraft.util.math.Direction.values()) {
            BlockState state = world.getBlockState(pos.offset(dir));
            if (state.getBlock() instanceof StoragePortBlock && state.get(FACING) == dir.getOpposite()) return true;
        }
        return false;
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof PortEntity port)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!world.isClient) {
            port.filter = stack.copyWithCount(1);
            port.markDirty();
            player.sendMessage(Text.translatable("message.mimod.port_filter", stack.getName()), true);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof PortEntity port) {
            if (player.isSneaking()) {
                port.filter = ItemStack.EMPTY;
                port.markDirty();
            }
            player.sendMessage(port.filter.isEmpty() ? Text.translatable("message.mimod.port_no_filter")
                    : Text.translatable("message.mimod.port_filter", port.filter.getName()), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PortEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, Storage.PORT_ENTITY, PortEntity::tick);
    }

    /** Guarda el filtro y mueve objetos cada {@link #INTERVAL} ticks. */
    public static class PortEntity extends BlockEntity {
        public ItemStack filter = ItemStack.EMPTY;

        public PortEntity(BlockPos pos, BlockState state) {
            super(Storage.PORT_ENTITY, pos, state);
        }

        public static void tick(World world, BlockPos pos, BlockState state, PortEntity port) {
            if (world.getTime() % INTERVAL == pos.asLong() % INTERVAL) port.transfer();
        }

        /** Un paso de trabajo; devuelve cuántos objetos movió (para los tests). */
        public int transfer() {
            if (world == null || !(getCachedState().getBlock() instanceof StoragePortBlock block)) return 0;
            if (!(world.getBlockEntity(pos.offset(getCachedState().get(FACING))) instanceof Inventory target)) return 0;
            StorageNetwork network = StorageNetwork.scan(world, pos);
            if (network.containers() == 0) return 0;
            int moved = block.exporter ? export(network, target) : importFrom(network, target);
            if (moved > 0) target.markDirty();
            return moved;
        }

        private int importFrom(StorageNetwork network, Inventory target) {
            for (int i = 0; i < target.size(); i++) {
                ItemStack stack = target.getStack(i);
                if (stack.isEmpty() || !filter.isEmpty() && !ItemStack.areItemsAndComponentsEqual(stack, filter)) continue;
                ItemStack taken = stack.split(BATCH);
                ItemStack left = network.insert(taken);
                if (!left.isEmpty()) stack.increment(left.getCount());
                if (taken.getCount() > left.getCount()) return taken.getCount() - left.getCount();
            }
            return 0;
        }

        private int export(StorageNetwork network, Inventory target) {
            if (filter.isEmpty()) return 0;
            ItemStack taken = network.extract(filter, BATCH);
            if (taken.isEmpty()) return 0;
            int total = taken.getCount();
            for (int i = 0; i < target.size() && !taken.isEmpty(); i++) {
                ItemStack slot = target.getStack(i);
                if (slot.isEmpty() && target.isValid(i, taken)) {
                    target.setStack(i, taken);
                    taken = ItemStack.EMPTY;
                } else if (ItemStack.areItemsAndComponentsEqual(slot, taken)) {
                    int room = Math.min(taken.getCount(), Math.min(slot.getMaxCount(), target.getMaxCountPerStack()) - slot.getCount());
                    if (room > 0) {
                        slot.increment(room);
                        taken.decrement(room);
                    }
                }
            }
            if (!taken.isEmpty()) network.insert(taken); // no cabía: vuelve a la red
            return total - taken.getCount();
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            if (!filter.isEmpty()) nbt.put("Filter", filter.encode(registries));
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            filter = nbt.contains("Filter") ? ItemStack.fromNbtOrEmpty(registries, nbt.getCompound("Filter")) : ItemStack.EMPTY;
        }
    }
}
