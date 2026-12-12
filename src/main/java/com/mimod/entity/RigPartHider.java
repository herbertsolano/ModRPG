package com.mimod.entity;

/** Criatura con modelo de rig que oculta piezas por nombre (p. ej. las cabezas perdidas de la hidra). */
public interface RigPartHider {
    boolean hidesRigPart(String name);
}
