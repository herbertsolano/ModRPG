package com.mimod.client;

import com.mimod.decor.Decorations;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;

import java.util.List;

/** Dibuja lo que hay dentro del cesto: hasta 9 objetos de pie en una cuadrícula de 3x3, asomando por el borde. */
public class BasketRenderer implements BlockEntityRenderer<Decorations.BasketEntity> {
    private final ItemRenderer items;

    public BasketRenderer(BlockEntityRendererFactory.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(Decorations.BasketEntity basket, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertices, int light, int overlay) {
        List<ItemStack> stacks = basket.shown();
        for (int i = 0; i < stacks.size(); i++) {
            matrices.push();
            // De pie y un poco inclinados, asomando por encima del borde (las paredes miden 9/16).
            matrices.translate(0.3 + (i % 3) * 0.2, 0.42 + (i % 2) * 0.03, 0.3 + (i / 3) * 0.2);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 47 % 360));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-15));
            matrices.scale(0.5F, 0.5F, 0.5F);
            items.renderItem(stacks.get(i), ModelTransformationMode.FIXED, light, overlay, matrices, vertices, basket.getWorld(), i);
            matrices.pop();
        }
    }
}
