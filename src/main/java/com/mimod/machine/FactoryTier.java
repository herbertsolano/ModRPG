package com.mimod.machine;

/** Niveles del horno factoría: cuántos objetos funde a la vez y cuántas veces más rápido que un horno. */
public enum FactoryTier {
    BASIC(3, 2), ADVANCED(5, 3), ELITE(7, 4), DRACONIC(7, 6);

    public static final int MAX_SLOTS = 7;
    public final int slots;
    public final int speed;

    FactoryTier(int slots, int speed) {
        this.slots = slots;
        this.speed = speed;
    }

    /** El dracónico arde con el corazón del dragón: no gasta combustible. */
    public boolean needsFuel() {
        return this != DRACONIC;
    }
}
