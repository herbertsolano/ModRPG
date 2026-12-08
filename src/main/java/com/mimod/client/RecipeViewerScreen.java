package com.mimod.client;

import com.mimod.info.RecipeLookup;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Visor de objetos y recetas: a la derecha todos los objetos (buscador; "@mimod" filtra por mod),
 * a la izquierda las recetas del objeto elegido. Clic izquierdo / R = cómo se fabrica, clic derecho / U = en qué se usa.
 */
public class RecipeViewerScreen extends Screen {
    private static final int COLS = 9, CELL = 18, GRID_Y = 28;
    /** Búsqueda compartida con el panel de objetos del inventario ({@link ItemPanel}). */
    static String lastSearch = "";
    private static List<ItemStack> all;

    private record Spot(int x, int y, ItemStack stack) {}

    private final List<Spot> spots = new ArrayList<>();
    private List<ItemStack> shown = List.of();
    private TextFieldWidget search;
    private int page, index;
    private Item focus;
    private boolean uses;
    private List<RecipeEntry<?>> recipes = List.of();

    public RecipeViewerScreen(Item focus, boolean uses) {
        super(Text.translatable("screen.mimod.recipes"));
        this.focus = focus;
        this.uses = uses;
    }

    private int gridX() {
        return width - COLS * CELL - 8;
    }

    private int rows() {
        return Math.max(1, (height - GRID_Y - 30) / CELL);
    }

