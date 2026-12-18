package com.mimod.client;

import com.mimod.rpg.SkillTree;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

/** Árbol de habilidades (botón en la pantalla de clases): 3 columnas, clic en un nodo = aprender un rango. */
public class SkillTreeScreen extends Screen {
    public static Map<String, Integer> ranks = new HashMap<>();
    public static int points;
    private static final String[] BRANCHES = {"warrior", "explorer", "guardian"};

    public SkillTreeScreen() {
        super(Text.translatable("skill_tree.mimod.title"));
    }

    public static void onSync(SkillTree.SyncPayload payload) {
        ranks = new HashMap<>(payload.ranks());
        points = payload.points();
        if (net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof SkillTreeScreen screen) screen.clearAndInit();
    }

    @Override
    protected void init() {
        for (int b = 0; b < BRANCHES.length; b++) {
            int x = width / 2 - 165 + b * 112, y = height / 2 - 60;
            for (SkillTree.Node node : SkillTree.branch(b)) {
                int rank = ranks.getOrDefault(node.id(), 0);
                boolean open = node.parent() == null || ranks.getOrDefault(node.parent(), 0) > 0;
                Text label = Text.translatable(node.key()).append(" " + rank + "/" + node.maxRank());
                Text tip = Text.translatable(node.key() + ".desc").append("\n")
                        .append(Text.translatable("skill_tree.mimod.cost", node.cost()));
                ButtonWidget button = ButtonWidget.builder(label, w -> ClientPlayNetworking.send(new SkillTree.LearnPayload(node.id())))
                        .dimensions(x + (node.parent() == null ? 0 : 6), y, 104, 20).tooltip(Tooltip.of(tip)).build();
                button.active = open && rank < node.maxRank() && points >= node.cost();
                addDrawableChild(button);
                y += 24;
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("skill_tree.mimod.reset_button", SkillTree.RESET_LEVELS),
                w -> ClientPlayNetworking.send(new SkillTree.LearnPayload("reset"))).dimensions(width / 2 - 60, height / 2 + 66, 120, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 96, 0xFFD700);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("skill_tree.mimod.points", points), width / 2, height / 2 - 84, 0xFFFFFF);
        for (int b = 0; b < BRANCHES.length; b++) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("skill_tree.mimod.branch." + BRANCHES[b]),
                    width / 2 - 113 + b * 112, height / 2 - 72, 0xFFAA00);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
