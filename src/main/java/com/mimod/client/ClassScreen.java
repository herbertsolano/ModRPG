package com.mimod.client;

import com.mimod.rpg.Classes;
import com.mimod.rpg.Classes.PlayerClass;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Pantalla para elegir clase (tecla Y) y HUD con el tiempo de espera de las 3 habilidades. */
public class ClassScreen extends Screen {
    /** Lo último que mandó el servidor: clase y ticks de espera (se descuentan solos en el cliente). */
    public static int chosen;
    public static final int[] COOLDOWN = new int[3];
    /** Maná y hechizo elegido (de Magic.SyncPayload). */
    public static int mana, maxMana, spell = -1;

    public ClassScreen() {
        super(Text.translatable("class.mimod.title"));
    }

    public static void onSync(Classes.SyncPayload p) {
        chosen = p.chosen();
        COOLDOWN[0] = p.cd0();
        COOLDOWN[1] = p.cd1();
        COOLDOWN[2] = p.cd2();
    }

    public static void tickCooldowns() {
        for (int i = 0; i < 3; i++) if (COOLDOWN[i] > 0) COOLDOWN[i]--;
    }

    @Override
    protected void init() {
        PlayerClass[] all = PlayerClass.values();
        for (int i = 1; i < all.length; i++) {
            int id = i;
            int x = width / 2 - 170 + (i - 1) * 86, y = height / 2 - 10;
            ButtonWidget button = ButtonWidget.builder(Text.translatable("class.mimod." + all[i].key()), b -> {
                ClientPlayNetworking.send(new Classes.ChoosePayload(id));
                close();
            }).dimensions(x, y, 82, 20).tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(
                    Text.translatable("class.mimod." + all[i].key() + ".desc"))).build();
            button.active = id != chosen;
            addDrawableChild(button);
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("skill_tree.mimod.title"), b -> client.setScreen(new SkillTreeScreen()))
                .dimensions(width / 2 - 60, height / 2 + 36, 120, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 60, 0xFFD700);
        Text current = chosen == 0 ? Text.translatable("class.mimod.none")
                : Text.translatable("class.mimod." + PlayerClass.values()[chosen].key());
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("class.mimod.current", current), width / 2, height / 2 - 42, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, chosen == 0 ? Text.translatable("class.mimod.free")
                : Text.translatable("class.mimod.cost", Classes.CHANGE_COST), width / 2, height / 2 - 28, 0xAAAAAA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("class.mimod.keys", Classes.UNLOCK_LEVEL[1], Classes.UNLOCK_LEVEL[2]),
                width / 2, height / 2 + 20, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Barra de maná encima de las casillas de habilidad (solo si eres mago, llevas báculo o te falta maná) y el hechizo elegido. */
    private static void renderMana(DrawContext ctx, MinecraftClient client) {
        boolean staff = client.player.getMainHandStack().getItem() instanceof com.mimod.magic.Magic.StaffItem;
        if (maxMana <= 0 || !(staff || chosen == PlayerClass.MAGE.ordinal() || mana < maxMana)) return;
        int w = 64, x = ctx.getScaledWindowWidth() / 2 + 96, y = ctx.getScaledWindowHeight() - 26;
        ctx.fill(x, y, x + w, y + 3, 0xAA000000);
        ctx.fill(x, y, x + w * Math.min(mana, maxMana) / maxMana, y + 3, 0xFF3070FF);
        if (staff && spell >= 0) {
            Text name = com.mimod.magic.Magic.Spell.values()[spell].title();
            ctx.drawTextWithShadow(client.textRenderer, Text.translatable("spell.mimod.hud", name, mana, maxMana), x, y - 10, 0xB0C8FF);
        }
    }

    /** Tres casillas abajo a la derecha de la barra: la tecla, oscurecida y con segundos mientras espera. */
    public static void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        renderMana(ctx, client);
        if (chosen == 0) return;
        String[] keys = {DragonRealmClient.ABILITY_KEYS[0].getBoundKeyLocalizedText().getString(),
                DragonRealmClient.ABILITY_KEYS[1].getBoundKeyLocalizedText().getString(),
                DragonRealmClient.ABILITY_KEYS[2].getBoundKeyLocalizedText().getString()};
        int x0 = ctx.getScaledWindowWidth() / 2 + 96, y = ctx.getScaledWindowHeight() - 22;
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * 22;
            boolean locked = client.player.experienceLevel < Classes.UNLOCK_LEVEL[i] && !client.player.isCreative();
            ctx.fill(x, y, x + 20, y + 20, locked ? 0xAA400000 : COOLDOWN[i] > 0 ? 0xAA202020 : 0xAA305070);
            ctx.drawBorder(x, y, 20, 20, 0xFFFFD700);
            var tr = client.textRenderer;
            String label = COOLDOWN[i] > 0 ? String.valueOf((COOLDOWN[i] + 19) / 20) : keys[i];
            ctx.drawCenteredTextWithShadow(tr, label, x + 10, y + 6, COOLDOWN[i] > 0 || locked ? 0x888888 : 0xFFFFFF);
        }
    }
}
