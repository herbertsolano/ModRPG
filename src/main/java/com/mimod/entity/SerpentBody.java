package com.mimod.entity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Cuerpo de serpiente gigante: una cadena de nudos a distancia fija que se arrastra tras la cabeza, así cada tramo pasa por donde
 * pasó el anterior. La calculan igual el servidor (golpes y partes) y el cliente (modelo: animación "trail" de {@code RigModel}).
 */
public final class SerpentBody {
    /** Criatura con este cuerpo. */
    public interface Owner {
        SerpentBody serpent();
    }

    public final int segments;
    public final double length;
    private Vec3d[] now, before;

    public SerpentBody(int segments, double length) {
        this.segments = segments;
        this.length = length;
    }

    /** Un tick después de mover la cabeza. Si se ha teletransportado, el cuerpo sale recto detrás. */
    public void tick(LivingEntity owner) {
        Vec3d head = center(owner, 1F);
        if (now == null || now[0].squaredDistanceTo(head) > 144) {
            now = before = straight(head, owner.bodyYaw);
            return;
        }
        before = now;
        Vec3d[] next = new Vec3d[segments + 1];
        next[0] = head;
        Vec3d back = Vec3d.fromPolar(owner.getPitch(), owner.bodyYaw).negate();
        for (int i = 1; i <= segments; i++) {   // un poco de rigidez: el cuello mucha (gira con la cabeza) y el resto apenas
            back = before[i].subtract(next[i - 1]).normalize().add(back.multiply(i == 1 ? 0.6 : 0.05)).normalize();
            next[i] = next[i - 1].add(back.multiply(length));
        }
        now = next;
    }

    /** Nudos del cuello (0) a la punta de la cola, en el mundo; si aún no se ha movido (p. ej. dibujada en una ventana), recta. */
    public Vec3d[] nodes(LivingEntity owner, float delta) {
        if (now == null) return straight(center(owner, delta), MathHelper.lerpAngleDegrees(delta, owner.prevBodyYaw, owner.bodyYaw));
        Vec3d[] out = new Vec3d[segments + 1];
        for (int i = 0; i <= segments; i++) out[i] = before[i].lerp(now[i], delta);
        return out;
    }

    private static Vec3d center(LivingEntity owner, float delta) {
        return owner.getLerpedPos(delta).add(0, owner.getHeight() / 2, 0);
    }

    private Vec3d[] straight(Vec3d head, float yaw) {
        Vec3d back = Vec3d.fromPolar(0, yaw).multiply(-length);
        Vec3d[] out = new Vec3d[segments + 1];
        for (int i = 0; i <= segments; i++) out[i] = head.add(back.multiply(i));
        return out;
    }
}
