package com.mimod.client;

import com.mimod.entity.RigPartHider;
import com.mimod.entity.RigPoser;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.ModelWithArms;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpellcastingIllagerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modelo genérico construido desde un {@link RigDefinition}. Animaciones por pieza:
 * head, leg, arm_r, arm_l, wing, tail, cape, tendril, bob, spin, jaw, crawl, hop, breathe.
 */
public class RigModel<T extends LivingEntity> extends SinglePartEntityModel<T> implements ModelWithArms {
    private record Animated(ModelPart part, String anim, float phase) {}

    private final ModelPart root;
    private final List<Animated> animated = new ArrayList<>();
    private final Map<Arm, List<ModelPart>> armChains = new EnumMap<>(Arm.class);
    private final Map<String, ModelPart> named = new HashMap<>();

    public RigModel(ModelPart root, RigDefinition definition) {
        this.root = root;
        for (RigDefinition.Part part : definition.parts()) collect(root, part, new ArrayList<>());
    }

    private void collect(ModelPart parent, RigDefinition.Part def, List<ModelPart> chain) {
        ModelPart part = parent.getChild(def.name());
        named.put(def.name(), part);
        List<ModelPart> path = new ArrayList<>(chain);
        path.add(part);
        if (!def.anim().equals("none")) animated.add(new Animated(part, def.anim(), def.phase()));
        if (def.anim().equals("arm_r")) armChains.put(Arm.RIGHT, path);
        if (def.anim().equals("arm_l")) armChains.put(Arm.LEFT, path);
        for (RigDefinition.Part child : def.children()) collect(part, child, path);
    }

    @Override
    public ModelPart getPart() {
        return root;
    }

    @Override
    public void setAngles(T entity, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
        root.traverse().forEach(ModelPart::resetTransform);
        if (entity instanceof RigPartHider hider) named.forEach((name, part) -> part.visible = !hider.hidesRigPart(name));
        float walk = limbAngle * 0.6662F;
        boolean raised = entity instanceof MobEntity mob && mob.isAttacking()
                || entity instanceof SpellcastingIllagerEntity caster && caster.isSpellcasting();
        for (Animated a : animated) {
            ModelPart p = a.part();
            float ph = a.phase() * MathHelper.PI;
            float side = a.phase() == 0 ? 1.0F : -1.0F;
            switch (a.anim()) {
                case "head" -> {
                    p.yaw += headYaw * MathHelper.RADIANS_PER_DEGREE;
                    p.pitch += headPitch * MathHelper.RADIANS_PER_DEGREE;
                    if (armChains.isEmpty()) p.pitch += MathHelper.sin(handSwingProgress * MathHelper.PI) * 0.5F; // embestida sin brazos
                }
                case "leg" -> p.pitch += MathHelper.cos(walk + ph) * 1.2F * limbDistance;
                case "arm_r", "arm_l" -> {
                    p.pitch += MathHelper.cos(walk + (a.anim().equals("arm_r") ? MathHelper.PI : 0)) * 0.9F * limbDistance;
                    p.roll += MathHelper.sin(age * 0.067F) * 0.05F * (a.anim().equals("arm_r") ? 1 : -1);
                    if (raised) p.pitch -= 1.35F;
                    if (a.anim().equals("arm_r") && handSwingProgress > 0) p.pitch -= MathHelper.sin(handSwingProgress * MathHelper.PI) * 1.4F;
                }
                case "wing" -> p.roll += side * (MathHelper.sin(age * (raised ? 0.55F : 0.35F)) * 0.55F + 0.1F);
                // Alas de dragón: baten al volar; abiertas si lo montan o pelea; plegadas hacia la cola si descansa en el suelo.
                case "dragon_wing", "dragon_tip" -> {
                    boolean flying = !entity.isOnGround() && !entity.isTouchingWater();
                    boolean tip = a.anim().equals("dragon_tip");
                    if (flying) p.roll += side * (MathHelper.sin(age * 0.3F + (tip ? 0.6F : 0)) * (tip ? 0.5F : 0.7F) + 0.05F);
                    else if (entity.hasPassengers() || raised) p.roll += side * (MathHelper.sin(age * 0.12F + (tip ? 0.5F : 0)) * 0.15F - (tip ? 0.05F : 0.25F));
                    else {
                        p.yaw += side * (tip ? 0.35F : 1.3F);
                        p.roll += side * (tip ? -0.25F : -0.35F - MathHelper.sin(age * 0.05F) * 0.03F);
                    }
                }
                // Cuello por segmentos: cada uno sigue un poco a la cabeza.
                case "neck" -> {
                    p.yaw += headYaw * MathHelper.RADIANS_PER_DEGREE * 0.25F;
                    p.pitch += headPitch * MathHelper.RADIANS_PER_DEGREE * 0.2F + MathHelper.sin(age * 0.06F + ph) * 0.04F;
                }
                case "tail" -> {
                    p.yaw += MathHelper.sin(age * 0.12F + ph) * 0.25F + ChainBuffer.sway(entity, (int) (a.phase() * 2));
                    p.pitch += MathHelper.cos(walk) * 0.15F * limbDistance;
                }
                case "cape" -> p.pitch += 0.08F + limbDistance * 0.7F + MathHelper.sin(age * 0.08F) * 0.04F;
                case "tendril" -> p.roll += MathHelper.sin(age * 0.18F + ph) * 0.3F;
                case "bob" -> p.pivotY += MathHelper.sin(age * 0.1F + ph) * 1.2F;
                case "spin" -> p.yaw += age * 0.08F + ph;
                case "jaw" -> p.pitch += (MathHelper.sin(age * 0.15F) + 1.0F) * 0.08F + (raised ? 0.35F : 0.0F)
                        + MathHelper.sin(handSwingProgress * MathHelper.PI) * 0.6F;
                case "lid" -> {     // tapa que se abre hacia arriba; con fase, la lengua que asoma
                    float open = (raised ? 0.75F + 0.25F * MathHelper.sin(age * 0.5F) : 0.0F) + MathHelper.sin(handSwingProgress * MathHelper.PI) * 0.4F;
                    p.pitch += open * (ph == 0 ? -0.75F : 1.9F);
                }
                case "crawl" -> {
                    p.yaw += MathHelper.sin(walk * 2.0F + ph) * 0.45F * limbDistance;
                    p.roll += Math.abs(MathHelper.cos(walk * 2.0F + ph)) * 0.35F * limbDistance * side;
                }
                case "hop" -> p.pivotY -= Math.abs(MathHelper.sin(walk)) * 3.0F * limbDistance;
                case "breathe" -> {
                    float s = 1.0F + MathHelper.sin(age * 0.1F + ph) * 0.03F;
                    p.xScale *= s;
                    p.zScale *= s;
                    p.yScale *= 2.0F - s;
                }
                default -> {}
            }
        }
        if (entity instanceof RigPoser poser) pose(poser.rigPose(), MathHelper.clamp(poser.rigPoseProgress(age), 0F, 1F));
    }

