package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Árbol de habilidades: 3 ramas (guerrero, explorador, guardián) de 5 nodos con rangos.
 * Cada nivel de cualquier línea de {@link Skills} (por encima del 1) da 1 punto; un nodo pide su padre aprendido.
 */
public final class SkillTree {
    private SkillTree() {}

    public static final int RESET_LEVELS = 5;
    /** El nodo «portador» baja en esto el requisito de las armaduras por rango. */
    public static final int BEARER_REDUCTION = 4;

    public record Node(String id, int branch, String parent, int cost, int maxRank,
                       RegistryEntry<EntityAttribute> attribute, double perRank, EntityAttributeModifier.Operation op) {
        public String key() {
            return "skill_tree.mimod." + id;
        }

        Identifier modifierId() {
            return Identifier.of(DragonRealmMod.MOD_ID, "tree_" + id);
        }
    }

    private static final EntityAttributeModifier.Operation ADD = EntityAttributeModifier.Operation.ADD_VALUE;
    private static final EntityAttributeModifier.Operation BASE = EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE;

    public static final Map<String, Node> NODES = new LinkedHashMap<>();

    private static void node(String id, int branch, String parent, int cost, int max, RegistryEntry<EntityAttribute> attribute,
                             double perRank, EntityAttributeModifier.Operation op) {
        NODES.put(id, new Node(id, branch, parent, cost, max, attribute, perRank, op));
    }

