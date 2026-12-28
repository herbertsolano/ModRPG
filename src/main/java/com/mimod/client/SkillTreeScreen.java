package com.mimod.client;

import com.mimod.rpg.SkillTree;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Árbol de habilidades: tres ramas con sus nodos unidos por líneas; clic en un nodo = aprender un rango. */
public class SkillTreeScreen extends MenuScreen {
    static Map<String, Integer> ranks = Map.of();
    static int points;
    private static final String[] BRANCHES = {"warrior", "explorer", "guardian"};
    private static final int ROW = 28, INDENT = 7;

    /** Nodo con su profundidad y la fila de su padre (-1 si es la raíz). */
    private record Leaf(SkillTree.Node node, int depth, int parent) {}

    public SkillTreeScreen() {
        super(Tab.TREE);
    }

    static void onSync(SkillTree.SyncPayload payload) {
        ranks = Map.copyOf(payload.ranks());
        points = payload.points();
    }

    /** Rama en profundidad: cada hijo justo debajo de su padre, así las líneas no se cruzan. */
    private static void grow(List<SkillTree.Node> nodes, String parent, int depth, int row, List<Leaf> out) {
        for (SkillTree.Node node : nodes) if (java.util.Objects.equals(node.parent(), parent)) {
            out.add(new Leaf(node, depth, row));
            grow(nodes, node.id(), depth + 1, out.size() - 1, out);
        }
    }

    private static int rank(String id) {
        return ranks.getOrDefault(id, 0);
    }

    private static boolean open(SkillTree.Node node) {
        return node.parent() == null || rank(node.parent()) > 0;
    }

    @Override
    protected Text summary() {
        return Text.translatable("skill_tree.mimod.points", points);
    }

    private int columnW() {
        return (right() - left() + UiLayout.PAD) / BRANCHES.length;
    }

    @Override
    protected void build() {
        for (int b = 0; b < BRANCHES.length; b++) {
            List<Leaf> leaves = new ArrayList<>();
            grow(SkillTree.branch(b), null, 0, -1, leaves);
            rows(new Rows(left() + b * columnW(), top() + 13, columnW() - UiLayout.PAD, bottom() - top() - 35, ROW, leaves::size,
                    (ctx, i, x, y, w, mx) -> leaf(ctx, leaves, i, x, y, w, mx))
                    .plain().choose(i -> false, i -> ClientPlayNetworking.send(new SkillTree.LearnPayload(leaves.get(i).node().id()))));
        }
        button((left() + right()) / 2 - 65, bottom() - 16, 130, 16, Text.translatable("skill_tree.mimod.reset_button", SkillTree.RESET_LEVELS),
                () -> ClientPlayNetworking.send(new SkillTree.LearnPayload("reset")));
    }

    private void leaf(DrawContext ctx, List<Leaf> leaves, int i, int x, int y, int w, int mx) {
        Leaf leaf = leaves.get(i);
        SkillTree.Node node = leaf.node();
        int rank = rank(node.id()), in = leaf.depth() * INDENT;
        boolean open = open(node), full = rank == node.maxRank(), ready = open && !full && points >= node.cost();
        if (leaf.parent() >= 0) {
            int line = x + in - INDENT + 3, color = open ? Ui.BRASS : Ui.LINE;
            ctx.fill(line, y - (i - leaf.parent()) * ROW + ROW - 2, line + 1, y + 12, color);
            ctx.fill(line, y + 12, x + in, y + 13, color);
        }
        Ui.card(ctx, x + in, y, w - in, ROW - 4, ready && mx >= 0, full);
        Ui.fit(ctx, Text.translatable(node.key()), x + in + 5, y + 4, w - in - 8, full ? Ui.BRASS : ready ? Ui.TEXT : open ? Ui.MUTED : Ui.OFF);
        for (int p = 0; p < node.maxRank(); p++) Ui.bar(ctx, x + in + 5 + p * 8, y + 16, 6, 3, p < rank ? 1 : 0, Ui.BRASS);
        if (mx < 0) return;
        Text state = !open ? Text.translatable("skill_tree.mimod.locked").formatted(Formatting.RED)
                : full ? Text.translatable("skill_tree.mimod.maxed").formatted(Formatting.GOLD)
                : Text.translatable("skill_tree.mimod.cost", node.cost()).formatted(ready ? Formatting.GREEN : Formatting.RED);
        Ui.tip(Text.translatable(node.key()).append(" " + rank + "/" + node.maxRank()).formatted(Formatting.GOLD), Text.translatable(node.key() + ".desc"), state);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        for (int b = 0; b < BRANCHES.length; b++) Ui.text(ctx, Text.translatable("skill_tree.mimod.branch." + BRANCHES[b]), left() + b * columnW(), top() + 1, Ui.BRASS);
    }
}
