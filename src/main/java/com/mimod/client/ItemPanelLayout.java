package com.mimod.client;

/** Dónde cabe la lista de objetos a la derecha de un inventario (sin clases del cliente, para el GameTest). */
public final class ItemPanelLayout {
    private ItemPanelLayout() {}

    public static final int CELL = 18, TOP = 26, MAX_COLS = 9;

    /** {x, columnas, filas} de la cuadrícula, o columnas 0 si no cabe junto al panel que acaba en {@code panelRight}. */
    public static int[] grid(int screenWidth, int screenHeight, int panelRight) {
        int cols = Math.min(MAX_COLS, (screenWidth - panelRight - 12) / CELL);
        int rows = (screenHeight - TOP - 26) / CELL;
        if (cols < 2 || rows < 2) return new int[] {0, 0, 0};
        return new int[] {screenWidth - cols * CELL - 4, cols, rows};
    }
}
