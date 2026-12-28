package com.mimod.client;

import com.mimod.farm.Diet;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Vista previa parpadeante en la barra de hambre de lo que llenará la comida que llevas en la mano (idea de AppleSkin). */
final class FoodHud {
    private static final Identifier FULL = Identifier.ofVanilla("hud/food_full"), HALF = Identifier.ofVanilla("hud/food_half");

    private FoodHud() {}

    /** Lo que alimenta de verdad, con el castigo por repetir comida; null si no se come. */
    static FoodComponent food(ItemStack stack) {
        FoodComponent food = stack.get(DataComponentTypes.FOOD);
        return food == null ? null : Diet.scaled(food, Diet.factor(Diet.clientRecent, stack.getItem()));
    }

    static void render(DrawContext ctx, MinecraftClient client) {
        if (client.interactionManager == null || !client.interactionManager.hasStatusBars() || client.player.getVehicle() instanceof LivingEntity) return;
        FoodComponent food = food(client.player.getMainHandStack());
        if (food == null) food = food(client.player.getOffHandStack());
        if (food == null) return;
        int now = client.player.getHungerManager().getFoodLevel(), after = Math.min(20, now + food.nutrition());
        int right = ctx.getScaledWindowWidth() / 2 + 91, y = ctx.getScaledWindowHeight() - 39;
        RenderSystem.enableBlend();
        ctx.setShaderColor(1F, 1F, 1F, 0.35F + 0.35F * (float) Math.sin(System.currentTimeMillis() / 160.0));
        for (int i = now / 2; i < (after + 1) / 2; i++) ctx.drawGuiTexture(after >= 2 * i + 2 ? FULL : HALF, right - i * 8 - 9, y, 9, 9);
        ctx.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }
}
