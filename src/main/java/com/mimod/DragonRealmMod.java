package com.mimod;

import com.mimod.adventure.Adventures;
import com.mimod.adventure.ForgeLord;
import com.mimod.adventure.GreatWorm;
import com.mimod.adventure.LichKing;
import com.mimod.artifact.Artifacts;
import com.mimod.backpack.Backpacks;
import com.mimod.config.ServerConfig;
import com.mimod.decor.Decorations;
import com.mimod.dusk.DuskForest;
import com.mimod.entity.BigCreatures;
import com.mimod.entity.CreeperVariants;
import com.mimod.entity.DimensionMobs;
import com.mimod.entity.ElementalDragons;
import com.mimod.entity.ModEntities;
import com.mimod.entity.Vessels;
import com.mimod.farm.Diet;
import com.mimod.farm.Farming;
import com.mimod.farm.Fishing;
import com.mimod.gem.Gems;
import com.mimod.guild.Guilds;
import com.mimod.info.InventorySort;
import com.mimod.item.CreativeTab;
import com.mimod.item.ModItems;
import com.mimod.item.totem.Totems;
import com.mimod.machine.Machines;
import com.mimod.machine.Processing;
import com.mimod.magic.Magic;
import com.mimod.ore.OreApples;
import com.mimod.portal.ModPortals;
import com.mimod.portal.PortalLink;
import com.mimod.quest.Bounties;
import com.mimod.quest.Guide;
import com.mimod.quest.QuestManager;
import com.mimod.realm.RealmDirector;
import com.mimod.rpg.ArmorRequirements;
import com.mimod.rpg.Bestiary;
import com.mimod.rpg.Classes;
import com.mimod.rpg.Reputation;
import com.mimod.rpg.SkillTree;
import com.mimod.rpg.Skills;
import com.mimod.rpg.Titles;
import com.mimod.rpg.WeaponUpgrade;
import com.mimod.storage.BigChests;
import com.mimod.storage.Storage;
import com.mimod.village.ModVillagers;
import com.mimod.village.VillagerLife;
import com.mimod.waystone.Waystones;
import com.mimod.world.BetterDungeons;
import com.mimod.world.BiomeTowers;
import com.mimod.world.DimensionEvents;
import com.mimod.world.Dungeons;
import com.mimod.world.EndlessTower;
import com.mimod.world.Excavation;
import com.mimod.world.Graves;
import com.mimod.world.GuardianTorch;
import com.mimod.world.HandLights;
import com.mimod.world.MobProgression;
import com.mimod.world.ModParticles;
import com.mimod.world.ModSounds;
import com.mimod.world.PersonalLoot;
import com.mimod.world.PlayerHome;
import com.mimod.world.QualityOfLife;
import com.mimod.world.RandomDungeons;
import com.mimod.world.Seasons;
import com.mimod.world.SingleOreFeature;
import com.mimod.world.StructureNights;
import com.mimod.world.VillagePieces;
import com.mimod.world.Woods;
import com.mimod.world.WorldEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public class DragonRealmMod implements ModInitializer {
    public static final String MOD_ID = "mimod";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Clave de la dimensión definida en data/mimod/dimension/dragon_realm.json */
    public static final RegistryKey<World> DRAGON_REALM =
            RegistryKey.of(RegistryKeys.WORLD, id("dragon_realm"));

    /** Dimensión propia con 3 biomas: data/mimod/dimension/void_lands.json */
    public static final RegistryKey<World> VOID_LANDS =
            RegistryKey.of(RegistryKeys.WORLD, id("void_lands"));

    /** Dimensión del Warden (cavernas de sculk): data/mimod/dimension/sculk_abyss.json */
    public static final RegistryKey<World> SCULK_ABYSS =
            RegistryKey.of(RegistryKeys.WORLD, id("sculk_abyss"));

    /** Isla del Cielo: islas flotantes y nubes: data/mimod/dimension/sky_realm.json */
    public static final RegistryKey<World> SKY_REALM =
            RegistryKey.of(RegistryKeys.WORLD, id("sky_realm"));
    /** Abismo Marino: océano casi sin tierra, corales y fosas: data/mimod/dimension/sea_abyss.json */
    public static final RegistryKey<World> SEA_ABYSS =
            RegistryKey.of(RegistryKeys.WORLD, id("sea_abyss"));
    /** Bosque del Ocaso: bosque en atardecer eterno con jefes en cadena: data/mimod/dimension/dusk_forest.json (dusk/DuskForest). */
    public static final RegistryKey<World> DUSK_FOREST =
            RegistryKey.of(RegistryKeys.WORLD, id("dusk_forest"));

    /** Máximo de corazones extra que se pueden ganar (cada corazón = 2 de vida). */
    private static final int MAX_EXTRA_HEARTS = 10;
    private static final String HEART_PREFIX = "heart_";

    @Override
    public void onInitialize() {
        ModParticles.init();
        ModSounds.init();
        ModBlocks.init();
        ModItems.init();
        Totems.init();
        ModEntities.init();
        ElementalDragons.init();
        DimensionMobs.init();
        BigCreatures.init();
        CreeperVariants.init();
        RealmDirector.init();
        registerPortalIgnition();
        registerDragonReward();
        QuestManager.init();
        Artifacts.init();
        Machines.init();
        Processing.init();
        Guilds.init();
        Bounties.init();
        Decorations.init();
        Storage.init();
        Backpacks.init();
        Waystones.init();
        Gems.init();
        Skills.init();
        SkillTree.init();
        ArmorRequirements.init();
        Guide.init();
        Seasons.init();
        PlayerHome.init();
        Reputation.init();
        VillagerLife.init();
        Titles.init();
        WeaponUpgrade.init();
        Bestiary.init();
        ModVillagers.init();
        SingleOreFeature.init();
        MobProgression.init();
        Dungeons.init();
        Adventures.init();
        BiomeTowers.init();
        Farming.init();
        Vessels.init();
        WorldEvents.init();
        StructureNights.init();
        VillagePieces.init();
        Fishing.init();
        LichKing.init();
        ForgeLord.init();
        GreatWorm.init();
        DimensionEvents.init();
        RandomDungeons.init();
        EndlessTower.init();
        DuskForest.init();
        Classes.init();
        ServerConfig.init();
        InventorySort.init();
        PersonalLoot.init();
        Graves.init();
        Diet.init();
        BetterDungeons.init();
        GuardianTorch.init();
        HandLights.init();
        QualityOfLife.init();
        Excavation.init();
        BigChests.init();
        Woods.init();
        Magic.init();
        OreApples.init();
        CreativeTab.init();
    }

    /** Objeto de encendido sobre un marco válido (ver {@link ModPortals}) → se enciende el portal. */
    private static void registerPortalIgnition() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (player.isSpectator()) return ActionResult.PASS;
            for (PortalLink link : ModPortals.ALL) {
                if (!stack.isOf(link.igniter())) continue;
                // En el cliente solo se comprueba; los bloques los coloca el servidor.
                boolean valid = world.isClient
                        ? link.findShape(world, hit.getBlockPos(), hit.getSide()).isPresent()
                        : link.tryIgnite(world, hit.getBlockPos(), hit.getSide());
                if (!valid) continue;
                if (!world.isClient) {
                    world.playSound(null, hit.getBlockPos(), SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    stack.decrementUnlessCreative(1, player);
                }
                return ActionResult.success(world.isClient);
            }
            return ActionResult.PASS;
        });
    }

    /**
     * Al morir cualquier Ender Dragon suelta 1 corazón del dragón; dentro del Dragon Realm, además,
     * los jugadores cercanos ganan +1 corazón.
     *
     * Nota: la dragona no pasa por LivingEntity#onDeath en un combate normal (su fase DYING le pone
     * la vida a 0 directamente), así que AFTER_DEATH no se dispara. Por eso se detecta cuando se
     * elimina del mundo con motivo KILLED, que ocurre tanto al terminar la animación como con /kill.
     */
    private static void registerDragonReward() {
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (!(entity instanceof EnderDragonEntity)) return;
            if (entity.getRemovalReason() != Entity.RemovalReason.KILLED) return;
            dropDragonHeart(world, entity);
            Box arena = new Box(entity.getBlockPos()).expand(128);
            world.getPlayers(p -> arena.contains(p.getPos())).forEach(p -> QuestManager.onKill(p, entity));
            if (!world.getRegistryKey().equals(DRAGON_REALM)) return;
            rewardNearbyPlayers(world, entity, 128);
        });
    }

    /** 1 corazón del dragón por muerte, en cualquier dimensión: al jugador más cercano o donde murió. */
    public static void dropDragonHeart(ServerWorld world, Entity dragon) {
        ItemStack heart = new ItemStack(ModItems.DRAGON_HEART);
        PlayerEntity player = world.getClosestPlayer(dragon, 128);
        if (player != null) player.getInventory().offerOrDrop(heart);
        else dragon.dropStack(heart);
    }

    public static void rewardNearbyPlayers(ServerWorld world, Entity source, double radius) {
        Box area = new Box(source.getBlockPos()).expand(radius);
        for (ServerPlayerEntity player : world.getPlayers(p -> area.contains(p.getPos()))) {
            grantExtraHeart(player);
        }
    }

    private static void grantExtraHeart(ServerPlayerEntity player) {
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health == null) return;

        long current = health.getModifiers().stream()
                .filter(m -> m.id().getNamespace().equals(MOD_ID)
                        && m.id().getPath().startsWith(HEART_PREFIX))
                .count();
        if (current >= MAX_EXTRA_HEARTS) {
            player.sendMessage(Text.literal("Ya tienes el máximo de corazones extra.")
                    .formatted(Formatting.GRAY), false);
            return;
        }

        Identifier id = id(HEART_PREFIX + UUID.randomUUID());
        health.addPersistentModifier(new EntityAttributeModifier(
                id, 2.0, EntityAttributeModifier.Operation.ADD_VALUE));

        player.sendMessage(Text.literal("¡Has ganado un corazón extra! ❤")
                .formatted(Formatting.RED), false);
    }
}
