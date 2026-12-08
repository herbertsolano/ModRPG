package com.mimod.client;

/** Posición del minimapa (sin clases del cliente, para poder probarla): esquina superior derecha, bajo los efectos. */
public final class MiniMapLayout {
    private MiniMapLayout() {}

    public static final int SIZE = 64;
    public static final int MARGIN = 4;

    /** effectRows: filas de iconos de efectos que dibuja el juego arriba a la derecha (0, 1 o 2). Devuelve {x, y}. */
    public static int[] corner(int screenWidth, int effectRows) {
        return new int[]{screenWidth - SIZE - MARGIN, MARGIN + effectRows * 26};
    }
}
