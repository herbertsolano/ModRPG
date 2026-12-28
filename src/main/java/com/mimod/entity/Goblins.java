package com.mimod.entity;

import com.mimod.config.ServerConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Comerciantes goblin (idea de Goblin Traders): aparecen en cuevas o en el Nether y nuestras dimensiones, venden cosas raras y se van. */
public final class Goblins {
    /** Ticks que se queda antes de irse (10 minutos). */
    public static final int STAY = 12000;

    /** Oferta: objeto (id), cantidad, precio en la moneda del goblin. */
    record Deal(String id, int count, int price) {}

    static final List<Deal> CAVE_DEALS = List.of(new Deal("minecraft:diamond", 2, 12), new Deal("minecraft:name_tag", 1, 6),
            new Deal("minecraft:saddle", 1, 8), new Deal("minecraft:ender_pearl", 4, 10), new Deal("minecraft:experience_bottle", 8, 10),
            new Deal("minecraft:golden_apple", 2, 14), new Deal("minecraft:enchanted_golden_apple", 1, 48), new Deal("minecraft:totem_of_undying", 1, 40),
            new Deal("minecraft:amethyst_shard", 16, 6), new Deal("mimod:refining_crystal", 1, 20), new Deal("mimod:ember_gem", 1, 16),
            new Deal("mimod:roc_feather", 2, 18), new Deal("mimod:magnet", 1, 14), new Deal("mimod:capacity_2_upgrade", 1, 16));
    static final List<Deal> NETHER_DEALS = List.of(new Deal("minecraft:netherite_scrap", 1, 24), new Deal("minecraft:blaze_rod", 4, 8),
            new Deal("minecraft:ghast_tear", 2, 12), new Deal("minecraft:magma_cream", 6, 6), new Deal("minecraft:wither_skeleton_skull", 1, 40),
            new Deal("minecraft:ancient_debris", 1, 32), new Deal("minecraft:netherite_upgrade_smithing_template", 1, 48),
            new Deal("mimod:void_shard", 3, 14), new Deal("mimod:wither_essence", 1, 20), new Deal("mimod:fire_dragon_scale", 2, 22),
            new Deal("minecraft:fire_charge", 8, 5));

    public static final EntityType<GoblinTrader> GOBLIN_TRADER = ModEntities.register("goblin_trader",
            EntityType.Builder.<GoblinTrader>create((type, world) -> new GoblinTrader(type, world, false), SpawnGroup.CREATURE)
                    .dimensions(0.5F, 1.3F), 0x4E8A2E, 0x8A5A2A);
    public static final EntityType<GoblinTrader> NETHER_GOBLIN_TRADER = ModEntities.register("nether_goblin_trader",
            EntityType.Builder.<GoblinTrader>create((type, world) -> new GoblinTrader(type, world, true), SpawnGroup.CREATURE)
                    .dimensions(0.5F, 1.3F).makeFireImmune(), 0xA03A28, 0xE0B030);

    private Goblins() {}

    public static class GoblinTrader extends WanderingTraderEntity {
        public final boolean nether;

        public GoblinTrader(EntityType<? extends WanderingTraderEntity> type, World world, boolean nether) {
            super(type, world);
            this.nether = nether;
            setDespawnDelay(STAY);
        }

        /** Moneda: esmeraldas en las cuevas, lingotes de oro en el Nether. */
        public Item currency() {
            return nether ? Items.GOLD_INGOT : Items.EMERALD;
        }

        @Override
        protected void fillRecipes() {
            TradeOfferList offers = getOffers();
            List<Deal> pool = new ArrayList<>(nether ? NETHER_DEALS : CAVE_DEALS);
            Random random = getRandom();
            for (int i = 0; i < 6 && !pool.isEmpty(); i++) {
                Deal deal = pool.remove(random.nextInt(pool.size()));
                Item item = Registries.ITEM.get(Identifier.of(deal.id()));
                if (item == Items.AIR) continue;
                int price = deal.price();
                offers.add(new TradeOffer(new TradedItem(currency(), Math.min(64, price)), new ItemStack(item, deal.count()), 2, 10, 0.05F));
            }
            // compra: el goblin también paga por chatarra de su gusto
            Item wanted = nether ? Items.QUARTZ : Items.RAW_COPPER;
            offers.add(new TradeOffer(new TradedItem(wanted, 24), new ItemStack(currency(), nether ? 1 : 2), 6, 5, 0.05F));
        }
    }

    /** ¿Qué goblin toca en esta dimensión? Cueva del mundo normal = goblin; Nether y dimensiones del mod = goblin del Nether; el End, ninguno. */
    public static EntityType<GoblinTrader> kindFor(ServerWorld world, BlockPos pos) {
        if (world.getRegistryKey() == World.OVERWORLD)
            return pos.getY() < 50 && !world.isSkyVisible(pos) ? GOBLIN_TRADER : null;
        return world.getRegistryKey() == World.END ? null : NETHER_GOBLIN_TRADER;
    }

    /** Busca un hueco de 2 de alto con suelo cerca de {@code center}. */
    public static BlockPos spot(ServerWorld world, BlockPos center, Random random) {
        for (int tries = 0; tries < 24; tries++) {
            BlockPos start = center.add(random.nextInt(17) - 8, 0, random.nextInt(17) - 8);
            for (int dy = 4; dy >= -6; dy--) {
                BlockPos p = start.up(dy);
                if (world.getBlockState(p).isAir() && world.getBlockState(p.up()).isAir()
                        && world.getBlockState(p.down()).isSolidBlock(world, p.down()) && !world.getBlockState(p.down()).isOf(Blocks.LAVA))
                    return p;
            }
        }
        return null;
    }

    /** Hace aparecer el goblin que toca cerca del jugador; null si no hay sitio o ya hay uno. */
    public static GoblinTrader visit(ServerWorld world, BlockPos near) {
        EntityType<GoblinTrader> kind = kindFor(world, near);
        if (kind == null || !world.getEntitiesByClass(GoblinTrader.class, new Box(near).expand(96), e -> true).isEmpty())
            return null;
        BlockPos pos = spot(world, near, world.getRandom());
        if (pos == null) return null;
        GoblinTrader goblin = kind.create(world);
        if (goblin == null) return null;
        goblin.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.getRandom().nextFloat() * 360, 0);
        world.spawnEntity(goblin);
        return goblin;
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(GOBLIN_TRADER, MobEntity.createMobAttributes());
        FabricDefaultAttributeRegistry.register(NETHER_GOBLIN_TRADER, MobEntity.createMobAttributes());
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % 1200 != 600 || !ServerConfig.on(ServerConfig.Option.GOBLINS)) return;
            for (ServerPlayerEntity player : world.getPlayers())
                if (!player.isSpectator() && world.getRandom().nextInt(25) == 0) visit(world, player.getBlockPos());
        });
    }
}
