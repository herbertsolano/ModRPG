package com.mimod.artifact;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Ranuras de artefactos (0-4) + inventario del jugador (5-40). */
public class ArtifactScreenHandler extends ScreenHandler {
    public static final int SLOT_Y = 30, FIRST_X = 68, SPACING = 21;
    public final ArtifactInventory artifacts;

    public ArtifactScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new ArtifactInventory());
    }

    public ArtifactScreenHandler(int syncId, PlayerInventory playerInventory, ArtifactInventory artifacts) {
        super(Artifacts.SCREEN_HANDLER, syncId);
        this.artifacts = artifacts;
        for (int i = 0; i < artifacts.size(); i++) {
            int index = i;
            addSlot(new Slot(artifacts, i, FIRST_X + i * SPACING, SLOT_Y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return ArtifactInventory.fits(index, stack);
                }

                @Override
                public int getMaxItemCount() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), original = stack.copy();
        int artifactCount = artifacts.size();
        if (index < artifactCount) {
            if (!insertItem(stack, artifactCount, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 0; i < artifactCount && !moved; i++) {
                Slot target = slots.get(i);
                if (!target.hasStack() && target.canInsert(stack)) {
                    target.setStack(stack.split(1));
                    moved = true;
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }
}
