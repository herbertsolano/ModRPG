package com.mimod.client;

import com.mimod.decor.Supplies;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Dibuja lo que hay en el frasco: más copias apiladas cuanto más lleno está. */
public class JarRenderer implements BlockEntityRenderer<Supplies.JarEntity> {
    private final ItemRenderer items;

    public JarRenderer(BlockEntityRendererFactory.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(Supplies.JarEntity jar, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertices, int light, int overlay) {
        if (jar.stack.isEmpty()) return;
        int copies = 1 + Math.min(4, jar.stack.getCount() * 4 / Math.max(1, jar.stack.getMaxCount()));
        for (int i = 0; i < copies; i++) {
            matrices.push();
            matrices.translate(0.5, 0.12 + i * 0.12, 0.5);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 67));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            matrices.scale(0.4F, 0.4F, 0.4F);
            items.renderItem(jar.stack, ModelTransformationMode.FIXED, light, overlay, matrices, vertices, jar.getWorld(), i);
            matrices.pop();
        }
    }
}
