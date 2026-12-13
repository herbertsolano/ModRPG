package com.mimod.farm;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Cocina (idea de Farmer's Delight): tabla de cortar (carne y pescado en trozos) y olla al fuego (guisos con cuenco). */
public final class Cooking {
    private Cooking() {}

    static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    static Item food(String name, int nutrition, float saturation, boolean bowl, StatusEffectInstance effect) {
        FoodComponent.Builder food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (bowl) food.usingConvertsTo(Items.BOWL);
        if (effect != null) food.statusEffect(effect, 1F);
        return Registry.register(Registries.ITEM, id(name), new Item(new Item.Settings().food(food.build()).maxCount(bowl ? 16 : 64)));
    }

    // ---------------------------------------------------------------- objetos
    public static final Item BEEF_PATTY = food("beef_patty", 2, 0.2F, false, null);
    public static final Item BACON = food("bacon", 2, 0.2F, false, null);
    public static final Item CHICKEN_CUTS = food("chicken_cuts", 1, 0.2F, false, new StatusEffectInstance(StatusEffects.HUNGER, 300));
    public static final Item FISH_FILLET = food("fish_fillet", 1, 0.2F, false, null);
    public static final Item COOKED_BEEF_PATTY = food("cooked_beef_patty", 5, 0.7F, false, null);
    public static final Item COOKED_BACON = food("cooked_bacon", 5, 0.7F, false, null);
    public static final Item COOKED_CHICKEN_CUTS = food("cooked_chicken_cuts", 4, 0.6F, false, null);
    public static final Item COOKED_FISH_FILLET = food("cooked_fish_fillet", 4, 0.6F, false, null);
    public static final Item BURGER = food("burger", 12, 0.9F, false, new StatusEffectInstance(StatusEffects.SATURATION, 20));
    public static final Item BEEF_STEW = food("beef_stew", 12, 0.9F, true, new StatusEffectInstance(StatusEffects.REGENERATION, 200));
    public static final Item CHICKEN_SOUP = food("chicken_soup", 10, 0.9F, true, new StatusEffectInstance(StatusEffects.RESISTANCE, 1200));
    public static final Item FISH_STEW = food("fish_stew", 10, 0.9F, true, new StatusEffectInstance(StatusEffects.WATER_BREATHING, 2400));
    public static final Item RATATOUILLE = food("ratatouille", 12, 0.9F, true, new StatusEffectInstance(StatusEffects.ABSORPTION, 1200));
    public static final Item PEANUT_STEW = food("peanut_stew", 11, 0.9F, true, new StatusEffectInstance(StatusEffects.STRENGTH, 1200));
    public static final Item BACON_AND_EGGS = food("bacon_and_eggs", 11, 0.9F, true, new StatusEffectInstance(StatusEffects.HASTE, 1200));

    /** Lo que da la tabla de cortar: ingrediente → (trozo, cantidad). */
    public static final Map<Item, ItemStack> CUTS = Map.of(Items.BEEF, new ItemStack(BEEF_PATTY, 2), Items.PORKCHOP, new ItemStack(BACON, 2),
            Items.CHICKEN, new ItemStack(CHICKEN_CUTS, 2), Items.COD, new ItemStack(FISH_FILLET, 2), Items.SALMON, new ItemStack(FISH_FILLET, 2),
            Items.PUMPKIN, new ItemStack(Items.PUMPKIN_SEEDS, 4), Items.MELON, new ItemStack(Items.MELON_SLICE, 9));

    /** Receta de la olla: ingredientes exactos (sin orden) → guiso; da {@link #SERVINGS} raciones. */
    public record PotRecipe(List<Item> ingredients, Item result) {}

    public static final int SERVINGS = 3, CAPACITY = 6;
    public static final List<PotRecipe> POT_RECIPES = List.of(
            new PotRecipe(List.of(BEEF_PATTY, Items.POTATO, Items.CARROT), BEEF_STEW),
            new PotRecipe(List.of(CHICKEN_CUTS, Items.CARROT, Items.POTATO, Items.BROWN_MUSHROOM), CHICKEN_SOUP),
            new PotRecipe(List.of(FISH_FILLET, Items.POTATO, Items.KELP), FISH_STEW),
            new PotRecipe(List.of(BACON, Items.EGG, Items.BREAD), BACON_AND_EGGS),
            new PotRecipe(List.of(Farming.Crop.EGGPLANT.produce, Farming.Crop.TOMATO.produce, Farming.Crop.BELL_PEPPER.produce, Farming.Crop.ONION.produce), RATATOUILLE),
            new PotRecipe(List.of(Farming.Crop.PEANUT.produce, CHICKEN_CUTS, Farming.Crop.CHILI.produce, Farming.Crop.ONION.produce), PEANUT_STEW));

    /** Guiso que sale con estos ingredientes (multiconjunto exacto), o null. */
    public static Item match(List<Item> contents) {
        for (PotRecipe recipe : POT_RECIPES) {
            List<Item> left = new ArrayList<>(contents);
            boolean ok = left.size() == recipe.ingredients().size();
            for (Item item : recipe.ingredients()) ok &= left.remove(item);
            if (ok) return recipe.result();
        }
        return null;
    }

    public static boolean ingredient(Item item) {
        return POT_RECIPES.stream().anyMatch(r -> r.ingredients().contains(item));
    }

    // ---------------------------------------------------------------- tabla de cortar
    public static class CuttingBoardBlock extends Block {
        static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 2, 15, 1, 14);

        public CuttingBoardBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends Block> getCodec() {
            return createCodec(CuttingBoardBlock::new);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!CUTS.containsKey(stack.getItem())) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!world.isClient) cut(world, pos, player, stack);
            return ItemActionResult.success(world.isClient);
        }
    }

    /** Corta uno del montón y da los trozos. */
    public static boolean cut(World world, BlockPos pos, PlayerEntity player, ItemStack stack) {
        ItemStack result = CUTS.get(stack.getItem());
        if (result == null) return false;
        stack.decrementUnlessCreative(1, player);
        player.getInventory().offerOrDrop(result.copy());
        world.playSound(null, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, 0.8F, 1.2F);
        return true;
    }

    // ---------------------------------------------------------------- olla
    public static class PotEntity extends BlockEntity {
        public final List<Item> contents = new ArrayList<>();
        public Item meal = Items.AIR;
        public int servings;

        public PotEntity(BlockPos pos, BlockState state) {
            super(POT_ENTITY, pos, state);
        }

        /** Hay fuego debajo (hoguera encendida, fuego, magma o lava). */
        public boolean heated() {
            if (world == null) return false;
            BlockState below = world.getBlockState(pos.down());
            return below.isOf(Blocks.FIRE) || below.isOf(Blocks.SOUL_FIRE) || below.isOf(Blocks.MAGMA_BLOCK) || below.isOf(Blocks.LAVA)
                    || (below.getBlock() instanceof CampfireBlock && below.get(CampfireBlock.LIT));
        }

        public boolean add(Item item) {
            if (servings > 0 || contents.size() >= CAPACITY || !ingredient(item)) return false;
            contents.add(item);
            markDirty();
            return true;
        }

        /** Con un cuenco: sirve una ración; si no hay, cocina lo que haya dentro (necesita fuego y una receta). */
        public ItemStack serve() {
            if (servings <= 0) {
                Item result = match(contents);
                if (result == null || !heated()) return ItemStack.EMPTY;
                contents.clear();
                meal = result;
                servings = SERVINGS;
            }
            servings--;
            ItemStack out = new ItemStack(meal);
            if (servings == 0) meal = Items.AIR;
            markDirty();
            return out;
        }

        public List<ItemStack> empty() {
            List<ItemStack> out = contents.stream().map(ItemStack::new).toList();
            contents.clear();
            markDirty();
            return out;
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            NbtList list = new NbtList();
            for (Item item : contents) list.add(NbtString.of(Registries.ITEM.getId(item).toString()));
            nbt.put("Contents", list);
            nbt.putString("Meal", Registries.ITEM.getId(meal).toString());
            nbt.putInt("Servings", servings);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            contents.clear();
            for (var e : nbt.getList("Contents", 8)) contents.add(Registries.ITEM.get(Identifier.of(e.asString())));
            meal = Registries.ITEM.get(Identifier.of(nbt.getString("Meal").isEmpty() ? "minecraft:air" : nbt.getString("Meal")));
            servings = nbt.getInt("Servings");
        }
    }

    public static class PotBlock extends BlockWithEntity {
        static final VoxelShape SHAPE = Block.createCuboidShape(2, 0, 2, 14, 10, 14);

        public PotBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(PotBlock::new);
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new PotEntity(pos, state);
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!(world.getBlockEntity(pos) instanceof PotEntity pot)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (world.isClient) return ItemActionResult.SUCCESS;
            if (stack.isOf(Items.BOWL)) {
                ItemStack meal = pot.serve();
                if (meal.isEmpty()) {
                    player.sendMessage(Text.translatable(pot.heated() ? "pot.mimod.no_recipe" : "pot.mimod.cold").formatted(Formatting.GRAY), true);
                    return ItemActionResult.CONSUME;
                }
                stack.decrementUnlessCreative(1, player);
                player.getInventory().offerOrDrop(meal);
                world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.8F, 0.8F);
                return ItemActionResult.CONSUME;
            }
            if (pot.add(stack.getItem())) {
                stack.decrementUnlessCreative(1, player);
                world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.4F, 1.4F);
                return ItemActionResult.CONSUME;
            }
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        /** Mano vacía: dice qué hay dentro; agachado, saca los ingredientes. */
        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient || !(world.getBlockEntity(pos) instanceof PotEntity pot)) return ActionResult.SUCCESS;
            if (player.isSneaking()) pot.empty().forEach(player.getInventory()::offerOrDrop);
            else if (pot.servings > 0) player.sendMessage(Text.translatable("pot.mimod.servings", pot.servings, pot.meal.getName()), true);
            else player.sendMessage(Text.translatable("pot.mimod.contents", pot.contents.size(), CAPACITY,
                    String.join(", ", pot.contents.stream().map(i -> i.getName().getString()).toList())), true);
            return ActionResult.CONSUME;
        }
    }

    public static final CuttingBoardBlock CUTTING_BOARD = block("cutting_board", new CuttingBoardBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque()));
    public static final PotBlock COOKING_POT = block("cooking_pot", new PotBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2F).nonOpaque()));
    public static final BlockEntityType<PotEntity> POT_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("cooking_pot"),
            BlockEntityType.Builder.create(PotEntity::new, COOKING_POT).build());

    static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static List<Item> items() {
        return List.of(CUTTING_BOARD.asItem(), COOKING_POT.asItem(), BEEF_PATTY, BACON, CHICKEN_CUTS, FISH_FILLET, COOKED_BEEF_PATTY, COOKED_BACON,
                COOKED_CHICKEN_CUTS, COOKED_FISH_FILLET, BURGER, BEEF_STEW, CHICKEN_SOUP, FISH_STEW, BACON_AND_EGGS, RATATOUILLE, PEANUT_STEW);
    }

    public static void init() {}
}