    private int pages() {
        return Math.max(1, (shown.size() + COLS * rows() - 1) / (COLS * rows()));
    }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, gridX(), 8, COLS * CELL, 14, Text.translatable("screen.mimod.recipes.search"));
        search.setText(lastSearch);
        search.setChangedListener(text -> {
            lastSearch = text;
            filter();
        });
        addDrawableChild(search);
        int by = GRID_Y + rows() * CELL + 4;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> page = Math.floorMod(page - 1, pages())).dimensions(gridX(), by, 20, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> page = Math.floorMod(page + 1, pages()))
                .dimensions(gridX() + COLS * CELL - 20, by, 20, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> turn(-1)).dimensions(10, 130, 20, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> turn(1)).dimensions(gridX() - 30, 130, 20, 16).build());
        filter();
        select(focus, uses);
    }

    private void turn(int by) {
        if (!recipes.isEmpty()) index = Math.floorMod(index + by, recipes.size());
    }

    private void filter() {
        shown = matching(search.getText());
        page = 0;
    }

    /** Todos los objetos cuyo nombre contiene {@code query} ({@code @mod} filtra por mod). */
    static List<ItemStack> matching(String query) {
        if (all == null) all = Registries.ITEM.stream().filter(i -> i != Items.AIR).map(ItemStack::new).toList();
        String q = query.toLowerCase(Locale.ROOT).trim();
        return all.stream().filter(stack -> q.isEmpty() || (q.startsWith("@")
                ? Registries.ITEM.getId(stack.getItem()).getNamespace().contains(q.substring(1))
                : stack.getName().getString().toLowerCase(Locale.ROOT).contains(q))).toList();
    }

    private void select(Item item, boolean uses) {
        if (item == null || client == null || client.world == null) return;
        var manager = client.world.getRecipeManager();
        recipes = uses ? RecipeLookup.usesOf(manager, item) : RecipeLookup.recipesFor(manager, item, client.world.getRegistryManager());
        focus = item;
        this.uses = uses;
        index = 0;
    }

    private ItemStack cycle(Ingredient ingredient) {
        ItemStack[] stacks = ingredient.getMatchingStacks();
        return stacks.length == 0 ? ItemStack.EMPTY : stacks[(int) (client.world.getTime() / 20 % stacks.length)];
    }

    private void item(DrawContext ctx, int x, int y, ItemStack stack, boolean frame) {
        if (frame) GuiDraw.slot(ctx, x, y);
        if (stack.isEmpty()) return;
        ctx.drawItem(stack, x, y);
        ctx.drawItemInSlot(textRenderer, stack, x, y);
        spots.add(new Spot(x, y, stack));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        spots.clear();
        // Lista de objetos.
        int perPage = COLS * rows();
        for (int i = 0; i < perPage && page * perPage + i < shown.size(); i++) {
            item(ctx, gridX() + (i % COLS) * CELL + 1, GRID_Y + (i / COLS) * CELL + 1, shown.get(page * perPage + i), false);
        }
        Text pageText = Text.literal((page + 1) + "/" + pages());
        ctx.drawText(textRenderer, pageText, gridX() + (COLS * CELL - textRenderer.getWidth(pageText)) / 2, GRID_Y + rows() * CELL + 8, 0xFFFFFFFF, true);
        // Recetas del objeto elegido.
        int panelW = gridX() - 20;
        ctx.fill(8, 8, 8 + panelW, 152, 0xC0100818);
        ctx.drawBorder(8, 8, panelW, 144, 0xFF5A30A0);
        if (focus == null) {
            ctx.drawTextWrapped(textRenderer, Text.translatable("screen.mimod.recipes.help"), 14, 14, panelW - 12, 0xFFCCCCCC);
        } else {
            item(ctx, 14, 14, new ItemStack(focus), true);
            ctx.drawText(textRenderer, Text.translatable(uses ? "screen.mimod.recipes.uses" : "screen.mimod.recipes.how", focus.getName()), 36, 18, 0xFFFFE080, true);
            if (recipes.isEmpty()) {
                ctx.drawText(textRenderer, Text.translatable("screen.mimod.recipes.none"), 14, 44, 0xFFAAAAAA, true);
            } else {
                drawRecipe(ctx, recipes.get(Math.min(index, recipes.size() - 1)).value(), panelW);
                Text count = Text.literal((index + 1) + "/" + recipes.size());
                ctx.drawText(textRenderer, count, 8 + (panelW - textRenderer.getWidth(count)) / 2, 134, 0xFFFFFFFF, true);
            }
        }
        for (Spot spot : spots) {
            if (mouseX >= spot.x() && mouseX < spot.x() + 16 && mouseY >= spot.y() && mouseY < spot.y() + 16) {
                ctx.fill(spot.x(), spot.y(), spot.x() + 16, spot.y() + 16, 0x60FFFFFF);
                ctx.drawItemTooltip(textRenderer, spot.stack(), mouseX, mouseY);
                break;
            }
        }
    }

    private void drawRecipe(DrawContext ctx, Recipe<?> recipe, int panelW) {
        String type = RecipeLookup.type(recipe);
        ctx.drawText(textRenderer, Text.translatableWithFallback("recipeviewer.mimod." + type, type), 14, 40, 0xFFB090FF, true);
        var ingredients = recipe.getIngredients();
        int cols = RecipeLookup.width(recipe), rowsN = Math.max(1, (ingredients.size() + cols - 1) / cols);
        int total = cols * CELL + 30 + CELL;
        int x0 = 8 + (panelW - total) / 2, y0 = 56 + (3 - rowsN) * CELL / 2;
        for (int r = 0; r < rowsN; r++) for (int c = 0; c < cols; c++) {
            int i = r * cols + c;
            item(ctx, x0 + c * CELL + 1, y0 + r * CELL + 1, i < ingredients.size() ? cycle(ingredients.get(i)) : ItemStack.EMPTY, true);
        }
        int ax = x0 + cols * CELL + 8, ay = 56 + CELL + 5;
        ctx.drawText(textRenderer, "→", ax, ay, 0xFFFFFFFF, true);
        item(ctx, ax + 22, 56 + CELL + 1, RecipeLookup.result(recipe, client.world.getRegistryManager()), true);
    }

    private ItemStack hovered(double mouseX, double mouseY) {
        for (Spot spot : spots) {
            if (mouseX >= spot.x() && mouseX < spot.x() + 16 && mouseY >= spot.y() && mouseY < spot.y() + 16) return spot.stack();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        ItemStack stack = hovered(mouseX, mouseY);
        if (stack.isEmpty() || button > 1) return false;
        select(stack.getItem(), button == 1);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int by = vertical > 0 ? -1 : 1;
        if (mouseX >= gridX()) page = Math.floorMod(page + by, pages());
        else turn(by);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!search.isFocused()) {
            ItemStack stack = hovered(client.mouse.getX() * width / client.getWindow().getWidth(),
                    client.mouse.getY() * height / client.getWindow().getHeight());
            if (!stack.isEmpty() && DragonRealmClient.RECIPE_KEY.matchesKey(keyCode, scanCode)) {
                select(stack.getItem(), false);
                return true;
            }
            if (!stack.isEmpty() && DragonRealmClient.USES_KEY.matchesKey(keyCode, scanCode)) {
                select(stack.getItem(), true);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
