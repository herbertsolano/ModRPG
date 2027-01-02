package com.mimod.client;

import com.mimod.gem.Gems;
import com.mimod.item.CraftRarity;
import com.mimod.item.ModItems;
import com.mimod.rpg.ForgeScreenHandler;
import com.mimod.rpg.ForgeScreenHandler.Action;
import com.mimod.rpg.ForgeScreenHandler.Outcome;
import com.mimod.rpg.WeaponUpgrade;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.List;

import static com.mimod.rpg.ForgeScreenHandler.*;

/** Forja de mejora: una tarjeta por mejora (nivel, rareza, gemas) con lo que hay, lo que se consigue, lo que cuesta y su botón. */
public class ForgeScreen extends StationScreen<ForgeScreenHandler> {
    private static final int CARD_X = 38, CARD_W = WIDTH - CARD_X - 8, BUTTON_W = 54, TEXT_W = CARD_W - BUTTON_W - 12;
    /** Arriba y alto de cada tarjeta, a la altura de su ranura. */
    private static final int[][] CARDS = {{19, 32}, {53, 22}, {77, 22}};
    private static final int NEWS_MS = 4000, FLASH_MS = 700;

    private final ItemStack crystal = new ItemStack(ModItems.REFINING_CRYSTAL);
    private final Ui.Button[] buttons = new Ui.Button[CARDS.length];
    private int seen;
    private long since = -NEWS_MS;
    private Text message = Text.empty();

    public ForgeScreen(ForgeScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        for (Action action : Action.values()) {
            int i = action.ordinal(), top = y + CARDS[i][0], h = CARDS[i][1];
            buttons[i] = addDrawableChild(new Ui.Button(x + CARD_X + CARD_W - BUTTON_W - 4, top + (h - 16) / 2, BUTTON_W, 16,
                    Text.translatable("screen.mimod.forge." + action.name().toLowerCase() + ".button"), () -> client.interactionManager.clickButton(handler.syncId, i)));
        }
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        ItemStack stack = handler.target();
        int crystals = ForgeScreenHandler.crystals(client.player);
        Ui.slot(ctx, x + SLOT_X, y + CRYSTAL_Y);
        ctx.drawItem(crystal, x + SLOT_X, y + CRYSTAL_Y);
        ctx.drawItemInSlot(textRenderer, crystal, x + SLOT_X, y + CRYSTAL_Y, String.valueOf(crystals));
        if (over(SLOT_X, CRYSTAL_Y, 16, 16, mx, my)) Ui.tip(crystal, null);
        for (Action action : Action.values()) {
            buttons[action.ordinal()].visible = !stack.isEmpty();
            buttons[action.ordinal()].enable(handler.ready(action, client.player));
        }
        if (stack.isEmpty()) {
            Ui.wrap(ctx, Text.translatable("screen.mimod.forge.empty"), x + CARD_X + 4, y + CARDS[0][0] + 4, CARD_W - 8, Ui.MUTED);
            return;
        }
        for (Action action : Action.values()) {
            int i = action.ordinal(), top = CARDS[i][0];
            boolean hover = over(CARD_X, top, CARD_W, CARDS[i][1], mx, my);
            Ui.card(ctx, x + CARD_X, y + top, CARD_W, CARDS[i][1], hover, false);
            switch (action) {
                case LEVEL -> level(ctx, stack, x + CARD_X + 5, y + top + 3, hover, crystals);
                case RARITY -> rarity(ctx, stack, x + CARD_X + 5, y + top + 3, hover, crystals);
                case GEM -> gems(ctx, stack, x + CARD_X + 5, y + top + 3, hover);
            }
        }
        news(ctx, stack);
    }

    private void level(DrawContext ctx, ItemStack stack, int x, int y, boolean hover, int crystals) {
        if (!WeaponUpgrade.upgradable(stack)) {
            unavailable(ctx, "level", x, y + 9, hover);
            return;
        }
        int level = WeaponUpgrade.level(stack), next = Math.min(level + 1, WeaponUpgrade.MAX);
        Ui.text(ctx, Text.translatable("screen.mimod.forge.level", next > level ? "+" + level + " → +" + next : "+" + level), x, y, Ui.BRASS);
        for (int i = 0; i < WeaponUpgrade.MAX; i++) ctx.fill(x + i * 9, y + 10, x + i * 9 + 7, y + 14, i < level ? Ui.BRASS : Ui.WELL);
        Ui.fit(ctx, WeaponUpgrade.bonus(stack, level, next), x, y + 18, TEXT_W, Ui.TEXT);
        if (next == level) {
            if (hover) Ui.tip(Text.translatable("upgrade.mimod.maxed"));
            return;
        }
        int percent = Math.round(WeaponUpgrade.CHANCE[level] * 100);
        Ui.right(ctx, Text.literal(percent + " %"), x + TEXT_W, y, percent >= 70 ? Ui.GOOD : percent >= 40 ? Ui.BRASS : Ui.BAD);
        cost(ctx, WeaponUpgrade.cost(level), crystals, x + TEXT_W, y + 9);
        if (hover) Ui.tip(Text.translatable("screen.mimod.forge.chance", percent),
                level >= WeaponUpgrade.SAFE ? Text.translatable("screen.mimod.forge.level.drop", level - 1) : Text.translatable("screen.mimod.forge.level.keep"),
                Text.translatable("screen.mimod.forge.cost", WeaponUpgrade.cost(level), crystals));
    }

