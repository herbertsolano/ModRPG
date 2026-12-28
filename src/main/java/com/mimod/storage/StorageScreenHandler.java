package com.mimod.storage;

import com.mimod.ContainerMenu;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/** Solo tiene las ranuras del jugador; el contenido de la red va por paquetes ({@link Storage}). */
public class StorageScreenHandler extends ContainerMenu {
    public static final int GRID_X = 8, GRID_Y = 18, COLUMNS = 9, ROWS = 6, INVENTORY_Y = 140;
    private final World world;
    private final BlockPos terminal;
    private final boolean remote;
    private List<StorageNetwork.Entry> lastSent;
    private int ticks;

    /** Lado del cliente. */
    public StorageScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, null, null, false);
    }

    public StorageScreenHandler(int syncId, PlayerInventory playerInventory, World world, BlockPos terminal, boolean remote) {
        super(Storage.SCREEN_HANDLER, syncId, new SimpleInventory());
        this.world = world;
        this.terminal = terminal;
        this.remote = remote;
        player(playerInventory, 8, INVENTORY_Y);
    }

    public StorageNetwork network() {
        return StorageNetwork.scan(world, terminal);
    }

    /**
     * Clic en la cuadrícula. Con algo en el cursor lo guarda (botón derecho: de uno en uno). Si no, saca el objeto
     * pulsado: izquierdo un stack, derecho la mitad, con Mayúsculas directo al inventario.
     */
    public void clickGrid(ServerPlayerEntity player, ItemStack prototype, int button, boolean shift) {
        StorageNetwork network = network();
        ItemStack cursor = getCursorStack();
        if (!cursor.isEmpty()) {
            if (button == 1) {
                ItemStack one = cursor.copyWithCount(1);
                if (network.insert(one).isEmpty()) cursor.decrement(1);
            } else {
                setCursorStack(network.insert(cursor));
            }
        } else if (!prototype.isEmpty()) {
            int available = network.contents().stream().filter(e -> ItemStack.areItemsAndComponentsEqual(e.stack(), prototype))
                    .mapToInt(StorageNetwork.Entry::count).findFirst().orElse(0);
            int amount = Math.min(available, prototype.getMaxCount());
            if (button == 1) amount = (amount + 1) / 2;
            ItemStack taken = network.extract(prototype, amount);
            if (shift) {
                player.getInventory().insertStack(taken);
                if (!taken.isEmpty()) network.insert(taken);
            } else {
                setCursorStack(taken);
            }
        }
        sendContentUpdates();
        sync(player, true);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (world == null) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack rest = network().insert(slot.getStack());
        slot.setStack(rest);
        if (player instanceof ServerPlayerEntity server) sync(server, true);
        return ItemStack.EMPTY;
    }

    @Override
    public void sendContentUpdates() {
        super.sendContentUpdates();
        if (world != null && ++ticks % 10 == 0) {
            for (var player : world.getPlayers()) {
                if (player.currentScreenHandler == this && player instanceof ServerPlayerEntity server) sync(server, false);
            }
        }
    }

    /** Manda el contenido si cambió (o siempre, con {@code force}). */
    public void sync(ServerPlayerEntity player, boolean force) {
        List<StorageNetwork.Entry> contents = network().contents();
        if (!force && lastSent != null && same(lastSent, contents)) return;
        lastSent = contents;
        Storage.CONTENTS.send(player, contents);
    }

    private static boolean same(List<StorageNetwork.Entry> a, List<StorageNetwork.Entry> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i).count() != b.get(i).count() || !ItemStack.areItemsAndComponentsEqual(a.get(i).stack(), b.get(i).stack())) return false;
        }
        return true;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        if (world == null) return true;
        if (!world.getBlockState(terminal).isOf(Storage.TERMINAL)) return false;
        return remote || player.squaredDistanceTo(terminal.toCenterPos()) <= 64;
    }
}
