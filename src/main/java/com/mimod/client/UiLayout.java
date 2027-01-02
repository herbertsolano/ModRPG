package com.mimod.client;

/** Medidas de la interfaz, sin clases del cliente para poder probarlas en los GameTests. */
public final class UiLayout {
    private UiLayout() {}

    /** HEAD: alto de la cabecera; PAD: margen interior; TAB: ancho de las pestañas; CELL: casilla de objeto; MAP: lado del minimapa. */
    public static final int HEAD = 18, PAD = 6, TAB = 22, CELL = 18, MAP = 64;
    private static final int MARGIN = 4, SEARCH = 18, PANEL_COLS = 9;

    /** Ventana centrada, con sitio para las pestañas a su izquierda si las lleva: {x, y, ancho, alto}. */
    public static int[] window(int screenW, int screenH, int maxW, int maxH, boolean tabs) {
        int rail = tabs ? TAB : 0, w = Math.min(maxW, screenW - rail - 2 * MARGIN), h = Math.min(maxH, screenH - 2 * MARGIN);
        return new int[]{(screenW - rail - w) / 2 + rail, (screenH - h) / 2, w, h};
    }

    /** Pastilla de una barra de {@code track} px que enseña {@code view} de {@code content}: {inicio, tamaño}. */
    public static int[] thumb(int track, int view, int content, int pos) {
        int size = Math.clamp(track * view / Math.max(1, content), Math.min(12, track), track);
        return new int[]{(track - size) * pos / Math.max(1, content - view), size};
    }

    /** Posición que corresponde a arrastrar la pastilla hasta {@code start} (inversa de {@link #thumb}). */
    public static int scrolled(int track, int view, int content, int start) {
        int free = track - thumb(track, view, content, 0)[1];
        return free <= 0 ? 0 : Math.clamp(Math.round(start * (float) (content - view) / free), 0, Math.max(0, content - view));
    }

    /** Esquina del minimapa: arriba a la derecha, bajo las {@code effectRows} filas de iconos de efectos (0, 1 o 2). */
    public static int[] miniMap(int screenW, int effectRows) {
        return new int[]{screenW - MAP - MARGIN, MARGIN + effectRows * 26};
    }

    /** Lleva un punto a (dx, dy) del centro hasta el borde, sin cambiar su dirección, si queda a más de hx o hy: {x, y}. */
    public static int[] toEdge(double dx, double dy, double hx, double hy) {
        double over = Math.max(1, Math.max(Math.abs(dx) / hx, Math.abs(dy) / hy));
        return new int[]{(int) Math.round(dx / over), (int) Math.round(dy / over)};
    }

    /** Buscador y lista de objetos junto a un inventario que acaba en {@code panelRight}: {x, y, columnas, filas}; columnas 0 si no cabe. */
    public static int[] itemPanel(int screenW, int screenH, int panelRight) {
        int cols = Math.min(PANEL_COLS, (screenW - panelRight - 12) / CELL), rows = (screenH - SEARCH - 2 * MARGIN) / CELL;
        return cols < 2 || rows < 2 ? new int[4] : new int[]{screenW - cols * CELL - 2 * MARGIN, MARGIN, cols, rows};
    }
}