    private void rarity(DrawContext ctx, ItemStack stack, int x, int y, boolean hover, int crystals) {
        CraftRarity rarity = CraftRarity.of(stack);
        Text name = plain(rarity);
        if (rarity == CraftRarity.MYTHIC) {
            Ui.text(ctx, name, x, y + 4, Ui.TEXT);
            if (hover) Ui.tip(Text.translatable("screen.mimod.forge.rarity.max"));
            return;
        }
        Ui.fit(ctx, Text.empty().append(name).append(" → ").append(plain(CraftRarity.values()[rarity.ordinal() + 1])), x, y, TEXT_W, Ui.TEXT);
        boolean gear = CraftRarity.isGear(stack);
        Ui.fit(ctx, gear ? Text.translatable("screen.mimod.forge.rarity.affixes", rarity.ordinal() + 1) : Text.translatable("screen.mimod.forge.rarity.power"),
                x, y + 9, TEXT_W - 20, Ui.MUTED);
        cost(ctx, 1, crystals, x + TEXT_W, y + 9);
        if (hover) Ui.tip(Text.translatable(gear ? "screen.mimod.forge.rarity.tip" : "screen.mimod.forge.rarity.power"), Text.translatable("screen.mimod.forge.cost", 1, crystals));
    }

    private void gems(DrawContext ctx, ItemStack stack, int x, int y, boolean hover) {
        int sockets = Gems.sockets(stack);
        if (sockets == 0) {
            unavailable(ctx, "gem", x, y + 4, hover);
            return;
        }
        List<Gems.Type> set = Gems.gems(stack);
        Ui.text(ctx, Text.translatable("screen.mimod.forge.gems", set.size(), sockets), x, y + 4, Ui.TEXT);
        for (int i = 0; i < sockets; i++) {
            int left = x + TEXT_W - (sockets - i) * 18 + 2;
            Ui.slot(ctx, left, y);
            if (i < set.size()) ctx.drawItem(new ItemStack(Gems.ITEMS.get(set.get(i))), left, y);
        }
        if (!hover) return;
        Gems.Type type = Gems.type(handler.gem().getItem());
        if (set.size() >= sockets) Ui.tip(Text.translatable("screen.mimod.forge.gem.full"));
        else if (type == null) Ui.tip(Text.translatable("screen.mimod.forge.gem.help"));
        else if (!Gems.fits(stack, type)) Ui.tip(Text.translatable("screen.mimod.forge.gem.wrong"));
        else Ui.tip(handler.gem(), null);
    }

    /** Mejora que esta pieza no admite; al señalarla dice cuáles sí. */
    private void unavailable(DrawContext ctx, String action, int x, int y, boolean hover) {
        Ui.fit(ctx, Text.translatable("screen.mimod.forge." + action + ".none"), x, y, TEXT_W, Ui.OFF);
        if (hover) Ui.tip(Text.translatable("screen.mimod.forge." + action + ".who"));
    }

    private static Text plain(CraftRarity rarity) {
        return rarity.label().copy().styled(style -> style.withBold(false));
    }

    /** Cristal pequeño y cuántos hacen falta, pegados a la derecha. */
    private void cost(DrawContext ctx, int amount, int crystals, int right, int y) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(right - 17, y, 0);
        ctx.getMatrices().scale(0.5F, 0.5F, 1);
        ctx.drawItem(crystal, 0, 0);
        ctx.getMatrices().pop();
        Ui.right(ctx, Text.literal(String.valueOf(amount)), right, y, crystals >= amount || client.player.isCreative() ? Ui.TEXT : Ui.BAD);
    }

    /** Resultado de la última mejora: mensaje bajo las tarjetas y destello en la pieza. */
    private void news(DrawContext ctx, ItemStack stack) {
        Outcome outcome = ForgeScreenHandler.outcome(handler.news());
        if (handler.news() != seen) {
            seen = handler.news();
            since = Util.getMeasuringTimeMs();
            message = outcome.message(stack);
        }
        long age = Util.getMeasuringTimeMs() - since;
        int color = outcome.good() ? Ui.GOOD : Ui.BAD;
        if (age < NEWS_MS) Ui.center(ctx, message, x + WIDTH / 2, y + 103, color);
        if (age < FLASH_MS) ctx.drawBorder(x + SLOT_X - 2, y + ITEM_Y - 2, 20, 20, color & 0xFFFFFF | (int) (255 - 255 * age / FLASH_MS) << 24);
    }
}
