package com.mimod.client;

import com.mimod.entity.SerpentBody;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import static com.mimod.DragonRealmMod.id;

/** Renderer para cualquier criatura con un {@link RigDefinition}: textura, capa brillante y objetos en la mano. */
public class RigRenderer<T extends MobEntity> extends MobEntityRenderer<T, RigModel<T>> {
    private final RigDefinition definition;
    private final Identifier texture;

    public RigRenderer(EntityRendererFactory.Context ctx, RigDefinition definition, EntityModelLayer layer) {
        super(ctx, new RigModel<>(ctx.getPart(layer), definition), definition.shadow());
        this.definition = definition;
        this.texture = id("textures/entity/" + definition.name() + ".png");
        if (definition.glow()) addFeature(new GlowFeature<>(this, id("textures/entity/" + definition.name() + "_glow.png")));
        if (definition.heldItems()) addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
    }

    @Override
    public Identifier getTexture(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float tickDelta) {
        float s = definition.scale() * (definition.slimeSize() && entity instanceof SlimeEntity slime ? slime.getSize() : 1.0F)
                * (entity.isBaby() ? 0.5F : 1.0F);
        matrices.scale(s, s, s);
    }

    @Override
    protected float getLyingAngle(T entity) {
        return entity instanceof SerpentBody.Owner ? 0F : super.getLyingAngle(entity);
    }

    @Override
    protected void setupTransforms(T entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale) {
        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
        if (definition.followPitch()) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(entity.getPitch(tickDelta)));
    }
}
