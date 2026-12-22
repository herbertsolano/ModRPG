package com.mimod.client;

import com.mimod.config.ServerConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

/** Opciones del mod (tecla X): las del cliente se guardan aquí; las del servidor solo las cambia un operador y llegan sincronizadas. */
public class ModOptionsScreen extends Screen {
    public ModOptionsScreen() {
        super(Text.translatable("options.mimod.title"));
    }

    private static Text onOff(boolean value) {
        return value ? ScreenTexts.ON : ScreenTexts.OFF;
    }

    @Override
    protected void init() {
        int left = width / 2 - 155, right = width / 2 + 5, y = 48;
        // cliente
        addDrawableChild(ButtonWidget.builder(label("lookHud", onOff(ClientConfig.lookHud)), b -> {
            ClientConfig.lookHud = !ClientConfig.lookHud;
            ClientConfig.save();
            b.setMessage(label("lookHud", onOff(ClientConfig.lookHud)));
        }).dimensions(left, y, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(label("miniMap", onOff(MiniMapHud.visible)), b -> {
            MiniMapHud.visible = !MiniMapHud.visible;
            ClientConfig.save();
            b.setMessage(label("miniMap", onOff(MiniMapHud.visible)));
        }).dimensions(left, y + 24, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(label("itemPanel", onOff(ClientConfig.itemPanel)), b -> {
            ClientConfig.itemPanel = !ClientConfig.itemPanel;
            ClientConfig.save();
            b.setMessage(label("itemPanel", onOff(ClientConfig.itemPanel)));
        }).dimensions(left, y + 48, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(label("durability", Text.translatable("tooltip.mimod.durability_mode." + ClientConfig.durability.name().toLowerCase())), b -> {
            ClientConfig.durability = ClientConfig.durability.next();
            ClientConfig.save();
            b.setMessage(label("durability", Text.translatable("tooltip.mimod.durability_mode." + ClientConfig.durability.name().toLowerCase())));
        }).dimensions(left, y + 72, 150, 20).build());
        // servidor
        boolean op = client != null && client.player != null && client.player.hasPermissionLevel(2);
        int row = 0, step = Math.min(24, (height - 34 - y) / ServerConfig.Option.values().length); // que quepan todas sobre «Hecho»
        for (ServerConfig.Option option : ServerConfig.Option.values()) {
            ButtonWidget button = ButtonWidget.builder(serverLabel(option, ServerConfig.get(option)), b -> {
                int value = option.next(ServerConfig.get(option));
                ClientPlayNetworking.send(new ServerConfig.SetPayload(option.ordinal(), value));
                b.setMessage(serverLabel(option, value));
            }).dimensions(right, y + step * row++, 150, Math.min(20, step - 1)).build();
            button.active = op;
            addDrawableChild(button);
        }
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, b -> close()).dimensions(width / 2 - 100, height - 30, 200, 20).build());
    }

    private static Text label(String key, Text value) {
        return Text.translatable("options.mimod." + key).append(": ").append(value);
    }

    private static Text serverLabel(ServerConfig.Option option, int value) {
        return label(option.key, option.toggle() ? onOff(value != 0) : Text.literal(String.valueOf(value)));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("options.mimod.client"), width / 2 - 80, 34, 0xFFD27F);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("options.mimod.server"), width / 2 + 80, 34, 0xFFD27F);
        if (client != null && client.player != null && !client.player.hasPermissionLevel(2))
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("options.mimod.op_only"), width / 2 - 80, 150, 0xA0A0A0);
    }
}
