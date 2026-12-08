package com.mimod.client;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Cola y cuello que se arrastran al girar (idea de Ice and Fire, código propio): guarda el giro de los últimos ticks;
 * el primer segmento usa el más reciente y los siguientes, los anteriores, así la curva recorre la cola con retraso.
 */
public final class ChainBuffer {
    private static final int LENGTH = 4;
    private static final Map<Entity, float[]> STATE = new WeakHashMap<>();

    private ChainBuffer() {}

    /** Desvío (radianes) del segmento {@code index} (0 = el más cercano al cuerpo). */
    public static float sway(Entity entity, int index) {
        float[] s = STATE.computeIfAbsent(entity, e -> new float[LENGTH + 1]);
        if (s[LENGTH] != entity.age) {
            s[LENGTH] = entity.age;
            float turn = MathHelper.wrapDegrees(entity instanceof LivingEntity l ? l.bodyYaw - l.prevBodyYaw : entity.getYaw() - entity.prevYaw)
                    * MathHelper.RADIANS_PER_DEGREE;
            System.arraycopy(s, 0, s, 1, LENGTH - 1);
            s[0] = MathHelper.clamp(s[0] * 0.7F - turn * 1.5F, -0.7F, 0.7F);
        }
        return s[Math.min(index, LENGTH - 1)];
    }
}
