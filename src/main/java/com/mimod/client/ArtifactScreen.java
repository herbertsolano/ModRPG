package com.mimod.client;

import com.mimod.artifact.ArtifactInventory;
import com.mimod.artifact.ArtifactItem;
import com.mimod.artifact.ArtifactScreenHandler;
import com.mimod.artifact.ArtifactSlot;
import com.mimod.item.ModItems;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

import java.util.Map;

/** Artefactos (K): tu personaje, las cinco ranuras con la silueta de lo que admiten y la vida que suman. */
public class ArtifactScreen extends StationScreen<ArtifactScreenHandler> {
    private static final Map<ArtifactSlot, Item> GHOSTS = Map.of(ArtifactSlot.RING, ModItems.LIFE_RING,
            ArtifactSlot.NECKLACE, ModItems.VITALITY_AMULET, ArtifactSlot.BELT, ModItems.VOID_BELT, ArtifactSlot.CHARM, ModItems.DRAGON_TALISMAN);

    public ArtifactScreen(ArtifactScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        Tab.rail(this::addDrawableChild, Tab.ARTIFACTS, x, height);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.creature(ctx, client.player, x + 8, y + 18, 50, 52, mx, my);
        for (Slot slot : handler.slots) {
            if (!(slot.inventory instanceof ArtifactInventory) || slot.hasStack()) continue;
            ArtifactSlot kind = ArtifactSlot.LAYOUT[slot.getIndex()];
            ctx.drawItem(new ItemStack(GHOSTS.get(kind)), x + slot.x, y + slot.y);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, 0, 200);
            ctx.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, Ui.WELL & 0xC0FFFFFF);
            ctx.getMatrices().pop();
            if (over(slot.x, slot.y, 16, 16, mx, my)) Ui.tip(Text.translatable("artifact.mimod.slot", kind.label()));
        }
        Ui.fit(ctx, Text.translatable("screen.mimod.artifacts.bonus", ArtifactItem.hearts(handler.artifacts.totalHealth())),
                x + ArtifactScreenHandler.FIRST_X, y + ArtifactScreenHandler.SLOT_Y + 24, 104, Ui.GOOD);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return Tab.press(Tab.ARTIFACTS, this, key, scan) || super.keyPressed(key, scan, modifiers);
    }
}
