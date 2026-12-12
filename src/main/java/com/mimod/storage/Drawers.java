package com.mimod.storage;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Cajones (idea de Storage Drawers, código propio): un solo tipo de objeto en gran cantidad, visible en el frente.
 * Los compactadores (2 o 3 niveles) guardan en la unidad más pequeña y muestran cada nivel (pepita ↔ lingote ↔ bloque),
 * buscando la cadena en las recetas de 3x3 / 2x2 reversibles. Mejoras, llaves y controlador; funcionan con los tubos
 * y la red ({@link BulkStorage}) y con tolvas ({@link SidedInventory}).
 */
public final class Drawers {
    private Drawers() {}

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    /** Pilas de 64 que caben en un cajón sin mejoras. */
    public static final int BASE_STACKS = 32;
    public static final int MAX_UPGRADES = 4;

    public enum Upgrade {
        CAPACITY_1(1), CAPACITY_2(3), CAPACITY_3(7), VOID(0), MAGNET(0), HOPPER(0), FILL(0);

        /** Cuánto suma al multiplicador de capacidad (×1 base). */
        public final int bonus;

        Upgrade(int bonus) {
            this.bonus = bonus;
        }

        public String id() {
            return name().toLowerCase() + "_upgrade";
        }
    }

    public enum Key { LOCK, QUANTIFY, PERSONAL;
        public String id() {
            return switch (this) {
                case LOCK -> "drawer_key";
                case QUANTIFY -> "quantify_key";
                case PERSONAL -> "personal_key";
            };
        }
    }

