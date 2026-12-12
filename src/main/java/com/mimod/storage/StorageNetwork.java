package com.mimod.storage;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Contenedores conectados a un terminal: los que lo tocan y, a partir de ellos, los que se tocan entre sí
 * (cofres, barriles, cajas de shulker, tolvas…), y también los que llegan por tubos ({@link StorageCableBlock}). Se recalcula en cada operación, así que siempre está al día.
 */
public final class StorageNetwork {
    public static final int MAX_CONTAINERS = 256;
    /** Tope de bloques recorridos (tubos incluidos) para que una red enorme no frene el servidor. */
    public static final int MAX_VISITED = 4096;

    /** Un tipo de objeto y cuántos hay en total. */
    public record Entry(ItemStack stack, int count) {}

    private final List<Inventory> inventories;
    /** Cajones (y otros {@link BulkStorage}): se llenan antes que los cofres. */
    private final List<BulkStorage> bulks;

    private StorageNetwork(List<Inventory> inventories, List<BulkStorage> bulks) {
        this.inventories = inventories;
        this.bulks = bulks;
    }

    public static StorageNetwork scan(World world, BlockPos terminal) {
        List<Inventory> found = new ArrayList<>();
        List<BulkStorage> bulks = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(terminal));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(terminal));
        while (!queue.isEmpty() && found.size() + bulks.size() < MAX_CONTAINERS && seen.size() < MAX_VISITED) {
            BlockPos pos = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.offset(dir);
                if (!seen.add(next) || !world.isChunkLoaded(next)) continue;
                BlockEntity be = world.getBlockEntity(next);
                if (be instanceof BulkStorage bulk && !StoragePortBlock.isTarget(world, next)) {
                    bulks.add(bulk);
                    queue.add(next);
                } else if (be instanceof LootableContainerBlockEntity container && !StoragePortBlock.isTarget(world, next)) {
                    found.add(container);
                    queue.add(next);
                } else if (world.getBlockState(next).getBlock() instanceof StorageCableBlock
                        || world.getBlockState(next).getBlock() instanceof StoragePortBlock
                        || world.getBlockState(next).getBlock() instanceof Drawers.ControllerBlock) {
                    queue.add(next);
                }
            }
        }
        return new StorageNetwork(found, bulks);
    }

    public int containers() {
        return inventories.size() + bulks.size();
    }

    /** ¿Algún cajón de la red guarda ya este tipo y tiene sitio? */
    public boolean acceptsBulk(ItemStack stack) {
        for (BulkStorage bulk : bulks) if (bulk.accepts(stack)) return true;
        return false;
    }

    /** ¿Cabe al menos uno de {@code stack} en algún sitio? */
    public boolean accepts(ItemStack stack) {
        for (BulkStorage bulk : bulks) if (bulk.accepts(stack)) return true;
        for (Inventory inv : inventories) {
            for (int i = 0; i < inv.size(); i++) {
                ItemStack here = inv.getStack(i);
                if (inv.isValid(i, stack) && (here.isEmpty() || ItemStack.areItemsAndComponentsEqual(here, stack) && here.getCount() < here.getMaxCount()))
                    return true;
            }
        }
        return false;
    }

    /** Contenido agrupado por objeto (con sus componentes), de más a menos cantidad. */
    public List<Entry> contents() {
        List<Entry> entries = new ArrayList<>();
        List<Entry> fromBulks = new ArrayList<>();
        for (BulkStorage bulk : bulks) bulk.addContents(fromBulks);
        for (Entry e : fromBulks) {
            int index = indexOf(entries, e.stack());
            if (index < 0) entries.add(e);
            else entries.set(index, new Entry(entries.get(index).stack(), entries.get(index).count() + e.count()));
        }
        for (Inventory inv : inventories) {
            for (int i = 0; i < inv.size(); i++) {
                ItemStack stack = inv.getStack(i);
                if (stack.isEmpty()) continue;
                int index = indexOf(entries, stack);
                if (index < 0) entries.add(new Entry(stack.copyWithCount(1), stack.getCount()));
                else entries.set(index, new Entry(entries.get(index).stack(), entries.get(index).count() + stack.getCount()));
            }
        }
        entries.sort((a, b) -> Integer.compare(b.count(), a.count()));
        return entries;
    }

    private static int indexOf(List<Entry> entries, ItemStack stack) {
        for (int i = 0; i < entries.size(); i++) if (ItemStack.areItemsAndComponentsEqual(entries.get(i).stack(), stack)) return i;
        return -1;
    }

    /** Saca hasta {@code amount} objetos iguales a {@code prototype} (como mucho un stack). */
    public ItemStack extract(ItemStack prototype, int amount) {
        if (prototype.isEmpty()) return ItemStack.EMPTY;
        int wanted = Math.min(amount, prototype.getMaxCount());
        ItemStack result = ItemStack.EMPTY;
        for (BulkStorage bulk : bulks) {
            if (wanted <= 0) break;
            ItemStack taken = bulk.extract(prototype, wanted);
            if (taken.isEmpty()) continue;
            wanted -= taken.getCount();
            if (result.isEmpty()) result = taken;
            else result.increment(taken.getCount());
        }
        for (Inventory inv : inventories) {
            for (int i = 0; i < inv.size() && wanted > 0; i++) {
                ItemStack stack = inv.getStack(i);
                if (!ItemStack.areItemsAndComponentsEqual(stack, prototype)) continue;
                ItemStack taken = inv.removeStack(i, wanted);
                wanted -= taken.getCount();
                if (result.isEmpty()) result = taken;
                else result.increment(taken.getCount());
                inv.markDirty();
            }
        }
        return result;
    }

    /** Guarda el stack (primero junto a los iguales, luego en huecos). Devuelve lo que no cupo. */
    public ItemStack insert(ItemStack stack) {
        ItemStack rest = stack.copy();
        for (BulkStorage bulk : bulks) {
            if (rest.isEmpty()) return rest;
            rest = bulk.insert(rest);
        }
        for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) {
            for (Inventory inv : inventories) {
                for (int i = 0; i < inv.size() && !rest.isEmpty(); i++) {
                    ItemStack here = inv.getStack(i);
                    if (!inv.isValid(i, rest)) continue;
                    int limit = Math.min(inv.getMaxCount(rest), rest.getMaxCount());
                    if (pass == 0 && ItemStack.areItemsAndComponentsEqual(here, rest) && here.getCount() < limit) {
                        int moved = Math.min(limit - here.getCount(), rest.getCount());
                        here.increment(moved);
                        rest.decrement(moved);
                        inv.markDirty();
                    } else if (pass == 1 && here.isEmpty()) {
                        inv.setStack(i, rest.split(limit));
                        inv.markDirty();
                    }
                }
            }
        }
        return rest;
    }
}
