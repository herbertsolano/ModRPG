package com.mimod;

import com.mimod.entity.ModEntities;
import com.mimod.item.ModItems;
import com.mimod.portal.ModPortals;
import com.mimod.portal.PortalLink;
import com.mimod.quest.QuestManager;
import com.mimod.artifact.Artifacts;
import com.mimod.machine.Machines;
import com.mimod.storage.Storage;
import com.mimod.backpack.Backpacks;
import com.mimod.world.SingleOreFeature;
import com.mimod.realm.RealmDirector;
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

import java.util.UUID;

public class DragonRealmMod implements ModInitializer {
    public static final String MOD_ID = "mimod";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

    /** Clave de la dimensión definida en data/mimod/dimension/dragon_realm.json */
    public static final RegistryKey<World> DRAGON_REALM =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "dragon_realm"));

    /** Dimensión propia con 3 biomas: data/mimod/dimension/void_lands.json */
    public static final RegistryKey<World> VOID_LANDS =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "void_lands"));

    /** Dimensión del Warden (cavernas de sculk): data/mimod/dimension/sculk_abyss.json */
    public static final RegistryKey<World> SCULK_ABYSS =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "sculk_abyss"));

    /** Isla del Cielo: islas flotantes y nubes: data/mimod/dimension/sky_realm.json */
    public static final RegistryKey<World> SKY_REALM =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "sky_realm"));
    /** Abismo Marino: océano casi sin tierra, corales y fosas: data/mimod/dimension/sea_abyss.json */
    public static final RegistryKey<World> SEA_ABYSS =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "sea_abyss"));
    /** Bosque del Ocaso: bosque en atardecer eterno con jefes en cadena: data/mimod/dimension/dusk_forest.json (dusk/DuskForest). */
    public static final RegistryKey<World> DUSK_FOREST =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "dusk_forest"));

    /** Máximo de corazones extra que se pueden ganar (cada corazón = 2 de vida). */
    private static final int MAX_EXTRA_HEARTS = 10;
    private static final String HEART_PREFIX = "heart_";

    @Override
    public void onInitialize() {
        ModBlocks.init();
        ModItems.init();
        com.mimod.item.totem.Totems.init();
        ModEntities.init();
        com.mimod.entity.ElementalDragons.init();
        com.mimod.entity.DimensionMobs.init();
        com.mimod.entity.BigCreatures.init();
        com.mimod.entity.CreeperVariants.init();
        RealmDirector.init();
        registerPortalIgnition();
        registerDragonReward();
        QuestManager.init();
        Artifacts.init();
        Machines.init();
        com.mimod.machine.Processing.init();
        com.mimod.guild.Guilds.init();
        com.mimod.quest.Bounties.init();
        com.mimod.decor.Decorations.init();
        Storage.init();
        Backpacks.init();
        com.mimod.waystone.Waystones.init();
        com.mimod.gem.Gems.init();
        com.mimod.rpg.Skills.init();
        com.mimod.rpg.SkillTree.init();
        com.mimod.rpg.ArmorRequirements.init();
        com.mimod.quest.Guide.init();
        com.mimod.world.Seasons.init();
        com.mimod.world.PlayerHome.init();
        com.mimod.rpg.Reputation.init();
        com.mimod.village.VillagerLife.init();
        com.mimod.rpg.Titles.init();
        com.mimod.rpg.WeaponUpgrade.init();
        com.mimod.rpg.Bestiary.init();
        com.mimod.village.ModVillagers.init();
        SingleOreFeature.init();
        com.mimod.world.MobProgression.init();
        com.mimod.world.Dungeons.init();
        com.mimod.adventure.Adventures.init();
        com.mimod.world.BiomeTowers.init();
        com.mimod.farm.Farming.init();
        com.mimod.entity.Vessels.init();
        com.mimod.world.WorldEvents.init();
        com.mimod.world.StructureNights.init();
        com.mimod.world.VillagePieces.init();
        com.mimod.farm.Fishing.init();
        com.mimod.adventure.LichKing.init();
        com.mimod.adventure.ForgeLord.init();
        com.mimod.adventure.GreatWorm.init();
        com.mimod.world.DimensionEvents.init();
        com.mimod.world.RandomDungeons.init();
        com.mimod.world.EndlessTower.init();
        com.mimod.dusk.DuskForest.init();
        com.mimod.rpg.Classes.init();
        com.mimod.config.ServerConfig.init();
        com.mimod.info.InventorySort.init();
        com.mimod.world.PersonalLoot.init();
        com.mimod.world.Graves.init();
        com.mimod.farm.Diet.init();
        com.mimod.world.BetterDungeons.init();
        com.mimod.world.GuardianTorch.init();
        com.mimod.world.HandLights.init();
        com.mimod.world.QualityOfLife.init();
        com.mimod.world.Excavation.init();
        com.mimod.storage.BigChests.init();
        com.mimod.world.Woods.init();
        com.mimod.magic.Magic.init();
        com.mimod.ore.OreApples.init();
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

        Identifier id = Identifier.of(MOD_ID, HEART_PREFIX + UUID.randomUUID());
        health.addPersistentModifier(new EntityAttributeModifier(
                id, 2.0, EntityAttributeModifier.Operation.ADD_VALUE));

        player.sendMessage(Text.literal("¡Has ganado un corazón extra! ❤")
                .formatted(Formatting.RED), false);
    }
}
