package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mimod.entity.Vessels.Vessel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Barcos y aeronaves: dibuja su rig entero; las piezas {@code prop…} giran como hélice trasera y las {@code rotor…} como la de arriba. */
public class VesselRenderer extends EntityRenderer<Vessel> {
    private final RigDefinition definition;
    private final ModelPart root;
    private final List<ModelPart> props = new ArrayList<>(), rotors = new ArrayList<>();
    private final Identifier texture;

    public VesselRenderer(EntityRendererFactory.Context ctx, String name) {
        super(ctx);
        definition = RigDefinition.load(name);
        root = definition.texturedModelData().createModel();
        for (RigDefinition.Part part : definition.parts()) {
            if (part.name().startsWith("prop")) props.add(root.getChild(part.name()));
            if (part.name().startsWith("rotor")) rotors.add(root.getChild(part.name()));
        }
        texture = Identifier.of(DragonRealmMod.MOD_ID, "textures/entity/" + name + ".png");
        shadowRadius = definition.shadow();
    }

    @Override
    public void render(Vessel vessel, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        float age = vessel.age + tickDelta, turn = vessel.kind().flies && vessel.hasPassengers() && vessel.burning() ? age * 0.9F : 0;
        props.forEach(p -> p.roll = turn);
        rotors.forEach(p -> p.yaw = turn);
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - yaw));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(age * 0.05F) * 1.2F
                + MathHelper.sin(age) * Math.min(6, vessel.wobble() * 0.2F)));
        float s = definition.scale();
        matrices.scale(-s, -s, s);
        matrices.translate(0, -1.501F, 0);
        root.render(matrices, consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture)), light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
        super.render(vessel, yaw, tickDelta, matrices, consumers, light);
    }

    @Override
    public Identifier getTexture(Vessel vessel) {
        return texture;
    }
}
