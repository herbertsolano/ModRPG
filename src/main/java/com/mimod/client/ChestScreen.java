package com.mimod.client;

import com.mimod.storage.BigChests.BigChestHandler;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;

/** Cofres grandes y mochilas: una cuadrícula de cualquier tamaño con el botón de ordenar. */
public class ChestScreen<T extends ScreenHandler> extends StationScreen<T> {
    public ChestScreen(T handler, PlayerInventory inventory, Text title, int cols, int rows) {
        super(handler, inventory, title, BigChestHandler.width(cols), 114 + rows * UiLayout.CELL);
        tools = 14;
    }
}
