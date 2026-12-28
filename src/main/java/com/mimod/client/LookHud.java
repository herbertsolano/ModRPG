package com.mimod.client;

import com.mimod.info.LookInfo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.List;

/** Panel arriba al centro con lo que miras: icono, nombre, herramienta o vida y el mod al que pertenece. O lo oculta. */
final class LookHud {
    private LookHud() {}

    static void render(DrawContext ctx, MinecraftClient client) {
        List<Text> lines;
        ItemStack icon;
        if (client.crosshairTarget instanceof EntityHitResult entity) {
            lines = LookInfo.entity(entity.getEntity());
            icon = egg(entity.getEntity().getType());
        } else if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var state = client.world.getBlockState(hit.getBlockPos());
            if (state.isAir()) return;
            lines = LookInfo.block(client.world, hit.getBlockPos(), client.player);
            icon = new ItemStack(state.getBlock());
        } else return;
        int left = icon.isEmpty() ? 6 : 26, w = left + 6 + lines.stream().mapToInt(client.textRenderer::getWidth).max().orElse(0);
        int h = Math.max(24, lines.size() * 10 + 6), x = (ctx.getScaledWindowWidth() - w) / 2, y = 4;
        Ui.frame(ctx, x, y, w, h, Ui.PANEL, Ui.LINE);
        ctx.fill(x, y, x + 2, y + h, Ui.BRASS);
        ctx.drawItem(icon, x + 6, y + (h - 16) / 2);
        for (int i = 0; i < lines.size(); i++) Ui.text(ctx, lines.get(i), x + left, y + 4 + i * 10, i == 0 ? Ui.TEXT : Ui.MUTED);
    }

    /** Huevo de una criatura, que hace de icono suyo; vacío si no tiene. */
    static ItemStack egg(EntityType<?> type) {
        SpawnEggItem egg = SpawnEggItem.forEntity(type);
        return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
    }
}
