package com.mimod.client;

import com.mimod.dusk.DuskFarm;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.RotationAxis;

/** Dibuja la pieza colgada del tendedero, en el plano del travesaño. */
public class DryingRackRenderer implements BlockEntityRenderer<DuskFarm.RackEntity> {
    private final ItemRenderer items;

    public DryingRackRenderer(BlockEntityRendererFactory.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(DuskFarm.RackEntity rack, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertices, int light, int overlay) {
        if (rack.item.isEmpty()) return;
        matrices.push();
        matrices.translate(0.5, 0.55, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-rack.getCachedState().get(Properties.HORIZONTAL_FACING).asRotation()));
        matrices.scale(0.6F, 0.6F, 0.6F);
        items.renderItem(rack.item, ModelTransformationMode.FIXED, light, overlay, matrices, vertices, rack.getWorld(), 0);
        matrices.pop();
    }
}
