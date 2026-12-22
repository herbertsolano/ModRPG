package com.mimod.quest;

import com.mimod.DragonRealmMod;
import com.mimod.artifact.Artifacts;
import com.mimod.item.BossFragments;
import com.mimod.item.ModItems;
import com.mimod.magic.Magic;
import com.mimod.rpg.Classes;
import com.mimod.rpg.SkillTree;
import com.mimod.rpg.Skills;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Predicate;

/**
 * Guía del aventurero: libro que se da al entrar por primera vez, con los primeros pasos (se marcan solos) y un capítulo por sistema.
 * Textos en guide.mimod.<capítulo> y guide.mimod.<capítulo>.text; las teclas entran como %s, así salen las que tenga puestas cada uno.
 */
public final class Guide {
    private Guide() {}

    /** keys: teclas (sin «key.mimod.») que rellenan los %s del texto, en orden. */
    public record Chapter(String id, String icon, List<String> keys) {
        Chapter(String id, String icon, String... keys) {
            this(id, icon, List.of(keys));
        }

        public String key() {
            return "guide.mimod." + id;
        }
    }

    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter("start", "mimod:guide_book"),
            new Chapter("keys", "minecraft:lever", "quests", "class", "talents", "artifacts", "grimoire", "spell", "map", "minimap", "look_hud",
                    "recipes", "uses", "options"),
            new Chapter("classes", "minecraft:iron_sword", "class", "ability_1", "ability_2", "ability_3", "talents"),
            new Chapter("magic", "mimod:spell_book_fireball", "spell", "grimoire"),
            new Chapter("quests", "mimod:quest_book", "quests"),
            new Chapter("villages", "minecraft:emerald"),
            new Chapter("gear", "mimod:refining_crystal"),
            new Chapter("artifacts", "minecraft:totem_of_undying", "artifacts"),
            new Chapter("pets", "minecraft:saddle"),
            new Chapter("dimensions", "minecraft:ender_eye", "map"),
            new Chapter("bosses", "minecraft:nether_star"),
            new Chapter("danger", "minecraft:clock"),
            new Chapter("home", "minecraft:chest"));

    /** Primeros pasos en el orden recomendado; el servidor sabe cuáles están hechos. */
    public enum FirstStep {
        CLASS(p -> Classes.get(p).ordinal() != 0),
        QUEST(p -> !progress(p).completed().isEmpty()),
        TREE(p -> !SkillTree.ranks(p).isEmpty()),
        STRUCTURE(p -> !Skills.progress(p).structures().isEmpty()),
        ARTIFACT(p -> !Artifacts.inventory(p).isEmpty()),
        SPELL(p -> !Magic.known(p).isEmpty()),
        DIMENSION(p -> Quests.ALL.stream().anyMatch(q -> q.type() == Quest.Type.VISIT && q.target().getNamespace().equals(DragonRealmMod.MOD_ID)
                && p.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, q.target())) != null && progress(p).isDone(q))),
        BOSS(p -> Quests.ALL.stream().anyMatch(q -> q.type() == Quest.Type.KILL && BossFragments.BOSSES.contains(q.target().getPath())
                && progress(p).isDone(q)));

        private final Predicate<ServerPlayerEntity> done;

        FirstStep(Predicate<ServerPlayerEntity> done) {
            this.done = done;
        }

        public boolean done(ServerPlayerEntity player) {
            return done.test(player);
        }

        public boolean in(int bits) {
            return (bits >> ordinal() & 1) != 0;
        }

        public String key() {
            return "guide.mimod.step." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static QuestProgress progress(PlayerEntity player) {
        return player.getAttachedOrElse(QuestManager.PROGRESS, QuestProgress.EMPTY);
    }

    /** Pasos hechos, un bit por {@link FirstStep}. */
    public static int doneBits(ServerPlayerEntity player) {
        int bits = 0;
        for (FirstStep step : FirstStep.values()) if (step.done(player)) bits |= 1 << step.ordinal();
        return bits;
    }

    /** Si ya se le ha dado la guía (también a quien ya jugaba antes de que existiera). */
    private static final AttachmentType<Boolean> GIVEN = AttachmentRegistry.<Boolean>builder().persistent(Codec.BOOL).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "guide_given"));

    public static boolean give(ServerPlayerEntity player) {
        if (player.getAttachedOrElse(GIVEN, false)) return false;
        player.setAttached(GIVEN, true);
        player.getInventory().offerOrDrop(new ItemStack(ModItems.GUIDE_BOOK));
        return true;
    }

    public static void open(ServerPlayerEntity player) {
        if (player.networkHandler != null && ServerPlayNetworking.canSend(player, OpenPayload.ID)) ServerPlayNetworking.send(player, new OpenPayload(doneBits(player)));
    }

    public static class GuideItem extends Item {
        public GuideItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            if (player instanceof ServerPlayerEntity server) open(server);
            return TypedActionResult.success(player.getStackInHand(hand), world.isClient);
        }
    }

    // ---------------------------------------------------------------- red

    /** Cliente → servidor: botón «Guía» de la pantalla de misiones. */
    public record RequestPayload() implements CustomPayload {
        public static final Id<RequestPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "guide_request"));
        public static final PacketCodec<RegistryByteBuf, RequestPayload> CODEC = PacketCodec.unit(new RequestPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record OpenPayload(int done) implements CustomPayload {
        public static final Id<OpenPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "guide_open"));
        public static final PacketCodec<RegistryByteBuf, OpenPayload> CODEC = PacketCodecs.VAR_INT.<RegistryByteBuf>cast().xmap(OpenPayload::new, OpenPayload::done);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(RequestPayload.ID, RequestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenPayload.ID, OpenPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RequestPayload.ID, (payload, context) -> open(context.player()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> give(handler.getPlayer()));
    }
}