    public static final DrawerBlock DRAWER = block("oak_drawer", new DrawerBlock(1, drawerSettings()));
    public static final DrawerBlock COMPACTING_2 = block("compacting_drawer_2", new DrawerBlock(2, drawerSettings()));
    public static final DrawerBlock COMPACTING_3 = block("compacting_drawer_3", new DrawerBlock(3, drawerSettings()));
    public static final ControllerBlock CONTROLLER = block("drawer_controller",
            new ControllerBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2.5F)));
    public static final BlockEntityType<DrawerEntity> DRAWER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("drawer"),
            BlockEntityType.Builder.create(DrawerEntity::new, DRAWER, COMPACTING_2, COMPACTING_3).build());
    public static final BlockEntityType<ControllerEntity> CONTROLLER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("drawer_controller"),
            BlockEntityType.Builder.create(ControllerEntity::new, CONTROLLER).build());
    public static final List<UpgradeItem> UPGRADES = new ArrayList<>();
    public static final List<KeyItem> KEYS = new ArrayList<>();

    static {
        for (Upgrade u : Upgrade.values()) UPGRADES.add(Registry.register(Registries.ITEM, id(u.id()), new UpgradeItem(u)));
        for (Key k : Key.values()) KEYS.add(Registry.register(Registries.ITEM, id(k.id()), new KeyItem(k)));
    }

    private static AbstractBlock.Settings drawerSettings() {
        return AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(2.5F);
    }

    private static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void init() {}

    public static List<Item> items() {
        List<Item> list = new ArrayList<>(List.of(DRAWER.asItem(), COMPACTING_2.asItem(), COMPACTING_3.asItem(), CONTROLLER.asItem()));
        list.addAll(UPGRADES);
        list.addAll(KEYS);
        return list;
    }

    /** "1.2k", "35k", "999". */
    public static String shortCount(int count) {
        if (count < 1000) return Integer.toString(count);
        if (count < 10000) return String.format(java.util.Locale.ROOT, "%.1fk", count / 1000F);
        return count / 1000 + "k";
    }

    // ------------------------------------------------------------------ cadena de compactado
    private static ItemStack craft(World world, int size, ItemStack item) {
        List<ItemStack> grid = Collections.nCopies(size * size, item.copyWithCount(1));
        return world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, CraftingRecipeInput.create(size, size, grid), world)
                .map(r -> r.value().craft(CraftingRecipeInput.create(size, size, grid), world.getRegistryManager())).orElse(ItemStack.EMPTY);
    }

    /** Objeto más grande hecho con 9 (o 4) de {@code item} que se vuelve a deshacer en ellos; {count, item}. */
    private static ItemStack up(World world, ItemStack item) {
        for (int size : new int[]{3, 2}) {
            ItemStack big = craft(world, size, item);
            if (big.getCount() != 1) continue;
            ItemStack back = craft(world, 1, big);
            if (ItemStack.areItemsEqual(back, item) && back.getCount() == size * size) return big;
        }
        return ItemStack.EMPTY;
    }

    /** Objeto más pequeño: deshacer {@code item} da 9 (o 4) que vuelven a formarlo. */
    private static ItemStack down(World world, ItemStack item) {
        ItemStack small = craft(world, 1, item);
        if (small.getCount() != 9 && small.getCount() != 4) return ItemStack.EMPTY;
        ItemStack again = craft(world, small.getCount() == 9 ? 3 : 2, small.copyWithCount(1));
        return ItemStack.areItemsEqual(again, item) && again.getCount() == 1 ? small : ItemStack.EMPTY;
    }

    /** Cadena de {@code tiers} niveles alrededor de {@code item}, de mayor a menor, con su unidad en objetos base. */
    public static List<Tier> chain(World world, ItemStack item, int tiers) {
        List<ItemStack> list = new ArrayList<>(List.of(item.copyWithCount(1)));
        List<Integer> ratios = new ArrayList<>(); // ratio entre list[i] y list[i+1]
        while (list.size() < tiers) { // primero hacia abajo (pepitas), luego hacia arriba (bloques)
            ItemStack small = down(world, list.get(list.size() - 1));
            if (small.isEmpty()) break;
            ratios.add(small.getCount());
            list.add(small.copyWithCount(1));
        }
        while (list.size() < tiers) {
            ItemStack big = up(world, list.get(0));
            if (big.isEmpty()) break;
            ItemStack back = craft(world, 1, big);
            ratios.add(0, back.getCount());
            list.add(0, big.copyWithCount(1));
        }
        List<Tier> result = new ArrayList<>();
        int unit = 1;
        for (int i = list.size() - 1; i >= 0; i--) {
            result.add(0, new Tier(list.get(i), unit));
            if (i > 0) unit *= ratios.get(i - 1);
        }
        return result;
    }

    public record Tier(ItemStack item, int unit) {}

    // ------------------------------------------------------------------ bloque del cajón
    public static class DrawerBlock extends BlockWithEntity {
        public final int tiers;

        public DrawerBlock(int tiers, Settings settings) {
            super(settings);
            this.tiers = tiers;
            setDefaultState(getStateManager().getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(s -> new DrawerBlock(tiers, s));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(Properties.HORIZONTAL_FACING);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(Properties.HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new DrawerEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : validateTicker(type, DRAWER_ENTITY, DrawerEntity::tick);
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!(world.getBlockEntity(pos) instanceof DrawerEntity drawer)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (world.isClient) return ItemActionResult.SUCCESS;
            if (stack.getItem() instanceof UpgradeItem upgrade) {
                player.sendMessage(Text.translatable(drawer.addUpgrade(upgrade.upgrade) ? "drawer.mimod.upgraded" : "drawer.mimod.upgrade_full"), true);
                if (drawer.upgrades.contains(upgrade.upgrade)) stack.decrementUnlessCreative(1, player);
                return ItemActionResult.SUCCESS;
            }
            if (stack.getItem() instanceof KeyItem key) {
                drawer.toggle(key.key, player);
                return ItemActionResult.SUCCESS;
            }
            if (!drawer.mayUse(player)) return ItemActionResult.FAIL;
            ItemStack rest = drawer.insert(stack);
            if (rest.getCount() != stack.getCount()) {
                player.setStackInHand(hand, rest);
                world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.3F, 1.2F);
            }
            return ItemActionResult.SUCCESS;
        }

        /** Mano vacía: doble clic mete todo lo que coincida del inventario; agachado, quita la última mejora. */
        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient || !(world.getBlockEntity(pos) instanceof DrawerEntity drawer)) return ActionResult.SUCCESS;
            if (player.isSneaking()) {
                Upgrade removed = drawer.removeUpgrade();
                if (removed != null) player.giveItemStack(new ItemStack(UPGRADES.get(removed.ordinal())));
                return ActionResult.SUCCESS;
            }
            if (drawer.mayUse(player) && world.getTime() - drawer.lastClick < 10) drawer.insertAll(player);
            drawer.lastClick = world.getTime();
            return ActionResult.SUCCESS;
        }

        /** Golpe: saca un stack (agachado, uno) del nivel que miras. */
        @Override
        protected void onBlockBreakStart(BlockState state, World world, BlockPos pos, PlayerEntity player) {
            if (world.isClient || !(world.getBlockEntity(pos) instanceof DrawerEntity drawer) || !drawer.mayUse(player)) return;
            HitResult hit = player.raycast(player.getBlockInteractionRange(), 0, false);
            double y = hit.getPos().y - pos.getY();
            int tier = Math.max(0, Math.min(drawer.tiers.size() - 1, (int) ((1 - y) * Math.max(1, drawer.tiers.size()))));
            ItemStack taken = drawer.take(tier, player.isSneaking() ? 1 : 64);
            if (!taken.isEmpty() && !player.giveItemStack(taken)) player.dropItem(taken, false);
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof DrawerEntity drawer) {
                for (ItemStack s : drawer.dropAll()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), s);
            }
            super.onStateReplaced(state, world, pos, newState, moved);
        }

        @Override
        public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable(tiers == 1 ? "tooltip.mimod.drawer" : "tooltip.mimod.compacting_drawer", tiers).formatted(Formatting.GRAY));
        }
    }

    // ------------------------------------------------------------------ contenido del cajón
    public static class DrawerEntity extends BlockEntity implements BulkStorage, SidedInventory {
        /** Niveles de mayor a menor; el último es la unidad base (1). Vacío = cajón sin tipo. */
        public final List<Tier> tiers = new ArrayList<>();
        public int count;
        public final List<Upgrade> upgrades = new ArrayList<>();
        public boolean locked, hidden;
        public @Nullable UUID owner;
        long lastClick = -100;
        private final int[] lastView = new int[3];

        public DrawerEntity(BlockPos pos, BlockState state) {
            super(DRAWER_ENTITY, pos, state);
        }

        public int maxTiers() {
            return getCachedState().getBlock() instanceof DrawerBlock b ? b.tiers : 1;
        }

        public int multiplier() {
            int m = 1;
            for (Upgrade u : upgrades) m += u.bonus;
            return m;
        }

        /** Capacidad en objetos base. */
        public int capacity() {
            int maxCount = tiers.isEmpty() ? 64 : tiers.get(0).item().getMaxCount();
            int topUnit = tiers.isEmpty() ? 1 : tiers.get(0).unit();
            return com.mimod.config.ServerConfig.get(com.mimod.config.ServerConfig.Option.DRAWER_STACKS) * maxCount * topUnit * multiplier();
        }

        public boolean empty() {
            return tiers.isEmpty();
        }

        private int tierOf(ItemStack stack) {
            for (int i = 0; i < tiers.size(); i++) if (ItemStack.areItemsAndComponentsEqual(tiers.get(i).item(), stack)) return i;
            return -1;
        }

        public boolean mayUse(PlayerEntity player) {
            if (owner == null || owner.equals(player.getUuid()) || player.isCreative()) return true;
            player.sendMessage(Text.translatable("drawer.mimod.personal").formatted(Formatting.RED), true);
            return false;
        }

        /** Cantidad disponible en el nivel {@code i}. */
        public int available(int i) {
            return i < tiers.size() ? count / tiers.get(i).unit() : 0;
        }

        // ---- BulkStorage (red)
        @Override
        public void addContents(List<StorageNetwork.Entry> into) {
            if (count <= 0) return;
            int left = count; // de mayor a menor: 1 bloque + 3 lingotes + 2 pepitas
            for (Tier t : tiers) {
                int n = left / t.unit();
                left -= n * t.unit();
                if (n > 0) into.add(new StorageNetwork.Entry(t.item(), n));
            }
        }

        @Override
        public ItemStack extract(ItemStack prototype, int amount) {
            int t = tierOf(prototype);
            return t < 0 ? ItemStack.EMPTY : take(t, amount);
        }

        @Override
        public boolean accepts(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (empty()) return false; // la red no llena cajones vacíos (se eligen a mano)
            return tierOf(stack) >= 0 && (count + tiers.get(tierOf(stack)).unit() <= capacity() || upgrades.contains(Upgrade.VOID));
        }

        /** Guarda lo que quepa; un cajón vacío y sin llave toma el tipo de {@code stack}. Devuelve el resto. */
        @Override
        public ItemStack insert(ItemStack stack) {
            if (stack.isEmpty()) return stack;
            if (empty()) {
                if (locked || world == null) return stack;
                tiers.addAll(maxTiers() > 1 ? chain(world, stack, maxTiers()) : List.of(new Tier(stack.copyWithCount(1), 1)));
                if (tierOf(stack) < 0) tiers.clear();
                if (tiers.isEmpty()) return stack;
            }
            int t = tierOf(stack);
            if (t < 0) return stack;
            int unit = tiers.get(t).unit();
            int fits = Math.min(stack.getCount(), (capacity() - count) / unit);
            count += fits * unit;
            ItemStack rest = stack.copyWithCount(stack.getCount() - fits);
            if (upgrades.contains(Upgrade.VOID)) rest = ItemStack.EMPTY;
            changed();
            return rest;
        }

        /** Saca hasta {@code amount} del nivel {@code tier}. */
        public ItemStack take(int tier, int amount) {
            if (tier >= tiers.size()) return ItemStack.EMPTY;
            Tier t = tiers.get(tier);
            int n = Math.min(Math.min(amount, t.item().getMaxCount()), available(tier));
            if (n <= 0) return ItemStack.EMPTY;
            count -= n * t.unit();
            ItemStack out = t.item().copyWithCount(n);
            if (count == 0 && !locked) tiers.clear();
            changed();
            return out;
        }

        /** Mete del inventario del jugador todo lo que coincida. Devuelve cuántos objetos metió. */
        public int insertAll(PlayerEntity player) {
            int moved = 0;
            var inv = player.getInventory();
            for (int i = 0; i < inv.main.size(); i++) {
                ItemStack s = inv.main.get(i);
                if (s.isEmpty() || tierOf(s) < 0) continue;
                ItemStack rest = insert(s);
                moved += s.getCount() - rest.getCount();
                inv.main.set(i, rest);
            }
            return moved;
        }

        public boolean addUpgrade(Upgrade u) {
            if (upgrades.size() >= MAX_UPGRADES || upgrades.contains(u) && u.bonus == 0) return false;
            upgrades.add(u);
            changed();
            return true;
        }

        /** Quita la última mejora si después todo sigue cabiendo. */
        public Upgrade removeUpgrade() {
            if (upgrades.isEmpty()) return null;
            Upgrade last = upgrades.remove(upgrades.size() - 1);
            if (count > capacity()) {
                upgrades.add(last);
                return null;
            }
            changed();
            return last;
        }

        public void toggle(Key key, PlayerEntity player) {
            switch (key) {
                case LOCK -> {
                    locked = !locked;
                    if (!locked && count == 0) tiers.clear();
                }
                case QUANTIFY -> hidden = !hidden;
                case PERSONAL -> {
                    if (owner != null && !owner.equals(player.getUuid()) && !player.isCreative()) {
                        mayUse(player);
                        return;
                    }
                    owner = owner == null ? player.getUuid() : null;
                }
            }
            player.sendMessage(Text.translatable("drawer.mimod.key." + key.name().toLowerCase() + "." +
                    (key == Key.LOCK ? locked : key == Key.QUANTIFY ? hidden : owner != null)), true);
            changed();
        }

        public List<ItemStack> dropAll() {
            List<ItemStack> out = new ArrayList<>();
            for (int i = 0; i < tiers.size() && count > 0; i++) {
                Tier t = tiers.get(i);
                int n = count / t.unit();
                count -= n * t.unit();
                while (n > 0) {
                    int k = Math.min(n, t.item().getMaxCount());
                    out.add(t.item().copyWithCount(k));
                    n -= k;
                }
            }
            for (Upgrade u : upgrades) out.add(new ItemStack(UPGRADES.get(u.ordinal())));
            count = 0;
            upgrades.clear();
            return out;
        }

        private void changed() {
            markDirty();
            if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }

        // ---- mejoras activas
        public static void tick(World world, BlockPos pos, BlockState state, DrawerEntity drawer) {
            if (drawer.upgrades.contains(Upgrade.MAGNET) && world.getTime() % 20 == pos.asLong() % 20) drawer.pullItems();
            if (drawer.upgrades.contains(Upgrade.HOPPER) && world.getTime() % 8 == pos.asLong() % 8) drawer.hopper();
        }

        /** Imán: recoge del suelo (5 bloques) lo que sea de su tipo. Devuelve cuántos objetos recogió. */
        public int pullItems() {
            if (world == null || empty()) return 0;
            int got = 0;
            for (ItemEntity item : world.getEntitiesByClass(ItemEntity.class, new Box(pos).expand(5), e -> tierOf(e.getStack()) >= 0)) {
                ItemStack s = item.getStack();
                ItemStack rest = insert(s);
                got += s.getCount() - rest.getCount();
                if (rest.isEmpty()) item.discard();
                else item.setStack(rest);
            }
            return got;
        }

        /** Tolva: toma un objeto de su tipo del inventario de arriba y deja uno del nivel base en el de abajo. */
        public void hopper() {
            if (world == null || empty()) return;
            Inventory above = HopperBlockEntity.getInventoryAt(world, pos.up());
            if (above != null && !(above instanceof DrawerEntity)) {
                for (int i = 0; i < above.size(); i++) {
                    ItemStack s = above.getStack(i);
                    if (s.isEmpty() || tierOf(s) < 0 || !accepts(s)) continue;
                    if (insert(s.copyWithCount(1)).isEmpty()) {
                        s.decrement(1);
                        above.markDirty();
                    }
                    break;
                }
            }
            Inventory below = HopperBlockEntity.getInventoryAt(world, pos.down());
            if (below != null && !(below instanceof DrawerEntity) && count > 0) {
                int base = tiers.size() - 1;
                ItemStack one = take(base, 1);
                ItemStack rest = HopperBlockEntity.transfer(null, below, one, Direction.UP);
                if (!rest.isEmpty()) insert(rest);
            }
        }

        // ---- SidedInventory (tolvas vanilla): niveles = solo sacar, última ranura = solo meter
        @Override
        public int size() {
            return 4;
        }

        @Override
        public int[] getAvailableSlots(Direction side) {
            return new int[]{0, 1, 2, 3};
        }

        @Override
        public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
            if (slot != 3) return false;
            if (empty()) return !locked;
            return accepts(stack);
        }

        @Override
        public boolean canExtract(int slot, ItemStack stack, Direction dir) {
            return slot < tiers.size();
        }

        @Override
        public boolean isEmpty() {
            return count == 0;
        }

        @Override
        public ItemStack getStack(int slot) {
            if (slot >= tiers.size() || slot == 3) return ItemStack.EMPTY;
            int shown = Math.min(available(slot), tiers.get(slot).item().getMaxCount());
            lastView[slot] = shown;
            return tiers.get(slot).item().copyWithCount(shown);
        }

        @Override
        public ItemStack removeStack(int slot, int amount) {
            ItemStack out = take(slot, amount);
            if (slot < 3) lastView[slot] -= out.getCount();
            return out;
        }

        @Override
        public ItemStack removeStack(int slot) {
            return removeStack(slot, 64);
        }

        @Override
        public void setStack(int slot, ItemStack stack) {
            if (slot == 3 || slot >= tiers.size()) {
                if (!stack.isEmpty()) insert(stack);
                return;
            }
            if (!stack.isEmpty() && tierOf(stack) != slot) {
                insert(stack);
                return;
            }
            int delta = stack.getCount() - lastView[slot];
            if (delta > 0) insert(tiers.get(slot).item().copyWithCount(delta));
            else if (delta < 0) take(slot, -delta);
            lastView[slot] = stack.getCount();
        }

        @Override
        public boolean canPlayerUse(PlayerEntity player) {
            return false;
        }

        @Override
        public void clear() {
            count = 0;
            if (!locked) tiers.clear();
            changed();
        }

        // ---- guardado y sincronización
        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            NbtList list = new NbtList();
            for (Tier t : tiers) {
                NbtCompound c = new NbtCompound();
                c.put("Item", t.item().encode(registries));
                c.putInt("Unit", t.unit());
                list.add(c);
            }
            nbt.put("Tiers", list);
            nbt.putInt("Count", count);
            NbtList ups = new NbtList();
            for (Upgrade u : upgrades) ups.add(NbtString.of(u.name()));
            nbt.put("Upgrades", ups);
            nbt.putBoolean("Locked", locked);
            nbt.putBoolean("Hidden", hidden);
            if (owner != null) nbt.putUuid("Owner", owner);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            tiers.clear();
            for (NbtElement e : nbt.getList("Tiers", NbtElement.COMPOUND_TYPE)) {
                NbtCompound c = (NbtCompound) e;
                ItemStack item = ItemStack.fromNbtOrEmpty(registries, c.getCompound("Item"));
                if (!item.isEmpty()) tiers.add(new Tier(item, c.getInt("Unit")));
            }
            count = nbt.getInt("Count");
            upgrades.clear();
            for (NbtElement e : nbt.getList("Upgrades", NbtElement.STRING_TYPE)) {
                try {
                    upgrades.add(Upgrade.valueOf(e.asString()));
                } catch (IllegalArgumentException ignored) {
                }
            }
            locked = nbt.getBoolean("Locked");
            hidden = nbt.getBoolean("Hidden");
            owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
        }

        @Override
        public net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket toUpdatePacket() {
            return net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket.create(this);
        }

        @Override
        public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
            return createNbt(registries);
        }
    }

    // ------------------------------------------------------------------ mejoras y llaves
    public static class UpgradeItem extends Item {
        public final Upgrade upgrade;

        public UpgradeItem(Upgrade upgrade) {
            super(new Item.Settings().maxCount(16));
            this.upgrade = upgrade;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("tooltip.mimod." + upgrade.id()).formatted(Formatting.GRAY));
        }
    }

    public static class KeyItem extends Item {
        public final Key key;

        public KeyItem(Key key) {
            super(new Item.Settings().maxCount(1));
            this.key = key;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("tooltip.mimod." + key.id()).formatted(Formatting.GRAY));
        }
    }

    // ------------------------------------------------------------------ controlador
    /** Controlador de cajones: hace de tubo; con clic derecho guarda en la red (cajones primero) y las tolvas pueden meter en él. */
    public static class ControllerBlock extends BlockWithEntity {
        public ControllerBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(ControllerBlock::new);
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new ControllerEntity(pos, state);
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!world.isClient) player.setStackInHand(hand, StorageNetwork.scan(world, pos).insert(stack));
            return ItemActionResult.SUCCESS;
        }

        /** Mano vacía: mete en la red todo lo del inventario que ya está en algún cajón. */
        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient) insertMatching(world, pos, player);
            return ActionResult.SUCCESS;
        }

        public static int insertMatching(World world, BlockPos pos, PlayerEntity player) {
            StorageNetwork network = StorageNetwork.scan(world, pos);
            int moved = 0;
            var inv = player.getInventory();
            for (int i = 0; i < inv.main.size(); i++) {
                ItemStack s = inv.main.get(i);
                if (s.isEmpty() || i == inv.selectedSlot || !network.acceptsBulk(s)) continue;
                ItemStack rest = network.insert(s);
                moved += s.getCount() - rest.getCount();
                inv.main.set(i, rest);
            }
            return moved;
        }
    }

    public static class ControllerEntity extends BlockEntity implements SidedInventory {
        public ControllerEntity(BlockPos pos, BlockState state) {
            super(CONTROLLER_ENTITY, pos, state);
        }

        @Override public int size() { return 1; }
        @Override public int[] getAvailableSlots(Direction side) { return new int[]{0}; }
        @Override public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
            return world != null && StorageNetwork.scan(world, pos).accepts(stack);
        }
        @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) { return false; }
        @Override public boolean isEmpty() { return true; }
        @Override public ItemStack getStack(int slot) { return ItemStack.EMPTY; }
        @Override public ItemStack removeStack(int slot, int amount) { return ItemStack.EMPTY; }
        @Override public ItemStack removeStack(int slot) { return ItemStack.EMPTY; }
        @Override public void setStack(int slot, ItemStack stack) {
            if (world == null || stack.isEmpty()) return;
            ItemStack rest = StorageNetwork.scan(world, pos).insert(stack);
            if (!rest.isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY() + 1, pos.getZ(), rest);
        }
        @Override public boolean canPlayerUse(PlayerEntity player) { return false; }
        @Override public void clear() {}
    }

}