    /** Poses de ataque por nombre de pieza: subir y bajar el martillo, girar, inclinarse para embestir, rugir y alzar los brazos. */
    private void pose(String pose, float t) {
        ModelPart armR = named.get("arm_r"), armL = named.get("arm_l"), body = named.get("body"), head = named.get("head");
        switch (pose) {
            case "slam" -> {
                float a = t < 0.6F ? -2.9F * MathHelper.sin(t / 0.6F * MathHelper.HALF_PI) : -2.9F + 3.6F * Math.min(1F, (t - 0.6F) / 0.1F);
                if (armR != null) armR.pitch += a;
                if (armL != null) armL.pitch += a;
                if (body != null) body.pitch += a * -0.08F;
            }
            case "spin" -> {
                root.yaw += t * MathHelper.TAU * 3;
                if (armR != null) armR.roll += 1.4F;
                if (armL != null) armL.roll -= 1.4F;
            }
            case "charge" -> {
                if (body != null) body.pitch += 0.45F;
                if (head != null) head.pitch -= 0.3F;
                if (armR != null) armR.pitch += 0.8F;
                if (armL != null) armL.pitch += 0.8F;
            }
            case "roar" -> {
                float k = MathHelper.sin(t * MathHelper.PI);
                if (head != null) head.pitch -= 0.7F * k;
                if (armR != null) armR.roll += 1.0F * k;
                if (armL != null) armL.roll -= 1.0F * k;
            }
            case "erupt" -> {
                float k = Math.min(1F, t * 3F);
                if (armR != null) armR.pitch -= 3.0F * k;
                if (armL != null) armL.pitch -= 3.0F * k;
                if (t > 0.6F && body != null) body.pitch += 0.2F;
            }
            default -> {}
        }
    }

    @Override
    public void setArmAngle(Arm arm, MatrixStack matrices) {
        List<ModelPart> chain = armChains.getOrDefault(arm, armChains.get(arm.getOpposite()));
        root.rotate(matrices);
        if (chain != null) chain.forEach(part -> part.rotate(matrices));
    }
}
