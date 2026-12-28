package com.mimod.storage;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** Tubo de almacenamiento: une el terminal con cofres lejanos; se conecta solo a otros tubos, al terminal y a contenedores. */
public class StorageCableBlock extends ConnectingBlock {
    public static final MapCodec<StorageCableBlock> CODEC = createCodec(StorageCableBlock::new);

    public StorageCableBlock(Settings settings) {
        super(0.1875F, settings);
        BlockState state = getStateManager().getDefaultState();
        for (var property : FACING_PROPERTIES.values()) state = state.with(property, false);
        setDefaultState(state);
    }

    @Override
    protected MapCodec<? extends ConnectingBlock> getCodec() {
        return MapCodec.unit(this);
    }

    /** El tubo pasa por aquí: otro tubo, el terminal o un contenedor. */
    public static boolean connects(BlockView world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof StorageCableBlock || state.getBlock() instanceof StorageTerminalBlock
                || state.getBlock() instanceof StoragePortBlock
                || state.getBlock() instanceof Drawers.ControllerBlock
                || world.getBlockEntity(pos) instanceof BulkStorage
                || world.getBlockEntity(pos) instanceof LootableContainerBlockEntity;
    }

    public static BlockState withConnections(BlockView world, BlockPos pos, BlockState state) {
        for (Direction dir : Direction.values()) state = state.with(FACING_PROPERTIES.get(dir), connects(world, pos.offset(dir)));
        return state;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return withConnections(ctx.getWorld(), ctx.getBlockPos(), getDefaultState());
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return state.with(FACING_PROPERTIES.get(dir), connects(world, neighborPos));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }
}
