package com.mimod.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/**
 * Modelo propio del Dragón Abisal (textura 128x64, ver tools/gen_textures.py → ABYSSAL_DRAGON_BOXES):
 * cuerpo con púas, cuello, cabeza con cuernos y mandíbula, alas de dos segmentos, 4 patas y cola de 3 segmentos con punta.
 */
public class AbyssalDragonModel<T extends Entity> extends SinglePartEntityModel<T> {
    private final ModelPart root, body, neck, head, jaw, rightWing, rightWingTip, leftWing, leftWingTip, tail1, tail2, tail3;

    public AbyssalDragonModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        rightWing = body.getChild("right_wing");
        rightWingTip = rightWing.getChild("tip");
        leftWing = body.getChild("left_wing");
        leftWingTip = leftWing.getChild("tip");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData body = data.getRoot().addChild("body",
                ModelPartBuilder.create().uv(0, 0).cuboid(-5, -4, -8, 10, 8, 16), ModelTransform.pivot(0, 13, 0));
        for (int i = 0; i < 3; i++) {
            body.addChild("spike" + i, ModelPartBuilder.create().uv(104, 24).cuboid(-0.5F, -2, -1, 1, 2, 2),
                    ModelTransform.pivot(0, -4, -5 + i * 5));
        }

        ModelPartData neck = body.addChild("neck", ModelPartBuilder.create().uv(52, 0).cuboid(-2.5F, -2.5F, -8, 5, 5, 8),
                ModelTransform.of(0, -1, -8, -0.5F, 0, 0));
        ModelPartData head = neck.addChild("head", ModelPartBuilder.create()
                        .uv(78, 0).cuboid(-3.5F, -3.5F, -7, 7, 6, 7)
                        .uv(106, 0).cuboid(-2.5F, -1.5F, -12, 5, 3, 5),
                ModelTransform.of(0, 0, -8, 0.4F, 0, 0));
        head.addChild("jaw", ModelPartBuilder.create().uv(106, 8).cuboid(-2.5F, 0, -5, 5, 2, 5), ModelTransform.pivot(0, 1.5F, -7));
        head.addChild("right_horn", ModelPartBuilder.create().uv(52, 13).cuboid(-0.5F, -0.5F, 0, 1, 1, 6),
                ModelTransform.of(-2.5F, -3.5F, -2, 0.5F, -0.25F, 0));
        head.addChild("left_horn", ModelPartBuilder.create().uv(52, 13).mirrored().cuboid(-0.5F, -0.5F, 0, 1, 1, 6),
                ModelTransform.of(2.5F, -3.5F, -2, 0.5F, 0.25F, 0));

        ModelPartData rightWing = body.addChild("right_wing", ModelPartBuilder.create()
                        .uv(0, 40).cuboid(-16, -1, -1, 16, 2, 2)
                        .uv(0, 44).cuboid(-16, 0, 1, 16, 0, 12, Dilation.NONE),
                ModelTransform.pivot(-5, -3, -4));
        rightWing.addChild("tip", ModelPartBuilder.create()
                        .uv(56, 40).cuboid(-14, -0.5F, -0.5F, 14, 1, 1)
                        .uv(56, 44).cuboid(-14, 0, 0.5F, 14, 0, 10),
                ModelTransform.pivot(-16, 0, 0));
        ModelPartData leftWing = body.addChild("left_wing", ModelPartBuilder.create().mirrored()
                        .uv(0, 40).cuboid(0, -1, -1, 16, 2, 2)
                        .uv(0, 44).cuboid(0, 0, 1, 16, 0, 12),
                ModelTransform.pivot(5, -3, -4));
        leftWing.addChild("tip", ModelPartBuilder.create().mirrored()
                        .uv(56, 40).cuboid(0, -0.5F, -0.5F, 14, 1, 1)
                        .uv(56, 44).cuboid(0, 0, 0.5F, 14, 0, 10),
                ModelTransform.pivot(16, 0, 0));

        float[][] legs = {{-3.5F, -5}, {3.5F, -5}, {-3.5F, 5}, {3.5F, 5}};
        for (int i = 0; i < legs.length; i++) {
            body.addChild("leg" + i, ModelPartBuilder.create().uv(66, 13).mirrored(legs[i][0] > 0).cuboid(-1.5F, 0, -1.5F, 3, 7, 3),
                    ModelTransform.of(legs[i][0], 4, legs[i][1], 0.6F, 0, 0));
        }

        ModelPartData tail1 = body.addChild("tail1", ModelPartBuilder.create().uv(0, 24).cuboid(-3, -2.5F, 0, 6, 5, 10),
                ModelTransform.pivot(0, -1, 8));
        ModelPartData tail2 = tail1.addChild("tail2", ModelPartBuilder.create().uv(32, 24).cuboid(-2, -2, 0, 4, 4, 10),
                ModelTransform.pivot(0, 0, 10));
        ModelPartData tail3 = tail2.addChild("tail3", ModelPartBuilder.create().uv(60, 24).cuboid(-1, -1.5F, 0, 2, 3, 10),
                ModelTransform.pivot(0, 0, 10));
        tail3.addChild("spade", ModelPartBuilder.create().uv(84, 24).cuboid(-3, -0.5F, 0, 6, 1, 4), ModelTransform.pivot(0, 0, 10));
        return TexturedModelData.of(data, 128, 64);
    }

    @Override
    public ModelPart getPart() {
        return root;
    }

    @Override
    public void setAngles(T entity, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
        float flap = MathHelper.cos(age * 0.25F);
        float tipFlap = MathHelper.cos(age * 0.25F - 0.9F);
        body.pivotY = 13 - flap * 1.2F;
        rightWing.roll = 0.15F + flap * 0.6F;
        leftWing.roll = -rightWing.roll;
        rightWingTip.roll = 0.1F + tipFlap * 0.45F;
        leftWingTip.roll = -rightWingTip.roll;

        float yaw = headYaw * MathHelper.RADIANS_PER_DEGREE * 0.5F;
        neck.yaw = yaw;
        head.yaw = yaw;
        head.pitch = 0.4F + headPitch * MathHelper.RADIANS_PER_DEGREE * 0.5F;
        // Mordisco: la mandíbula se abre y la cabeza se lanza adelante.
        float bite = MathHelper.sin(handSwingProgress * MathHelper.PI);
        jaw.pitch = 0.15F + 0.15F * MathHelper.sin(age * 0.1F) + bite * 0.6F;
        head.pitch -= bite * 0.4F;
        neck.pitch = -bite * 0.25F;

        // La cola se arrastra al girar (cada segmento con un tick más de retraso).
        tail1.yaw = MathHelper.sin(age * 0.12F) * 0.15F + ChainBuffer.sway(entity, 0);
        tail2.yaw = MathHelper.sin(age * 0.12F - 0.8F) * 0.2F + ChainBuffer.sway(entity, 1);
        tail3.yaw = MathHelper.sin(age * 0.12F - 1.6F) * 0.25F + ChainBuffer.sway(entity, 2);
        neck.yaw -= ChainBuffer.sway(entity, 0) * 0.3F;
        tail2.pitch = -0.08F;
        tail3.pitch = -0.08F;
    }
}
