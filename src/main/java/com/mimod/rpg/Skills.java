package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mimod.quest.Quest;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/**
 * Progresión abierta: siete líneas que suben por separado según lo que hagas, sin nivel máximo. Cada línea da una
 * ventaja que crece con su nivel (las ventajas dejan de crecer en el nivel {@link #PERK_CAP}, los niveles no).
 */
public final class Skills {
    private Skills() {}

    public static final int PERK_CAP = 50;

    public enum Line {
        COMBAT(Formatting.RED), MAGIC(Formatting.LIGHT_PURPLE), TRADE(Formatting.GREEN), FARMING(Formatting.YELLOW),
        CRAFTING(Formatting.GOLD), EXPLORATION(Formatting.AQUA), RELATIONS(Formatting.LIGHT_PURPLE);

        public final Formatting color;

        Line(Formatting color) {
            this.color = color;
        }

        public String key() {
            return "skill.mimod." + name().toLowerCase();
        }

        /** Línea que sube al completar una misión de ese tipo. */
        public static Line forQuest(Quest.Type type) {
            return switch (type) {
                case KILL -> COMBAT;
                case OBTAIN -> CRAFTING;
                default -> EXPLORATION;
            };
        }
    }

    /** xp: experiencia total por línea; biomes/structures: lo ya descubierto (exploración). */
    public record Progress(Map<String, Integer> xp, List<String> biomes, List<String> structures) {
        public static final Progress START = new Progress(Map.of(), List.of(), List.of());
        public static final Codec<Progress> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("xp").forGetter(Progress::xp),
                Codec.STRING.listOf().optionalFieldOf("biomes", List.of()).forGetter(Progress::biomes),
                Codec.STRING.listOf().optionalFieldOf("structures", List.of()).forGetter(Progress::structures)
        ).apply(i, Progress::new));

        public int xp(Line line) {
            return xp.getOrDefault(line.name(), 0);
        }

        public int level(Line line) {
            return levelFor(xp(line));
        }

        /** Experiencia dentro del nivel actual. */
        public int progress(Line line) {
            int left = xp(line), level = 1;
            while (left >= xpToNext(level)) left -= xpToNext(level++);
            return left;
        }

        public int total() {
            int sum = 0;
            for (Line l : Line.values()) sum += level(l);
            return sum;
        }
    }

    public static final AttachmentType<Progress> PROGRESS = AttachmentRegistry.<Progress>builder()
            .persistent(Progress.CODEC).copyOnDeath().initializer(() -> Progress.START)
            .syncWith(PacketCodecs.codec(Progress.CODEC), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "skills"));

    public static int xpToNext(int level) {
        return 40 + 20 * level;
    }

    public static int levelFor(int xp) {
        int level = 1;
        while (xp >= xpToNext(level)) xp -= xpToNext(level++);
        return level;
    }

    public static Progress progress(PlayerEntity player) {
        return player.getAttachedOrElse(PROGRESS, Progress.START);
    }

    public static int level(PlayerEntity player, Line line) {
        return progress(player).level(line);
    }

    /** Nivel con tope para las ventajas. */
    private static int perk(PlayerEntity player, Line line) {
        return Math.min(PERK_CAP, level(player, line) - 1);
    }

    public static void add(ServerPlayerEntity player, Line line, int amount) {
        if (amount <= 0) return;
        Progress p = progress(player);
        int before = p.level(line);
        Map<String, Integer> xp = new HashMap<>(p.xp());
        xp.merge(line.name(), amount, Integer::sum);
        player.setAttached(PROGRESS, new Progress(Map.copyOf(xp), p.biomes(), p.structures()));
        int after = levelFor(xp.get(line.name()));
        if (after > before) {
            player.sendMessage(Text.translatable("message.mimod.skill_up", Text.translatable(line.key()).formatted(line.color), after)
                    .formatted(Formatting.GOLD), false);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8F, 1.4F);
            apply(player);
        }
    }

    // ---------------------------------------------------------------- ventajas

    /** Magia: −1 % de enfriamiento de las habilidades de espada por nivel (hasta −40 %). */
    public static float cooldownMultiplier(PlayerEntity player) {
        return 1F - Math.min(0.4F, 0.01F * perk(player, Line.MAGIC));
    }

    /** Comercio: probabilidad de que te devuelvan 1 esmeralda en un trato (1 % por nivel, hasta 30 %). */
    public static float refundChance(PlayerEntity player) {
        return Math.min(0.3F, 0.01F * perk(player, Line.TRADE));
    }

    /** Agricultura: probabilidad de cosecha doble (2 % por nivel, hasta 60 %). */
    public static float doubleHarvestChance(PlayerEntity player) {
        return Math.min(0.6F, 0.02F * perk(player, Line.FARMING));
    }

    /** Relaciones: +1 a cada subida de relación por cada 10 niveles. */
    public static int relationBonus(PlayerEntity player) {
        return perk(player, Line.RELATIONS) / 10;
    }

    private record Perk(Line line, RegistryEntry<EntityAttribute> attribute, double perLevel, int every, EntityAttributeModifier.Operation op) {
        Identifier id() {
            return Identifier.of(DragonRealmMod.MOD_ID, "skill_" + line.name().toLowerCase() + "_" + attribute.getKey().get().getValue().getPath());
        }
    }

    private static final List<Perk> PERKS = List.of(
            // +0,5 % por nivel sobre el daño total (arma incluida): +25 % en el tope
            new Perk(Line.COMBAT, EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.005, 1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            new Perk(Line.COMBAT, EntityAttributes.GENERIC_MAX_HEALTH, 1, 5, EntityAttributeModifier.Operation.ADD_VALUE),
            new Perk(Line.CRAFTING, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.01, 1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Perk(Line.EXPLORATION, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.004, 1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Perk(Line.EXPLORATION, EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 1, 10, EntityAttributeModifier.Operation.ADD_VALUE));

    /** Pone los modificadores de atributo de las líneas (al entrar, reaparecer y subir de nivel). */
    public static void apply(PlayerEntity player) {
        for (Perk perk : PERKS) {
            var instance = player.getAttributeInstance(perk.attribute());
            if (instance == null) continue;
            instance.removeModifier(perk.id());
            int steps = perk(player, perk.line()) / perk.every();
            if (steps > 0) instance.addPersistentModifier(new EntityAttributeModifier(perk.id(), perk.perLevel() * steps, perk.op()));
        }
        SkillTree.apply(player);
    }

    // ---------------------------------------------------------------- de dónde sale la experiencia

    /** Comercio: cada trato. */
    public static void onTrade(ServerPlayerEntity player) {
        add(player, Line.TRADE, 4);
        if (player.getRandom().nextFloat() < refundChance(player)) player.getInventory().offerOrDrop(new ItemStack(Items.EMERALD));
    }

    /** Artesanía: cada objeto fabricado o fundido (hasta 8 por vez). */
    public static void onCraft(ServerPlayerEntity player, int amount) {
        add(player, Line.CRAFTING, Math.max(1, Math.min(8, amount)));
    }

    /** Relaciones: cada subida de relación con un aldeano. */
    public static void onRelation(ServerPlayerEntity player, int amount) {
        add(player, Line.RELATIONS, amount * 2);
    }

    /** Exploración: biomas y estructuras nuevas. */
    static void explore(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Progress p = progress(player);
        String biome = world.getBiome(player.getBlockPos()).getKey().map(k -> k.getValue().toString()).orElse("");
        if (!biome.isEmpty() && !p.biomes().contains(biome)) {
            List<String> biomes = new ArrayList<>(p.biomes());
            biomes.add(biome);
            player.setAttached(PROGRESS, new Progress(p.xp(), List.copyOf(biomes), p.structures()));
            add(player, Line.EXPLORATION, 15);
            p = progress(player);
        }
        var start = world.getStructureAccessor().getStructureContaining(player.getBlockPos(), com.mimod.world.Dungeons.EXPLORABLE);
        if (start.hasChildren()) {
            String id = world.getRegistryManager().get(RegistryKeys.STRUCTURE).getId(start.getStructure()) + "@" + start.getPos().toLong();
            if (!p.structures().contains(id)) {
                List<String> found = new ArrayList<>(p.structures());
                found.add(id);
                player.setAttached(PROGRESS, new Progress(p.xp(), p.biomes(), List.copyOf(found)));
                add(player, Line.EXPLORATION, 50);
            }
        }
    }

    /** Cliente → servidor: cambiar de título. */
    public record TitlePayload() implements CustomPayload {
        public static final Id<TitlePayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "cycle_title"));
        public static final PacketCodec<RegistryByteBuf, TitlePayload> CODEC = PacketCodec.unit(new TitlePayload());

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void init() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity player && killed instanceof Monster && killed instanceof LivingEntity living) {
                add(player, Line.COMBAT, Math.max(1, (int) (living.getMaxHealth() / 2)));
            }
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity server) || !(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state)) return;
            add(server, Line.FARMING, 2);
            if (!player.isCreative() && world.random.nextFloat() < doubleHarvestChance(player)) {
                Block.getDroppedStacks(state, (ServerWorld) world, pos, blockEntity, player, player.getMainHandStack())
                        .forEach(stack -> Block.dropStack(world, pos, stack));
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 40 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) if (player.isAlive()) explore(player);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> apply(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> apply(newPlayer));
        PayloadTypeRegistry.playC2S().register(TitlePayload.ID, TitlePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TitlePayload.ID, (payload, context) -> Titles.cycle(context.player()));
    }
}
