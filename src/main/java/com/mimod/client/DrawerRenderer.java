package com.mimod.client;

import com.mimod.storage.Drawers;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

/** Frente del cajón: el objeto de cada nivel, su cantidad (salvo con la llave de ocultar) y la barra de llenado con su mejora. */
public class DrawerRenderer implements BlockEntityRenderer<Drawers.DrawerEntity> {
    private final ItemRenderer items;
    private final TextRenderer text;

    public DrawerRenderer(BlockEntityRendererFactory.Context context) {
        items = context.getItemRenderer();
        text = context.getTextRenderer();
    }

    @Override
    public void render(Drawers.DrawerEntity drawer, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertices, int light, int overlay) {
        if (drawer.tiers.isEmpty() || drawer.getWorld() == null) return;
        Direction facing = drawer.getCachedState().get(Properties.HORIZONTAL_FACING);
        int frontLight = WorldRenderer.getLightmapCoordinates(drawer.getWorld(), drawer.getPos().offset(facing));
        int n = drawer.tiers.size();
        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        // como los carteles: en este marco el frente es +z (texto con escala (s, -s, s))
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
        matrices.translate(0, 0, 0.505);
        for (int i = 0; i < n; i++) {
            float y = n == 1 ? 0.08F : 0.5F - (i + 0.5F) / n;
            float size = n == 1 ? 0.5F : 0.85F / n;
            matrices.push();
            matrices.translate(0, y, 0);
            matrices.scale(size, size, 0.01F);
            items.renderItem(drawer.tiers.get(i).item(), ModelTransformationMode.GUI, frontLight, overlay, matrices, vertices, drawer.getWorld(), 0);
            matrices.pop();
            if (!drawer.hidden) {
                String label = Drawers.shortCount(drawer.available(i));
                matrices.push();
                matrices.translate(n == 1 ? 0 : 0.3, n == 1 ? -0.3 : y, 0.002);
                matrices.scale(0.012F, -0.012F, 0.012F);
                text.draw(label, -text.getWidth(label) / 2F, -4, 0xFFFFFF, false, matrices.peek().getPositionMatrix(), vertices,
                        TextRenderer.TextLayerType.NORMAL, 0, frontLight);
                matrices.pop();
            }
        }
        if (drawer.upgrades.contains(Drawers.Upgrade.FILL)) {
            float fill = Math.min(1F, drawer.count / (float) drawer.capacity());
            String bar = "▮".repeat(Math.round(fill * 10)) + "▯".repeat(10 - Math.round(fill * 10));
            matrices.push();
            matrices.translate(0, -0.42, 0.002);
            matrices.scale(0.008F, -0.008F, 0.008F);
            text.draw(bar, -text.getWidth(bar) / 2F, 0, fill > 0.9F ? 0xFF5555 : 0x55FF55, false, matrices.peek().getPositionMatrix(), vertices,
                    TextRenderer.TextLayerType.NORMAL, 0, frontLight);
            matrices.pop();
        }
        matrices.pop();
    }
}
