package com.mimod.village;

import com.mimod.DragonRealmMod;
import net.minecraft.server.network.ServerPlayerEntity;
import com.mimod.entity.ModEntities;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Gente de la aldea medieval: el herrero que repara con minerales y los jornaleros que se contratan con esmeraldas. */
public final class Townsfolk {
    private Townsfolk() {}

    public static final EntityType<BlacksmithEntity> BLACKSMITH = ModEntities.register("village_blacksmith",
            EntityType.Builder.create(BlacksmithEntity::new, SpawnGroup.MISC).dimensions(0.6F, 1.95F).eyeHeight(1.62F).maxTrackingRange(10), 0x3A3A40, 0xC06030);

    /** Trabajos de los jornaleros: precio (esmeraldas por 3 días) y herramienta que llevan. */
    public enum Job {
        FARMER(4, Items.IRON_HOE), MINER(6, Items.IRON_PICKAXE), GUARD(8, Items.IRON_SWORD), LUMBERJACK(4, Items.IRON_AXE), MERCHANT(6, Items.EMERALD);

        public final int price;
        public final Item tool;
        EntityType<HirelingEntity> type;

        Job(int price, Item tool) {
            this.price = price;
            this.tool = tool;
        }

        public String key() {
            return name().toLowerCase();
        }

        public EntityType<HirelingEntity> type() {
            return type;
        }
    }

    static {
        int[][] colors = {{0x6B8E23, 0xD2B48C}, {0x5A5A5A, 0xE0B040}, {0x8A8A9A, 0x203070}, {0x7A4A20, 0x2F6F2F}, {0x8E2B2B, 0xE8C070}};
        for (Job job : Job.values()) {
            job.type = ModEntities.register("hired_" + job.key(), EntityType.Builder.<HirelingEntity>create(HirelingEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6F, 1.95F).eyeHeight(1.62F).maxTrackingRange(10), colors[job.ordinal()][0], colors[job.ordinal()][1]);
        }
    }

    /** Días de contrato por pago. */
    public static final int CONTRACT_DAYS = 3;
    public static final long DAY = 24000L;

