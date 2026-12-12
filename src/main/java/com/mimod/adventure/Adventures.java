package com.mimod.adventure;

import com.mimod.DragonRealmMod;
import com.mimod.item.ModItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapDecorationTypes;
import net.minecraft.item.map.MapState;
import net.minecraft.loot.LootTable;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/** Nubes sólidas, cristal luminoso, pozo de los deseos, pluma de roc y mapa del tesoro. */
public final class Adventures {
    private Adventures() {}

    /** Nube: bloque blando del cielo; caer encima no hace daño. */
    public static final Block CLOUD = block("cloud", new CloudBlock(AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(0.3F)
            .sounds(BlockSoundGroup.WOOL)));
    /** Cristal luminoso de las geodas gigantes. */
    public static final Block GLOW_CRYSTAL = block("glow_crystal", new Block(AbstractBlock.Settings.create().mapColor(MapColor.PURPLE).strength(1.5F)
            .requiresTool().sounds(BlockSoundGroup.AMETHYST_BLOCK).luminance(s -> 12)));
    public static final Block WISHING_WELL = block("wishing_well", new WishingWellBlock(AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY)
            .strength(2.5F, 6F).requiresTool().sounds(BlockSoundGroup.STONE)));
    /** Pluma de roc: clic derecho para planear (Caída lenta 60 s). */
    public static final Item ROC_FEATHER = item("roc_feather", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)) {
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 1200, 0));
            player.playSound(SoundEvents.ENTITY_PARROT_FLY, 1F, 0.8F);
            stack.decrementUnlessCreative(1, player);
            return TypedActionResult.success(stack, world.isClient);
        }
    });
    public static final Item TREASURE_MAP = item("treasure_map", new TreasureMapItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON)));
    /** Coste de un deseo. */
    public static final int WISH_COST = 3;

    private static Block block(String name, Block block) {
        Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, name), block);
        item(name, new BlockItem(block, new Item.Settings()));
        return block;
    }

    private static Item item(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), item);
    }

    public static List<Item> items() {
        return List.of(CLOUD.asItem(), GLOW_CRYSTAL.asItem(), WISHING_WELL.asItem(), ROC_FEATHER, TREASURE_MAP);
    }

    public static void init() {}

    public static class CloudBlock extends Block {
        public CloudBlock(Settings settings) {
            super(settings);
        }

        @Override
        public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
            entity.handleFallDamage(fallDistance, 0F, world.getDamageSources().fall());
        }
    }

    // ---------------------------------------------------------------- pozo de los deseos

    public enum Wish { EFFECT, ITEM, NOTHING, CURSE }

    private static final List<RegistryEntry<net.minecraft.entity.effect.StatusEffect>> GOOD = List.of(StatusEffects.LUCK, StatusEffects.SPEED,
            StatusEffects.HASTE, StatusEffects.REGENERATION, StatusEffects.STRENGTH, StatusEffects.RESISTANCE, StatusEffects.NIGHT_VISION,
            StatusEffects.JUMP_BOOST, StatusEffects.FIRE_RESISTANCE, StatusEffects.HERO_OF_THE_VILLAGE);

    private static List<ItemStack> prizes() {
        return List.of(new ItemStack(Items.DIAMOND), new ItemStack(Items.GOLD_INGOT, 4), new ItemStack(Items.GOLDEN_APPLE),
                new ItemStack(Items.EXPERIENCE_BOTTLE, 5), new ItemStack(Items.ENDER_PEARL, 2), new ItemStack(Items.EMERALD, 6),
                new ItemStack(TREASURE_MAP), new ItemStack(com.mimod.item.totem.Totems.CORE), new ItemStack(ModItems.REFINING_CRYSTAL));
    }

    /** Pide un deseo: 35 % efecto bueno (3 min), 35 % objeto, 22 % nada, 8 % mala suerte. */
    public static Wish wish(PlayerEntity player, Random random) {
        int r = random.nextInt(100);
        if (r < 35) {
            var effect = GOOD.get(random.nextInt(GOOD.size()));
            player.addStatusEffect(new StatusEffectInstance(effect, 3600, effect == StatusEffects.HERO_OF_THE_VILLAGE ? 1 : random.nextInt(2)));
            player.sendMessage(Text.translatable("wish.mimod.effect", effect.value().getName()).formatted(Formatting.AQUA), true);
            return Wish.EFFECT;
        }
        if (r < 70) {
            List<ItemStack> prizes = prizes();
            // el último (cristal de refinamiento) es más raro
            ItemStack prize = prizes.get(random.nextInt(4) == 0 ? random.nextInt(prizes.size()) : random.nextInt(prizes.size() - 1)).copy();
            player.sendMessage(Text.translatable("wish.mimod.item", prize.toHoverableText()).formatted(Formatting.GOLD), true);
            player.getInventory().offerOrDrop(prize);
            return Wish.ITEM;
        }
        if (r < 92) {
            player.sendMessage(Text.translatable("wish.mimod.nothing").formatted(Formatting.GRAY), true);
            return Wish.NOTHING;
        }
        player.addStatusEffect(new StatusEffectInstance(random.nextBoolean() ? StatusEffects.UNLUCK : StatusEffects.SLOWNESS, 1200, 0));
        player.sendMessage(Text.translatable("wish.mimod.curse").formatted(Formatting.DARK_RED), true);
        return Wish.CURSE;
    }

    public static class WishingWellBlock extends Block {
        public WishingWellBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!stack.isOf(Items.EMERALD)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (stack.getCount() < WISH_COST && !player.isCreative()) {
                if (!world.isClient) player.sendMessage(Text.translatable("wish.mimod.cost", WISH_COST).formatted(Formatting.GRAY), true);
                return ItemActionResult.SUCCESS;
            }
            if (world.isClient) return ItemActionResult.SUCCESS;
            stack.decrementUnlessCreative(WISH_COST, player);
            world.playSound(null, pos, SoundEvents.ENTITY_PLAYER_SPLASH, SoundCategory.BLOCKS, 0.6F, 1.4F);
            ((ServerWorld) world).spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0);
            wish(player, world.random);
            return ItemActionResult.SUCCESS;
        }
    }

    // ---------------------------------------------------------------- mapa del tesoro

    /** Botín del cofre enterrado según la dimensión. */
    public static RegistryKey<LootTable> treasureLoot(RegistryKey<World> dimension) {
        String name = switch (dimension.getValue().toString()) {
            case "minecraft:the_nether" -> "nether";
            case "minecraft:the_end" -> "end";
            case "mimod:void_lands" -> "void_lands";
            case "mimod:dragon_realm" -> "dragon_realm";
            case "mimod:sculk_abyss" -> "sculk_abyss";
            case "mimod:sky_realm" -> "sky_realm";
            case "mimod:sea_abyss" -> "sea_abyss";
            case "mimod:dusk_forest" -> "dusk_forest";
            default -> "overworld";
        };
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/treasure_" + name));
    }

    /** Entierra un cofre del tesoro a 120-300 bloques de {@code origin}. Devuelve su posición. */
    public static Optional<BlockPos> bury(ServerWorld world, BlockPos origin, Random random) {
        boolean ceiling = world.getDimension().hasCeiling();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = 120 + random.nextInt(181);
            int x = origin.getX() + (int) (Math.cos(angle) * distance), z = origin.getZ() + (int) (Math.sin(angle) * distance);
            world.getChunk(x >> 4, z >> 4);
            BlockPos ground = null;
            if (ceiling) {
                for (int y = Math.min(110, world.getTopY() - 10); y > world.getBottomY() + 5 && ground == null; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (world.getBlockState(p.up()).isAir() && world.getBlockState(p).isSolidBlock(world, p)) ground = p;
                }
            } else {
                int top = world.getTopY(Heightmap.Type.OCEAN_FLOOR, x, z) - 1;
                if (top > world.getBottomY() + 3) ground = new BlockPos(x, top, z);
            }
            if (ground == null || !world.getBlockState(ground).getFluidState().isEmpty()) continue;
            BlockPos chest = ground.down(ceiling ? 1 : 2);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (world.getBlockEntity(chest) instanceof LootableContainerBlockEntity box)
                box.setLootTable(treasureLoot(world.getRegistryKey()), random.nextLong());
            return Optional.of(chest);
        }
        return Optional.empty();
    }

    /** Mapa del tesoro: al usarlo entierra un cofre cerca y se convierte en un mapa con una X. */
    public static class TreasureMapItem extends Item {
        public TreasureMapItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            if (!(world instanceof ServerWorld server)) return TypedActionResult.success(stack, true);
            player.getItemCooldownManager().set(this, 20); // un clic = un mapa, aunque se mantenga pulsado
            Optional<BlockPos> chest = bury(server, player.getBlockPos(), world.random);
            if (chest.isEmpty()) {
                player.sendMessage(Text.translatable("item.mimod.treasure_map.none").formatted(Formatting.GRAY), true);
                return TypedActionResult.fail(stack);
            }
            ItemStack map = FilledMapItem.createMap(server, chest.get().getX(), chest.get().getZ(), (byte) 2, true, true);
            // Sin fillExplorationMap: pintaba el terreno adivinado por biomas (parecía de otro mundo). Se dibuja el real al
            // llevarlo en la mano, y se marca para que se guarde.
            MapState state = FilledMapItem.getMapState(map, server);
            if (state != null) state.markDirty();
            MapState.addDecorationsNbt(map, chest.get(), "+", MapDecorationTypes.RED_X);
            map.set(DataComponentTypes.ITEM_NAME, Text.translatable("item.mimod.treasure_map.filled"));
            player.sendMessage(Text.translatable("item.mimod.treasure_map.used").formatted(Formatting.GOLD), true);
            world.playSound(null, player.getBlockPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 1F, 1F);
            stack.decrement(1); // también en creativo: si no, cada clic daba otro mapa
            player.getInventory().offerOrDrop(map);
            return TypedActionResult.success(stack, false);
        }
    }
}
