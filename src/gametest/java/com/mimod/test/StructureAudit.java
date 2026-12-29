package com.mimod.test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mimod.DragonRealmMod;
import com.mimod.world.Dungeons;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.EmptyBlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.tick.EmptyTickSchedulers;

/** Mira una plantilla de estructura como si ya estuviera construida, sin tocar el mundo de pruebas. */
final class StructureAudit implements InvocationHandler {
    /** Celdas de suelo seguidas que necesita un jefe para poder pelear. */
    static final int ROOM = 60;

    final String name;
    final List<String> errors = new ArrayList<>();
    private final ServerWorld world;
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final WorldAccess view = (WorldAccess) Proxy.newProxyInstance(StructureAudit.class.getClassLoader(), new Class<?>[]{WorldAccess.class}, this);

    private StructureAudit(ServerWorld world, String name, NbtCompound nbt) {
        this.world = world;
        this.name = name;
        List<BlockState> palette = new ArrayList<>();
        for (NbtElement e : nbt.getList("palette", NbtElement.COMPOUND_TYPE)) palette.add(read((NbtCompound) e));
        for (NbtElement e : nbt.getList("blocks", NbtElement.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) e;
            NbtList pos = entry.getList("pos", NbtElement.INT_TYPE);
            BlockState state = palette.get(entry.getInt("state"));
            if (!state.isAir()) blocks.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)), state);
        }
    }

    static Map<String, StructureAudit> all(ServerWorld world) {
        Map<String, StructureAudit> all = new TreeMap<>();
        world.getServer().getResourceManager().findResources("structure", i -> i.getNamespace().equals(DragonRealmMod.MOD_ID) && i.getPath().endsWith(".nbt"))
                .forEach((file, resource) -> {
                    String name = file.getPath().replaceAll("^structure/|\\.nbt$", "");
                    try (InputStream in = resource.getInputStream()) {
                        all.put(name, new StructureAudit(world, name, NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes())));
                    } catch (IOException e) {
                        throw new IllegalStateException(name, e);
                    }
                });
        return all;
    }

    /** Un bloque o una propiedad mal escritos se cargan como aire o por defecto sin avisar: aquí sí se avisa. */
    private BlockState read(NbtCompound entry) {
        Identifier block = Identifier.of(entry.getString("Name"));
        if (!Registries.BLOCK.containsId(block)) errors.add("no existe " + block);
        BlockState state = NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), entry);
        NbtCompound props = entry.getCompound("Properties");
        for (String key : props.getKeys()) {
            Property<?> property = state.getBlock().getStateManager().getProperty(key);
            if (property == null || property.parse(props.getString(key)).isEmpty()) errors.add(block + " no admite " + key + "=" + props.getString(key));
        }
        return state;
    }

    /** Las estructuras se colocan sin recalcular vecinos: vallas, muros, cristales y escaleras deben venir unidos, y nada puede flotar. */
    List<String> check() {
        blocks.forEach((pos, state) -> {
            Block b = state.getBlock();
            if (b instanceof FenceBlock || b instanceof WallBlock || b instanceof PaneBlock || b instanceof StairsBlock) {
                BlockState joined = Block.postProcessState(state, view, pos);
                if (joined != state) errors.add("mal unido en " + pos.toShortString() + ": " + state + " → " + joined);
            }
            if (!state.canPlaceAt(view, pos)) errors.add("sin apoyo en " + pos.toShortString() + ": " + state);
        });
        return errors;
    }

    BlockPos core() {
        return blocks.entrySet().stream().filter(e -> e.getValue().getBlock() instanceof Dungeons.CoreBlock).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** Suelo seguido, a menos de 8 bloques del núcleo, por el que puede andar una criatura de ese tamaño. */
    int room(float width, float height) {
        BlockPos core = core();
        Map<Long, Integer> floor = new HashMap<>();
        for (int x = -12; x <= 12; x++)
            for (int z = -12; z <= 12; z++)
                for (int y = -2; y <= 1; y++) {
                    BlockPos p = core.add(x, y, z);
                    if (solid(p.down()) && fits(p, width, height)) {
                        floor.put(BlockPos.asLong(x, 0, z), y);
                        break;
                    }
                }
        int best = 0;
        while (!floor.isEmpty()) {
            long first = floor.keySet().iterator().next();
            ArrayDeque<long[]> queue = new ArrayDeque<>(List.of(new long[]{first, floor.remove(first)}));
            int cells = 0;
            boolean near = false;
            while (!queue.isEmpty()) {
                long[] cell = queue.poll();
                int x = BlockPos.unpackLongX(cell[0]), z = BlockPos.unpackLongZ(cell[0]);
                cells++;
                near |= x * x + z * z < 64;
                for (Direction d : Direction.Type.HORIZONTAL) {
                    long next = BlockPos.asLong(x + d.getOffsetX(), 0, z + d.getOffsetZ());
                    if (floor.containsKey(next) && Math.abs(floor.get(next) - cell[1]) <= 1) queue.add(new long[]{next, floor.remove(next)});
                }
            }
            if (near) best = Math.max(best, cells);
        }
        return best;
    }

    private boolean fits(BlockPos feet, float width, float height) {
        int lo = MathHelper.floor(0.5 - width / 2 + 1.0E-3), hi = MathHelper.floor(0.5 + width / 2 - 1.0E-3), up = MathHelper.ceil(height) - 1;
        for (BlockPos p : BlockPos.iterate(feet.add(lo, 0, lo), feet.add(hi, up, hi))) if (solid(p)) return false;
        return true;
    }

    private boolean solid(BlockPos pos) {
        return !state(pos).getCollisionShape(EmptyBlockView.INSTANCE, pos).isEmpty();
    }

    private BlockState state(BlockPos pos) {
        return blocks.getOrDefault(pos, (pos.getY() < 0 ? Blocks.STONE : Blocks.AIR).getDefaultState());
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        return switch (method.getName()) {
            case "getBlockState" -> state((BlockPos) args[0]);
            case "getFluidState" -> state((BlockPos) args[0]).getFluidState();
            case "getBlockEntity" -> null;
            case "getBaseLightLevel", "getLightLevel" -> 15;
            case "getBlockTickScheduler", "getFluidTickScheduler" -> EmptyTickSchedulers.getClientTickScheduler();
            default -> method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : method.invoke(world, args);
        };
    }
}