    public static void init() {
        VillageGuards.init();
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(HirelingMenuPayload.ID, HirelingMenuPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(HirelingActionPayload.ID, HirelingActionPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(HirelingActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (!(player.getServerWorld().getEntityById(payload.entity()) instanceof HirelingEntity worker) || worker.squaredDistanceTo(player) > 8 * 8) return;
            worker.act(player, payload.action());
            openMenu(player, worker); // con 0 días el cliente cierra el panel
        });
        FabricDefaultAttributeRegistry.register(BLACKSMITH, MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25));
        for (Job job : Job.values()) {
            FabricDefaultAttributeRegistry.register(job.type, MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, job == Job.GUARD ? 40 : 24)
                    .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, job == Job.GUARD ? 7 : 2)
                    .add(EntityAttributes.GENERIC_ARMOR, job == Job.GUARD ? 8 : 0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24));
        }
    }

    // ------------------------------------------------------------------------------------------- herrero

    /** Mineral con el que se paga la reparación de {@code stack} (el de su material; hierro si no se sabe). */
    public static Item repairMaterial(ItemStack stack) {
        for (Item ore : List.of(Items.NETHERITE_INGOT, Items.DIAMOND, Items.GOLD_INGOT, Items.IRON_INGOT, Items.LEATHER, Items.COPPER_INGOT)) {
            if (stack.getItem().canRepair(stack, new ItemStack(ore))) return ore;
        }
        return Items.IRON_INGOT;
    }

    /** Cuánto mineral cuesta: 1 por cada 25 % de desgaste (mínimo 1). */
    public static int repairCost(ItemStack stack) {
        return Math.max(1, (int) Math.ceil(4.0 * stack.getDamage() / stack.getMaxDamage()));
    }

    public enum Repair { DONE, NOT_DAMAGED, NO_PAYMENT }

    /** Herrero del pueblo: clic derecho con un arma o armadura gastada y la deja como nueva a cambio de minerales. */
    public static class BlacksmithEntity extends PathAwareEntity {
        public BlacksmithEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
            setPersistent();
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(6, new WanderAroundFarGoal(this, 0.4));
            goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
            goalSelector.add(8, new LookAroundGoal(this));
        }

        public Repair repair(PlayerEntity player, ItemStack stack) {
            if (!stack.isDamageable() || !stack.isDamaged() || !(stack.getItem() instanceof ToolItem || stack.getItem() instanceof ArmorItem
                    || stack.isOf(Items.BOW) || stack.isOf(Items.CROSSBOW) || stack.isOf(Items.TRIDENT) || stack.isOf(Items.SHIELD) || stack.isOf(Items.MACE))) {
                player.sendMessage(Text.translatable("blacksmith.mimod.hello").formatted(Formatting.GRAY), true);
                return Repair.NOT_DAMAGED;
            }
            Item ore = repairMaterial(stack);
            int cost = repairCost(stack);
            if (!player.getAbilities().creativeMode && player.getInventory().count(ore) < cost) {
                player.sendMessage(Text.translatable("blacksmith.mimod.cost", cost, ore.getName()).formatted(Formatting.GRAY), true);
                playSound(SoundEvents.ENTITY_VILLAGER_NO, 1F, 1F);
                return Repair.NO_PAYMENT;
            }
            if (!player.getAbilities().creativeMode) com.mimod.rpg.WeaponUpgrade.take(player, ore, cost);
            stack.setDamage(0);
            player.sendMessage(Text.translatable("blacksmith.mimod.repaired", stack.getName()).formatted(Formatting.GREEN), true);
            playSound(SoundEvents.BLOCK_ANVIL_USE, 1F, 1F);
            return Repair.DONE;
        }

        @Override
        protected ActionResult interactMob(PlayerEntity player, Hand hand) {
            if (getWorld().isClient) return ActionResult.SUCCESS;
            repair(player, player.getStackInHand(hand));
            return ActionResult.CONSUME;
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_VILLAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_VILLAGER_HURT; }
    }

    // ------------------------------------------------------------------------------------------- jornaleros

    // ---------------------------------------------------------------- panel del jornalero

    /** Datos del panel: números = {días que quedan, trabajos hechos, precio de alargar, siguiéndote (1/0)}. */
    public record HirelingMenuPayload(int entity, Text name, String job, BlockPos home, java.util.List<Integer> numbers)
            implements net.minecraft.network.packet.CustomPayload {
        public static final Id<HirelingMenuPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "hireling_menu"));
        public static final net.minecraft.network.codec.PacketCodec<net.minecraft.network.RegistryByteBuf, HirelingMenuPayload> CODEC =
                net.minecraft.network.codec.PacketCodec.tuple(
                        net.minecraft.network.codec.PacketCodecs.VAR_INT, HirelingMenuPayload::entity,
                        net.minecraft.text.TextCodecs.REGISTRY_PACKET_CODEC, HirelingMenuPayload::name,
                        net.minecraft.network.codec.PacketCodecs.STRING, HirelingMenuPayload::job,
                        BlockPos.PACKET_CODEC, HirelingMenuPayload::home,
                        net.minecraft.network.codec.PacketCodecs.VAR_INT.collect(net.minecraft.network.codec.PacketCodecs.toList()), HirelingMenuPayload::numbers,
                        HirelingMenuPayload::new);

        @Override
        public Id<? extends net.minecraft.network.packet.CustomPayload> getId() {
            return ID;
        }
    }

    public record HirelingActionPayload(int entity, String action) implements net.minecraft.network.packet.CustomPayload {
        public static final Id<HirelingActionPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "hireling_action"));
        public static final net.minecraft.network.codec.PacketCodec<net.minecraft.network.RegistryByteBuf, HirelingActionPayload> CODEC =
                net.minecraft.network.codec.PacketCodec.tuple(net.minecraft.network.codec.PacketCodecs.VAR_INT, HirelingActionPayload::entity,
                        net.minecraft.network.codec.PacketCodecs.STRING, HirelingActionPayload::action, HirelingActionPayload::new);

        @Override
        public Id<? extends net.minecraft.network.packet.CustomPayload> getId() {
            return ID;
        }
    }

    public static HirelingMenuPayload menu(HirelingEntity worker) {
        return new HirelingMenuPayload(worker.getId(), worker.getDisplayName(), worker.job().key(), worker.home(),
                java.util.List.of((int) worker.daysLeft(), worker.jobsDone(), worker.job().price, worker.following() ? 1 : 0));
    }

    public static void openMenu(ServerPlayerEntity player, HirelingEntity worker) {
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, menu(worker));
    }

    /** Guarda {@code stack} en el primer cofre o barril a 5 bloques de {@code home}; lo que no quepa, al suelo. */
    public static void deposit(ServerWorld world, BlockPos home, ItemStack stack, MobEntity worker) {
        for (BlockPos pos : BlockPos.iterateOutwards(home, 5, 3, 5)) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof Inventory inventory && !(be instanceof HopperBlockEntity)) {
                stack = HopperBlockEntity.transfer(null, inventory, stack, null);
                if (stack.isEmpty()) return;
            }
        }
        worker.dropStack(stack);
    }

    private static final Map<Block, Block> SAPLINGS = Map.of(Blocks.OAK_LOG, Blocks.OAK_SAPLING, Blocks.SPRUCE_LOG, Blocks.SPRUCE_SAPLING,
            Blocks.BIRCH_LOG, Blocks.BIRCH_SAPLING, Blocks.JUNGLE_LOG, Blocks.JUNGLE_SAPLING, Blocks.ACACIA_LOG, Blocks.ACACIA_SAPLING,
            Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_SAPLING, Blocks.CHERRY_LOG, Blocks.CHERRY_SAPLING);

    /**
     * Jornalero: clic derecho con esmeraldas para contratarlo {@value #CONTRACT_DAYS} días (o alargar el contrato).
     * Trabaja alrededor del sitio donde lo contrataste y guarda lo que consigue en el cofre más cercano.
     * Granjero: cosecha y replanta. Leñador: tala árboles enteros y replanta. Minero: saca piedra y minerales.
     * Guardia: ataca a los monstruos cercanos. Comerciante: vende lo del cofre por esmeraldas.
     * El dueño, agachado, cambia el lugar de trabajo a donde está ahora.
     */
    public static class HirelingEntity extends PathAwareEntity {
        private UUID owner;
        private BlockPos home;
        private long contractEnd;
        private int workCooldown = 40;
        private BlockPos target;
        private boolean following;
        private int jobsDone;

        public HirelingEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
            setPersistent();
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(job().tool));
            setEquipmentDropChance(EquipmentSlot.MAINHAND, 0F);
        }

        public Job job() {
            for (Job job : Job.values()) if (job.type == getType()) return job;
            return Job.FARMER;
        }

        public boolean isHired() {
            return owner != null && getWorld().getTime() < contractEnd;
        }

        public Optional<UUID> owner() {
            return Optional.ofNullable(owner);
        }

        public BlockPos home() {
            return home == null ? getBlockPos() : home;
        }

        public boolean following() {
            return following;
        }

        public int jobsDone() {
            return jobsDone;
        }

        public long daysLeft() {
            return isHired() ? (contractEnd - getWorld().getTime() + DAY - 1) / DAY : 0;
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.1, true));
            goalSelector.add(6, new WanderAroundFarGoal(this, 0.5));
            goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
            goalSelector.add(8, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, HostileEntity.class, 10, true, false,
                    e -> job() == Job.GUARD && isHired() && e.squaredDistanceTo(following ? getPos() : home().toCenterPos()) < 24 * 24));
        }

        /** Contrata (o alarga) pagando con esmeraldas. Devuelve si se hizo. */
        public boolean hire(PlayerEntity player) {
            if (owner != null && isHired() && !owner.equals(player.getUuid())) {
                player.sendMessage(Text.translatable("hireling.mimod.taken").formatted(Formatting.RED), true);
                return false;
            }
            int price = job().price;
            if (!player.getAbilities().creativeMode && player.getInventory().count(Items.EMERALD) < price) {
                player.sendMessage(Text.translatable("hireling.mimod.price", price, CONTRACT_DAYS).formatted(Formatting.GRAY), true);
                return false;
            }
            if (!player.getAbilities().creativeMode) com.mimod.rpg.WeaponUpgrade.take(player, Items.EMERALD, price);
            long now = getWorld().getTime();
            if (!isHired() || home == null) home = getBlockPos();
            owner = player.getUuid();
            contractEnd = Math.max(contractEnd, now) + CONTRACT_DAYS * DAY;
            player.sendMessage(Text.translatable("hireling.mimod.hired", getDisplayName(), daysLeft()).formatted(Formatting.GREEN), true);
            playSound(SoundEvents.ENTITY_VILLAGER_YES, 1F, 1F);
            return true;
        }

        /** Botones del panel (solo el dueño): FOLLOW (seguir/dejar de seguir), WORK_HERE, EXTEND, FIRE. Devuelve si se hizo. */
        public boolean act(PlayerEntity player, String action) {
            if (!isHired() || !player.getUuid().equals(owner)) return false;
            switch (action) {
                case "FOLLOW" -> following = !following;
                case "WORK_HERE" -> {
                    home = getBlockPos();
                    following = false;
                }
                case "EXTEND" -> {
                    return hire(player);
                }
                case "FIRE" -> {
                    contractEnd = getWorld().getTime();
                    following = false;
                    player.sendMessage(Text.translatable("hireling.mimod.fired", getDisplayName()).formatted(Formatting.YELLOW), false);
                }
                default -> {
                    return false;
                }
            }
            return true;
        }

        @Override
        protected ActionResult interactMob(PlayerEntity player, Hand hand) {
            if (getWorld().isClient) return ActionResult.SUCCESS;
            if (player.isSneaking() && isHired() && player.getUuid().equals(owner)) {
                home = getBlockPos();
                following = false;
                player.sendMessage(Text.translatable("hireling.mimod.home").formatted(Formatting.GREEN), true);
            } else if (player.getStackInHand(hand).isOf(Items.EMERALD) || !isHired()) {
                hire(player);
            } else if (player.getUuid().equals(owner) && player instanceof ServerPlayerEntity serverPlayer) {
                openMenu(serverPlayer, this); // panel del jornalero
            } else {
                player.sendMessage(Text.translatable("hireling.mimod.status", Text.translatable("hireling.mimod.job." + job().key()), daysLeft())
                        .formatted(Formatting.GOLD), true);
            }
            return ActionResult.CONSUME;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (owner != null && !isHired()) {
                PlayerEntity boss = world.getPlayerByUuid(owner);
                if (boss != null) boss.sendMessage(Text.translatable("hireling.mimod.ended", getDisplayName()).formatted(Formatting.YELLOW), false);
                owner = null;
                target = null;
                following = false;
            }
            if (!isHired()) return;
            if (following) { // te sigue y no trabaja; si te alejas mucho, aparece a tu lado
                PlayerEntity boss = world.getPlayerByUuid(owner);
                if (boss != null && boss.getWorld() == world) {
                    double d = squaredDistanceTo(boss);
                    if (d > 24 * 24) requestTeleport(boss.getX(), boss.getY(), boss.getZ());
                    else if (d > 3 * 3) getNavigation().startMovingTo(boss, 1.15);
                    else getNavigation().stop();
                }
                return;
            }
            if (squaredDistanceTo(home.toCenterPos()) > 20 * 20 && getTarget() == null) getNavigation().startMovingTo(home.getX(), home.getY(), home.getZ(), 1.0);
            if (--workCooldown > 0) return;
            workCooldown = 40;
            if (work(world)) jobsDone++;
        }

        /** Un paso de trabajo (cada 2 s). Devuelve si hizo algo. */
        public boolean work(ServerWorld world) {
            return switch (job()) {
                case FARMER -> farm(world);
                case LUMBERJACK -> chop(world);
                case MINER -> roll(world, "hireling/miner", 30);
                case MERCHANT -> trade(world);
                case GUARD -> false;
            };
        }

        private boolean reach(BlockPos pos) {
            if (pos.isWithinDistance(getPos(), 3.0)) return true;
            getNavigation().startMovingTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.8);
            return false;
        }

        private boolean farm(ServerWorld world) {
            if (target == null || !(world.getBlockState(target).getBlock() instanceof CropBlock crop) || !crop.isMature(world.getBlockState(target))) {
                target = null;
                for (BlockPos pos : BlockPos.iterateOutwards(home, 8, 2, 8)) {
                    BlockState state = world.getBlockState(pos);
                    if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                        target = pos.toImmutable();
                        break;
                    }
                }
                if (target == null) return false;
            }
            if (!reach(target)) return false;
            BlockState state = world.getBlockState(target);
            for (ItemStack drop : Block.getDroppedStacks(state, world, target, null, this, getMainHandStack())) deposit(world, home, drop, this);
            world.setBlockState(target, ((CropBlock) state.getBlock()).withAge(0));
            swingHand(Hand.MAIN_HAND);
            target = null;
            return true;
        }

        private boolean chop(ServerWorld world) {
            if (target == null || !world.getBlockState(target).isIn(BlockTags.LOGS)) {
                target = null;
                for (BlockPos pos : BlockPos.iterateOutwards(home, 10, 4, 10)) {
                    // solo troncos de árbol: tronco sobre tierra con hojas encima (no las casas)
                    if (world.getBlockState(pos).isIn(BlockTags.LOGS) && world.getBlockState(pos.down()).isIn(BlockTags.DIRT) && hasLeaves(world, pos)) {
                        target = pos.toImmutable();
                        break;
                    }
                }
                if (target == null) return false;
            }
            if (!reach(target)) return false;
            Block log = world.getBlockState(target).getBlock();
            Set<BlockPos> seen = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(target));
            while (!queue.isEmpty() && seen.size() < 64) {
                BlockPos pos = queue.poll();
                if (!seen.add(pos) || !world.getBlockState(pos).isIn(BlockTags.LOGS)) continue;
                for (ItemStack drop : Block.getDroppedStacks(world.getBlockState(pos), world, pos, null, this, getMainHandStack())) deposit(world, home, drop, this);
                world.removeBlock(pos, false);
                for (BlockPos next : BlockPos.iterate(pos.add(-1, 0, -1), pos.add(1, 1, 1))) if (!seen.contains(next)) queue.add(next.toImmutable());
            }
            world.setBlockState(target, SAPLINGS.getOrDefault(log, Blocks.OAK_SAPLING).getDefaultState());
            swingHand(Hand.MAIN_HAND);
            playSound(SoundEvents.BLOCK_WOOD_BREAK, 1F, 1F);
            target = null;
            return true;
        }

        private static boolean hasLeaves(World world, BlockPos base) {
            for (int y = 1; y < 12; y++) {
                BlockPos up = base.up(y);
                if (world.getBlockState(up).isIn(BlockTags.LEAVES)) return true;
                for (Direction d : Direction.Type.HORIZONTAL) if (world.getBlockState(up.offset(d)).isIn(BlockTags.LEAVES)) return true;
                if (!world.getBlockState(up).isIn(BlockTags.LOGS)) return false;
            }
            return false;
        }

        private int ticks;

        /** Minero: cada {@code every} pasos (≈1 min) guarda una tirada de su tabla de botín. */
        private boolean roll(ServerWorld world, String table, int every) {
            if (++ticks % every != 0) return false;
            LootTable loot = world.getServer().getReloadableRegistries()
                    .getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, table)));
            for (ItemStack stack : loot.generateLoot(new LootContextParameterSet.Builder(world).add(LootContextParameters.ORIGIN, getPos())
                    .build(LootContextTypes.CHEST))) deposit(world, home, stack, this);
            swingHand(Hand.MAIN_HAND);
            return true;
        }

        /** Lo que compra el comerciante: objeto → cuántos por esmeralda. */
        public static final Map<Item, Integer> PRICES = Map.of(Items.WHEAT, 20, Items.CARROT, 22, Items.POTATO, 22, Items.OAK_LOG, 16,
                Items.SPRUCE_LOG, 16, Items.BIRCH_LOG, 16, Items.COBBLESTONE, 32, Items.COAL, 12, Items.IRON_INGOT, 3, Items.BEETROOT, 15);

        /** Comerciante: cada ≈2 min vende del cofre lo que pueda (un tipo de objeto) y deja las esmeraldas. */
        private boolean trade(ServerWorld world) {
            if (++ticks % 60 != 0) return false;
            for (BlockPos pos : BlockPos.iterateOutwards(home, 5, 3, 5)) {
                if (!(world.getBlockEntity(pos) instanceof Inventory inventory) || world.getBlockEntity(pos) instanceof HopperBlockEntity) continue;
                for (int i = 0; i < inventory.size(); i++) {
                    ItemStack stack = inventory.getStack(i);
                    Integer per = PRICES.get(stack.getItem());
                    if (per == null || stack.getCount() < per) continue;
                    int emeralds = stack.getCount() / per;
                    stack.decrement(emeralds * per);
                    inventory.markDirty();
                    deposit(world, home, new ItemStack(Items.EMERALD, emeralds), this);
                    playSound(SoundEvents.ENTITY_VILLAGER_TRADE, 1F, 1F);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            if (owner != null) nbt.putUuid("Owner", owner);
            if (home != null) nbt.put("Home", NbtHelper.fromBlockPos(home));
            nbt.putLong("ContractEnd", contractEnd);
            nbt.putBoolean("Following", following);
            nbt.putInt("JobsDone", jobsDone);
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
            home = NbtHelper.toBlockPos(nbt, "Home").orElse(null);
            contractEnd = nbt.getLong("ContractEnd");
            following = nbt.getBoolean("Following");
            jobsDone = nbt.getInt("JobsDone");
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_VILLAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_VILLAGER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_VILLAGER_DEATH; }
    }
}
