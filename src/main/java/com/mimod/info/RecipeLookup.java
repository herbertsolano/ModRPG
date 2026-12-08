package com.mimod.info;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;

import java.util.List;

/** Buscador de recetas: cuáles fabrican un objeto y en cuáles se usa. */
public final class RecipeLookup {
    private RecipeLookup() {}

    public static ItemStack result(Recipe<?> recipe, RegistryWrapper.WrapperLookup registries) {
        try {
            return recipe.getResult(registries);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    public static List<RecipeEntry<?>> recipesFor(RecipeManager manager, Item item, RegistryWrapper.WrapperLookup registries) {
        return manager.values().stream().filter(e -> result(e.value(), registries).isOf(item)).toList();
    }

    public static List<RecipeEntry<?>> usesOf(RecipeManager manager, Item item) {
        ItemStack stack = new ItemStack(item);
        return manager.values().stream().filter(e -> e.value().getIngredients().stream().anyMatch(i -> !i.isEmpty() && i.test(stack))).toList();
    }

    /** Columnas en las que se dibujan los ingredientes. */
    public static int width(Recipe<?> recipe) {
        if (recipe instanceof ShapedRecipe shaped) return shaped.getWidth();
        int n = recipe.getIngredients().size();
        return n <= 1 ? 1 : n <= 4 ? 2 : 3;
    }

    /** Nombre del tipo ("crafting", "smelting"...). */
    public static String type(Recipe<?> recipe) {
        var id = Registries.RECIPE_TYPE.getId(recipe.getType());
        return id == null ? "other" : id.getPath();
    }
}
