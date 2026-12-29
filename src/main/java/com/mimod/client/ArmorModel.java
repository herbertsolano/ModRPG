package com.mimod.client;

import com.mimod.DragonRealmMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Armadura con volumen: {@code rigs/armor_<set>.json} (de tools/gen_armor.py) sobre las partes del modelo humano. La cáscara mide lo
 * mismo que la armadura vanilla, así que los adornos de herrería siguen encajando. La dibuja {@code ArmorAppearanceMixin}.
 */
public final class ArmorModel extends BipedEntityModel<LivingEntity> {
    private static final Map<Identifier, ArmorModel> MODELS = new HashMap<>();

    private record Moving(ModelPart part, String anim) {}

    private final List<Moving> moving = new ArrayList<>();
    private final RenderLayer layer, glow;

    private ArmorModel(RigDefinition definition, ModelPart root) {
        super(root);
        for (RigDefinition.Part part : definition.parts()) collect(root, part);
        layer = RenderLayer.getArmorCutoutNoCull(texture(definition.name()));
        glow = RenderLayer.getArmorCutoutNoCull(texture(definition.name() + "_glow"));
    }

    private static Identifier texture(String name) {
        return DragonRealmMod.id("textures/entity/" + name + ".png");
    }

    private void collect(ModelPart parent, RigDefinition.Part definition) {
        ModelPart part = parent.getChild(definition.name());
        if (!definition.anim().equals("none")) moving.add(new Moving(part, definition.anim()));
        for (RigDefinition.Part child : definition.children()) collect(part, child);
    }

    /** El modelo del set al que pertenece esa capa de armadura ({@code textures/models/armor/<set>_layer_N.png}), o null si no es del mod. */
    @Nullable
    public static ArmorModel of(Identifier texture) {
        if (!texture.getNamespace().equals(DragonRealmMod.MOD_ID)) return null;
        return MODELS.computeIfAbsent(texture, t -> {
            String set = t.getPath().substring(t.getPath().lastIndexOf('/') + 1, t.getPath().lastIndexOf("_layer_"));
            RigDefinition definition = RigDefinition.load("armor_" + set);
            return new ArmorModel(definition, definition.texturedModelData().createModel());
        });
    }

    /** Dibuja la pieza de ese hueco con la postura de {@code body} (el modelo de armadura vanilla, ya colocado). */
    @SuppressWarnings("unchecked")
    public void draw(MatrixStack matrices, VertexConsumerProvider consumers, int light, BipedEntityModel<?> body, LivingEntity entity, EquipmentSlot slot, int color) {
        ((BipedEntityModel<LivingEntity>) body).copyBipedStateTo(this);
        show(slot);
        animate(entity);
        render(matrices, consumers.getBuffer(layer), light, OverlayTexture.DEFAULT_UV, color);
        render(matrices, consumers.getBuffer(glow), LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, color);
    }

    /** Brillo de encantamiento sobre lo último que se dibujó. */
    public void drawGlint(MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        render(matrices, consumers.getBuffer(RenderLayer.getArmorEntityGlint()), light, OverlayTexture.DEFAULT_UV);
    }

    private void show(EquipmentSlot slot) {
        boolean chest = slot == EquipmentSlot.CHEST, legs = slot == EquipmentSlot.LEGS, feet = slot == EquipmentSlot.FEET;
        hat.visible = false;
        head.visible = slot == EquipmentSlot.HEAD;
        rightArm.visible = leftArm.visible = chest;
        body.visible = chest || legs;
        body.getChild("chest").visible = chest;
        body.getChild("belt").visible = legs;
        for (ModelPart leg : List.of(rightLeg, leftLeg)) {
            leg.visible = legs || feet;
            leg.getChild("greave").visible = legs;
            leg.getChild("boot").visible = feet;
        }
    }

    /** Capas que se levantan al andar, antenas y plumas que tiemblan, corazones que laten y coronas que giran. */
    private void animate(LivingEntity entity) {
        float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false), age = entity.age + delta;
        float speed = Math.min(1.0F, entity.limbAnimator.getSpeed(delta));
        for (Moving m : moving) {
            ModelPart part = m.part();
            part.resetTransform();
            switch (m.anim()) {
                case "cape" -> part.pitch += speed * 0.7F + MathHelper.sin(age * 0.08F) * 0.04F;
                case "tendril" -> part.roll += MathHelper.sin(age * 0.1F) * (part.pivotX < 0 ? 0.08F : -0.08F);
                case "pulse" -> {       // latido: un golpe corto y descanso
                    float beat = 1.0F + 0.22F * (float) Math.pow(Math.max(0.0F, MathHelper.sin(age * 0.16F)), 6);
                    part.xScale *= beat;
                    part.yScale *= beat;
                    part.zScale *= beat;
                }
                case "roll" -> part.roll += age * 0.02F;
                default -> {}
            }
        }
    }
}
