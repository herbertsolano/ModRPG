package com.mimod.client;

import com.mimod.farm.Diet;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Comida (idea de AppleSkin): cuánto llena en la descripción y vista previa parpadeante en la barra de hambre. */
public final class FoodHud {
    private static final Identifier FULL = Identifier.ofVanilla("hud/food_full");
    private static final Identifier HALF = Identifier.ofVanilla("hud/food_half");

    private FoodHud() {}

    static FoodComponent food(ItemStack stack) {
        FoodComponent food = stack.get(DataComponentTypes.FOOD);
        return food == null ? null : Diet.scaled(food, Diet.factor(Diet.clientRecent, stack.getItem()));
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Diet.SyncPayload.ID, (payload, context) -> Diet.clientRecent = payload.foods());
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            FoodComponent food = food(stack);
            if (food == null) return;
            lines.add(Text.translatable("food.mimod.value", food.nutrition(), String.format("%.1f", food.saturation())).formatted(Formatting.GOLD));
            float factor = Diet.factor(Diet.clientRecent, stack.getItem());
            if (factor < 1) lines.add(Text.translatable("food.mimod.repeated", Math.round(factor * 100)).formatted(Formatting.RED));
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            var player = client.player;
            if (player == null || client.options.hudHidden || client.interactionManager == null || !client.interactionManager.hasStatusBars()
                    || player.getVehicle() instanceof LivingEntity) return;
            FoodComponent food = food(player.getMainHandStack());
            if (food == null) food = food(player.getOffHandStack());
            if (food == null) return;
            int now = player.getHungerManager().getFoodLevel(), after = Math.min(20, now + food.nutrition());
            if (after <= now) return;
            float alpha = 0.35F + 0.35F * (float) Math.sin(System.currentTimeMillis() / 160.0);
            int right = ctx.getScaledWindowWidth() / 2 + 91, y = ctx.getScaledWindowHeight() - 39;
            RenderSystem.enableBlend();
            ctx.setShaderColor(1F, 1F, 1F, alpha);
            for (int i = now / 2; i < (after + 1) / 2; i++)
                ctx.drawGuiTexture(after >= 2 * i + 2 ? FULL : HALF, right - i * 8 - 9, y, 9, 9);
            ctx.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.disableBlend();
        });
    }
}
