package com.mimod.client;

import com.mimod.magic.Magic;
import com.mimod.rpg.Classes;
import com.mimod.rpg.Classes.PlayerClass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Junto a la barra de objetos: las 3 habilidades de clase con su espera y, para quien usa magia, el maná y el hechizo elegido. */
public final class ClassHud {
    private ClassHud() {}

    /** Lo último que mandó el servidor: clase y ticks de espera (se descuentan solos en el cliente). */
    public static int chosen;
    static final int[] COOLDOWN = new int[3];
    static int mana, maxMana, spell = -1;

    static void onSync(Classes.SyncPayload p) {
        chosen = p.chosen();
        COOLDOWN[0] = p.cd0();
        COOLDOWN[1] = p.cd1();
        COOLDOWN[2] = p.cd2();
    }

    static void onSync(Magic.SyncPayload p) {
        mana = p.mana();
        maxMana = p.max();
        spell = p.spell();
    }

    static void tick() {
        for (int i = 0; i < 3; i++) if (COOLDOWN[i] > 0) COOLDOWN[i]--;
    }

    static boolean ready(int slot) {
        return chosen != 0 && COOLDOWN[slot] == 0;
    }

    static void render(DrawContext ctx, MinecraftClient client) {
        int x = ctx.getScaledWindowWidth() / 2 + 96, y = ctx.getScaledWindowHeight() - 21;
        boolean staff = client.player.getMainHandStack().getItem() instanceof Magic.StaffItem;
        if (maxMana > 0 && (staff || chosen == PlayerClass.MAGE.ordinal() || mana < maxMana)) {
            Ui.bar(ctx, x, y - 5, 64, 3, mana / (double) maxMana, Ui.MANA);
            if (staff && spell >= 0) ctx.drawTextWithShadow(client.textRenderer,
                    Text.translatable("spell.mimod.hud", Magic.Spell.values()[spell].title(), mana, maxMana), x, y - 15, Ui.MANA);
        }
        if (chosen == 0) return;
        for (int i = 0; i < 3; i++, x += 22) {
            boolean locked = client.player.experienceLevel < Classes.UNLOCK_LEVEL[i] && !client.player.isCreative(), wait = COOLDOWN[i] > 0;
            Ui.frame(ctx, x, y, 20, 20, locked ? Ui.WELL : Ui.HEAD, locked || wait ? Ui.LINE : Ui.BRASS);
            if (wait) Ui.tank(ctx, x + 1, y + 1, 18, 18, 1 - COOLDOWN[i] / (double) Math.max(COOLDOWN[i], Classes.cooldown(PlayerClass.values()[chosen], i)), Ui.HOVER);
            Text label = wait ? Text.literal(String.valueOf((COOLDOWN[i] + 19) / 20)) : Keys.ABILITIES[i].getBoundKeyLocalizedText();
            Ui.center(ctx, label, x + 10, y + 6, locked || wait ? Ui.OFF : Ui.TEXT);
        }
    }
}
