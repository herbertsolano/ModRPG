package com.mimod.client;

import com.mimod.info.RecipeLookup;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Visor de recetas (R / U): a la izquierda cómo se hace o en qué se usa el objeto elegido y a la derecha todos los objetos con buscador.
 * Clic izquierdo en cualquier objeto = su receta; derecho = sus usos.
 */
public class RecipeViewerScreen extends MenuScreen {
    private static final int CELL = UiLayout.CELL, GRID_Y = 64;
    private Item focus;
    private boolean uses;
    private List<RecipeEntry<?>> recipes = List.of();
    private List<Ingredient> ingredients = List.of();
    private int index, panelW;
    private ItemGrid subject, inputs, result;
    private Ui.Button how, usedIn, previous, next;

    public RecipeViewerScreen(Item focus, boolean uses) {
        super(Tab.RECIPES, 560, 320);
        this.focus = focus;
        this.uses = uses;
    }

    static void open(Item item, boolean uses) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof RecipeViewerScreen viewer) {
            viewer.select(item, uses);
            return;
        }
        if (client.currentScreen instanceof HandledScreen) client.player.closeHandledScreen();
        client.setScreen(new RecipeViewerScreen(item, uses));
    }

    @Override
    protected void build() {
        ItemGrid.Click look = (i, stack, button) -> {
            if (!stack.isEmpty()) select(stack.getItem(), button == 1);
        };
        int cols = Math.clamp((right() - left() - 132) / CELL, 5, 16), listX = right() - cols * CELL - 2 - Scroll.WIDTH;
        ItemPanel list = new ItemPanel(look);
        list.place(listX, top(), cols, (bottom() - top() - 18) / CELL);
        addDrawableChild(list.field);
        addDrawableChild(list.grid);
        panelW = listX - 10 - left();
        subject = addDrawableChild(new ItemGrid(left(), top(), 1, 1, look).slots());
        inputs = addDrawableChild(new ItemGrid(left(), top(), 1, 1, look).slots());
        result = addDrawableChild(new ItemGrid(left(), top(), 1, 1, look).slots());
        int half = panelW / 2;
        how = button(left(), top() + 22, half - 1, 15, Text.translatable("screen.mimod.recipes.how"), () -> select(focus, false));
        usedIn = button(left() + half + 1, top() + 22, half - 1, 15, Text.translatable("screen.mimod.recipes.uses"), () -> select(focus, true));
        previous = button(left(), bottom() - 15, 20, 15, Text.literal("<"), () -> turn(-1));
        next = button(left() + panelW - 20, bottom() - 15, 20, 15, Text.literal(">"), () -> turn(1));
        select(focus, uses);
    }

    private void select(Item item, boolean uses) {
        var manager = client.world.getRecipeManager();
        recipes = item == null ? List.of() : uses ? RecipeLookup.usesOf(manager, item) : RecipeLookup.recipesFor(manager, item, client.world.getRegistryManager());
        focus = item;
        this.uses = uses;
        index = 0;
        how.pick(!uses).visible = usedIn.pick(uses).visible = subject.visible = item != null;
        if (item != null) subject.show(List.of(new ItemStack(item)));
        turn(0);
    }

    private void turn(int by) {
        inputs.visible = result.visible = !recipes.isEmpty();
        previous.visible = next.visible = recipes.size() > 1;
        if (recipes.isEmpty()) return;
        index = Math.floorMod(index + by, recipes.size());
        Recipe<?> recipe = recipes.get(index).value();
        ingredients = RecipeLookup.ingredients(recipe);
        int cols = RecipeLookup.width(recipe), rows = Math.max(1, (ingredients.size() + cols - 1) / cols);
        int x0 = left() + (panelW - (cols + 1) * CELL - 30) / 2;
        inputs.resize(x0, top() + GRID_Y + (3 - rows) * CELL / 2, cols, rows);
        result.resize(x0 + cols * CELL + 30, top() + GRID_Y + CELL, 1, 1);
        result.show(List.of(RecipeLookup.result(recipe, client.world.getRegistryManager())));
        tick();
    }

    /** Los ingredientes con varias opciones van cambiando cada segundo. */
    @Override
    public void tick() {
        long second = client.world.getTime() / 20;
        inputs.show(ingredients.stream().map(Ingredient::getMatchingStacks)
                .map(options -> options.length == 0 ? ItemStack.EMPTY : options[(int) (second % options.length)]).toList());
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        if (focus == null) {
            Ui.wrap(ctx, Text.translatable("screen.mimod.recipes.help", Keys.RECIPES.getBoundKeyLocalizedText(), Keys.USES.getBoundKeyLocalizedText()), left(), top() + 2, panelW, Ui.MUTED);
            return;
        }
        Ui.fit(ctx, focus.getName(), left() + 23, top() + 6, panelW - 23, Ui.BRASS);
        if (recipes.isEmpty()) {
            Ui.wrap(ctx, Text.translatable("screen.mimod.recipes.none"), left(), top() + 46, panelW, Ui.MUTED);
            return;
        }
        Recipe<?> recipe = recipes.get(index).value();
        String type = RecipeLookup.type(recipe);
        ctx.drawItem(recipe.createIcon(), left() + 1, top() + 42);
        Ui.fit(ctx, Text.translatableWithFallback("recipeviewer.mimod." + type, type), left() + 23, top() + 46, panelW - 23, Ui.TEXT);
        Ui.arrow(ctx, result.getX() - 26, result.getY() + 5, 1);
        if (recipes.size() > 1) Ui.center(ctx, Text.literal((index + 1) + "/" + recipes.size()), left() + panelW / 2, bottom() - 11, Ui.MUTED);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (mx > left() + panelW) return super.mouseScrolled(mx, my, horizontal, vertical);
        turn(-(int) Math.signum(vertical));
        return true;
    }
}
