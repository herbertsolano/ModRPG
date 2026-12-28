package com.mimod.artifact;

import com.mimod.ContainerMenu;
import net.minecraft.entity.player.PlayerInventory;

/** Ranuras de artefactos (0-4) + inventario del jugador (5-40). */
public class ArtifactScreenHandler extends ContainerMenu {
    public static final int SLOT_Y = 30, FIRST_X = 68, SPACING = 21;
    public final ArtifactInventory artifacts;

    public ArtifactScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new ArtifactInventory());
    }

    public ArtifactScreenHandler(int syncId, PlayerInventory playerInventory, ArtifactInventory artifacts) {
        super(Artifacts.SCREEN_HANDLER, syncId, artifacts);
        this.artifacts = artifacts;
        for (int i = 0; i < artifacts.size(); i++) {
            int index = i;
            slot(FIRST_X + i * SPACING, SLOT_Y, stack -> ArtifactInventory.fits(index, stack));
        }
        player(playerInventory, 8, 84);
    }
}