    static {
        node("strength", 0, null, 1, 3, EntityAttributes.GENERIC_ATTACK_DAMAGE, 1, ADD);
        node("vitality", 0, "strength", 1, 5, EntityAttributes.GENERIC_MAX_HEALTH, 2, ADD);
        node("fury", 0, "vitality", 2, 3, EntityAttributes.GENERIC_ATTACK_SPEED, 0.05, BASE);
        node("bearer", 0, "vitality", 2, 3, null, 0, ADD);
        node("berserker", 0, "fury", 3, 1, EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        node("swiftness", 1, null, 1, 3, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.03, BASE);
        node("leap", 1, "swiftness", 1, 3, EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 2, ADD);
        node("reach", 1, "leap", 2, 2, EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, 0.5, ADD);
        node("luck", 1, "leap", 2, 3, EntityAttributes.GENERIC_LUCK, 1, ADD);
        node("lungs", 1, "reach", 3, 1, EntityAttributes.GENERIC_OXYGEN_BONUS, 3, ADD);
        node("mining", 2, null, 1, 3, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.05, BASE);
        node("efficiency", 2, "mining", 1, 3, EntityAttributes.PLAYER_MINING_EFFICIENCY, 2, ADD);
        node("plating", 2, "mining", 1, 3, EntityAttributes.GENERIC_ARMOR, 1, ADD);
        node("steadfast", 2, "plating", 2, 3, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.1, ADD);
        node("bulwark", 2, "steadfast", 3, 1, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 2, ADD);
    }

    public static final AttachmentType<Map<String, Integer>> RANKS = AttachmentRegistry.<Map<String, Integer>>builder()
            .persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath().initializer(Map::of)
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "skill_tree"));

    public static Map<String, Integer> ranks(PlayerEntity player) {
        return player.getAttachedOrElse(RANKS, Map.of());
    }

    public static int rank(PlayerEntity player, String id) {
        return ranks(player).getOrDefault(id, 0);
    }

    public static int earned(PlayerEntity player) {
        int total = 0;
        for (Skills.Line line : Skills.Line.values()) total += Skills.level(player, line) - 1;
        return total;
    }

    public static int spent(PlayerEntity player) {
        int total = 0;
        for (var e : ranks(player).entrySet()) {
            Node node = NODES.get(e.getKey());
            if (node != null) total += node.cost() * e.getValue();
        }
        return total;
    }

    public static int points(PlayerEntity player) {
        return earned(player) - spent(player);
    }

    /** Clave del motivo por el que no se puede aprender, o null si se puede. */
    public static String problem(PlayerEntity player, Node node) {
        if (rank(player, node.id()) >= node.maxRank()) return "skill_tree.mimod.maxed";
        if (node.parent() != null && rank(player, node.parent()) == 0) return "skill_tree.mimod.locked";
        if (points(player) < node.cost()) return "skill_tree.mimod.no_points";
        return null;
    }

    public static boolean learn(ServerPlayerEntity player, String id) {
        Node node = NODES.get(id);
        if (node == null) return false;
        String problem = problem(player, node);
        if (problem != null) {
            player.sendMessage(Text.translatable(problem).formatted(Formatting.RED), true);
            return false;
        }
        Map<String, Integer> ranks = new HashMap<>(ranks(player));
        ranks.merge(id, 1, Integer::sum);
        player.setAttached(RANKS, Map.copyOf(ranks));
        player.sendMessage(Text.translatable("skill_tree.mimod.learned", Text.translatable(node.key()), ranks.get(id))
                .formatted(Formatting.GOLD), true);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.8F, 1.2F);
        apply(player);
        return true;
    }

    /** Devuelve todos los puntos a cambio de {@link #RESET_LEVELS} niveles de experiencia. */
    public static boolean reset(ServerPlayerEntity player) {
        if (ranks(player).isEmpty()) return false;
        if (!player.isCreative()) {
            if (player.experienceLevel < RESET_LEVELS) {
                player.sendMessage(Text.translatable("skill_tree.mimod.reset_cost", RESET_LEVELS).formatted(Formatting.RED), true);
                return false;
            }
            player.addExperienceLevels(-RESET_LEVELS);
        }
        player.setAttached(RANKS, Map.of());
        player.sendMessage(Text.translatable("skill_tree.mimod.reset").formatted(Formatting.YELLOW), true);
        apply(player);
        return true;
    }

    public static int requirementReduction(PlayerEntity player) {
        return BEARER_REDUCTION * rank(player, "bearer");
    }

    /** Pone los modificadores de los nodos aprendidos (lo llama {@link Skills#apply}). */
    public static void apply(PlayerEntity player) {
        for (Node node : NODES.values()) {
            if (node.attribute() == null) continue;
            var instance = player.getAttributeInstance(node.attribute());
            if (instance == null) continue;
            instance.removeModifier(node.modifierId());
            int rank = rank(player, node.id());
            if (rank > 0) instance.addPersistentModifier(new EntityAttributeModifier(node.modifierId(), node.perRank() * rank, node.op()));
        }
        if (player instanceof ServerPlayerEntity server) sync(server);
    }

    // ---------------------------------------------------------------- red

    public record LearnPayload(String id) implements CustomPayload {
        public static final Id<LearnPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "tree_learn"));
        public static final PacketCodec<RegistryByteBuf, LearnPayload> CODEC = PacketCodecs.STRING.<RegistryByteBuf>cast().xmap(LearnPayload::new, LearnPayload::id);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncPayload(Map<String, Integer> ranks, int points) implements CustomPayload {
        public static final Id<SyncPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "tree_sync"));
        public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.<RegistryByteBuf, String, Integer, Map<String, Integer>>map(HashMap::new, PacketCodecs.STRING, PacketCodecs.VAR_INT),
                SyncPayload::ranks, PacketCodecs.VAR_INT, SyncPayload::points, SyncPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null || !ServerPlayNetworking.canSend(player, SyncPayload.ID)) return;
        ServerPlayNetworking.send(player, new SyncPayload(ranks(player), points(player)));
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(LearnPayload.ID, LearnPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(LearnPayload.ID, (payload, context) -> {
            if (payload.id().equals("reset")) reset(context.player());
            else learn(context.player(), payload.id());
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> dispatcher.register(CommandManager.literal("arbol")
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    player.sendMessage(Text.translatable("skill_tree.mimod.points", points(player)).formatted(Formatting.GOLD));
                    for (Node node : NODES.values()) {
                        player.sendMessage(Text.literal(" " + node.id() + " ").append(Text.translatable(node.key()))
                                .append(" " + rank(player, node.id()) + "/" + node.maxRank()).formatted(Formatting.GRAY));
                    }
                    return 1;
                })
                .then(CommandManager.literal("aprender").then(CommandManager.argument("nodo", StringArgumentType.word())
                        .executes(ctx -> learn(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "nodo")) ? 1 : 0)))
                .then(CommandManager.literal("reiniciar").executes(ctx -> reset(ctx.getSource().getPlayerOrThrow()) ? 1 : 0))));
    }

    /** Ramas en orden, para la pantalla. */
    public static List<Node> branch(int branch) {
        return NODES.values().stream().filter(n -> n.branch() == branch).toList();
    }
}
