package com.mimod.client;

import com.mimod.rpg.Classes;
import com.mimod.rpg.Classes.PlayerClass;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Clase de personaje (Y): las cuatro clases con sus ventajas y habilidades; clic = elegir. */
public class ClassScreen extends MenuScreen {
    private static final Item[] ICONS = {Items.BARRIER, Items.IRON_SWORD, Items.BLAZE_ROD, Items.BOW, Items.FEATHER};

    public ClassScreen() {
        super(Tab.CLASS);
    }

    static Text name(int id) {
        return Text.translatable("class.mimod." + PlayerClass.values()[id].key());
    }

    @Override
    protected Text summary() {
        return Text.translatable("class.mimod.current", name(ClassHud.chosen));
    }

    @Override
    protected void build() {
        int rowH = (bottom() - top() - 24) / 4;
        rows(new Rows(left(), top(), right() - left(), rowH * 4, rowH, () -> 4, this::row).choose(i -> i + 1 == ClassHud.chosen, i -> {
            if (i + 1 != ClassHud.chosen && affordable()) ClientPlayNetworking.send(new Classes.ChoosePayload(i + 1));
        }));
    }

    private boolean affordable() {
        return ClassHud.chosen == 0 || client.player.isCreative() || client.player.experienceLevel >= Classes.CHANGE_COST;
    }

    /** Tecla de una habilidad, tal como esté puesta en Controles. */
    private static Text key(int ability) {
        return Keys.ABILITIES[ability].getBoundKeyLocalizedText();
    }

    private void row(DrawContext ctx, int i, int x, int y, int w, int mx) {
        Ui.slot(ctx, x + 9, y + 9);
        ctx.drawItem(new ItemStack(ICONS[i + 1]), x + 9, y + 9);
        Ui.text(ctx, name(i + 1), x + 34, y + 4, i + 1 == ClassHud.chosen ? Ui.BRASS : Ui.TEXT);
        Ui.wrap(ctx, Text.translatable("class.mimod." + PlayerClass.values()[i + 1].key() + ".desc", key(0), key(1), key(2)), x + 34, y + 14, w - 38, Ui.MUTED);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.fit(ctx, Text.translatable("class.mimod.keys", key(0), key(1), Classes.UNLOCK_LEVEL[1], key(2), Classes.UNLOCK_LEVEL[2]), left(), bottom() - 20, right() - left(), Ui.MUTED);
        Ui.fit(ctx, ClassHud.chosen == 0 ? Text.translatable("class.mimod.free") : Text.translatable("class.mimod.cost", Classes.CHANGE_COST),
                left(), bottom() - 9, right() - left(), affordable() ? Ui.GOOD : Ui.BAD);
    }
}
