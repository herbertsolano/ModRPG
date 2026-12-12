package com.mimod.entity;

/** Criatura con poses de ataque por clave (idea de las animaciones por fases de Cataclysm/Mowzie's): el rig la anima en {@code RigModel}. */
public interface RigPoser {
    /** Pose actual ("slam", "spin", "charge", "roar", "erupt") o "" sin pose. */
    String rigPose();

    /** Avance de la pose de 0 a 1 en el tiempo de animación {@code age} (ticks + fracción). */
    float rigPoseProgress(float age);
}
