package com.mimod.client;

import com.mimod.info.LookInfo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.List;

/** Panel arriba al centro con lo que miras: icono, nombre, herramienta o vida y el mod al que pertenece. */
public final class LookHud {
    private LookHud() {}

    public static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!ClientConfig.lookHud || client.player == null || client.world == null || client.options.hudHidden || client.currentScreen != null) return;
        HitResult hit = client.crosshairTarget;
        List<Text> lines;
        ItemStack icon;
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            var state = client.world.getBlockState(block.getBlockPos());
            if (state.isAir()) return;
            lines = LookInfo.block(client.world, block.getBlockPos(), client.player);
            icon = new ItemStack(state.getBlock().asItem());
        } else if (hit instanceof EntityHitResult entity) {
            lines = LookInfo.entity(entity.getEntity());
            SpawnEggItem egg = SpawnEggItem.forEntity(entity.getEntity().getType());
            icon = egg == null ? ItemStack.EMPTY : new ItemStack(egg);
        } else {
            return;
        }
        var font = client.textRenderer;
        int textW = lines.stream().mapToInt(font::getWidth).max().orElse(0);
        int left = icon.isEmpty() ? 6 : 26;
        int w = left + textW + 6, h = Math.max(24, lines.size() * 10 + 6);
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 4;
        ctx.fill(x, y, x + w, y + h, 0xD0100818);
        ctx.drawBorder(x, y, w, h, 0xFF5A30A0);
        if (!icon.isEmpty()) ctx.drawItem(icon, x + 5, y + (h - 16) / 2);
        for (int i = 0; i < lines.size(); i++) ctx.drawText(font, lines.get(i), x + left, y + 4 + i * 10, 0xFFFFFFFF, true);
    }
}
