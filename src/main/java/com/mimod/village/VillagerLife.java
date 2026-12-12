package com.mimod.village;

import com.mimod.DragonRealmMod;
import com.mimod.rpg.Reputation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.village.VillagerProfession;

/**
 * Aldeanos con vida propia: cada uno tiene nombre, personalidad, gustos y una relación (-100 a 100) con cada jugador.
 * Clic derecho abre un menú (hablar, saludar, bromear, regalo, comerciar, contratar, cortejar, matrimonio e hijos).
 * Hacerse amigo sube la reputación con las aldeas; con buena reputación las relaciones suben más rápido.
 */
public final class VillagerLife {
    private VillagerLife() {}

    public enum Personality {
        KIND(3, 0.6F, 0.5F), SHY(2, 0.5F, 0.35F), GRUMPY(1, 0.3F, 0.3F), FUNNY(2, 0.9F, 0.5F), PROUD(2, 0.4F, 0.4F), ROMANTIC(2, 0.6F, 0.85F);

        public final int talk;
        public final float joke, flirt;

        Personality(int talk, float joke, float flirt) {
            this.talk = talk;
            this.joke = joke;
            this.flirt = flirt;
        }

        public Text label() {
            return Text.translatable("villager.mimod.personality." + name().toLowerCase());
        }
    }

    public enum Action { TALK, GREET, JOKE, GIFT, TRADE, HIRE, FLIRT, PROPOSE, CHILD, STORY, DIVORCE }

    public enum Tier {
        ENEMY(-100), STRANGER(-19), ACQUAINTANCE(10), FRIEND(40), CLOSE(70), SOULMATE(90);

        public final int min;

        Tier(int min) {
            this.min = min;
        }

        public static Tier of(int relation) {
            Tier result = ENEMY;
            for (Tier t : values()) if (relation >= t.min) result = t;
            return result;
        }

        public Text label() {
            return Text.translatable("villager.mimod.tier." + name().toLowerCase());
        }
    }

    /** Requisitos: contratar 20, cortejar 40, matrimonio 80 (con anillo), hijos 90 (casados, cada 3 días). */
    public static final int HIRE_MIN = 20, FLIRT_MIN = 40, MARRY_MIN = 80, CHILD_MIN = 90, CHILD_DAYS = 3;

    public record Life(String name, boolean female, Personality personality, List<String> likes, List<String> dislikes,
                       Map<String, Integer> relations, Map<String, Long> days, String spouse, String parent) {
        public static final Codec<Life> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Life::name),
                Codec.BOOL.fieldOf("female").forGetter(Life::female),
                Codec.STRING.xmap(Personality::valueOf, Personality::name).fieldOf("personality").forGetter(Life::personality),
                Codec.STRING.listOf().fieldOf("likes").forGetter(Life::likes),
                Codec.STRING.listOf().fieldOf("dislikes").forGetter(Life::dislikes),
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("relations").forGetter(Life::relations),
                Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("days").forGetter(Life::days),
                Codec.STRING.optionalFieldOf("spouse", "").forGetter(Life::spouse),
                Codec.STRING.optionalFieldOf("parent", "").forGetter(Life::parent)).apply(i, Life::new));

        public int relation(PlayerEntity player) {
            return relations.getOrDefault(player.getUuidAsString(), 0);
        }

        public boolean marriedTo(PlayerEntity player) {
            return spouse.equals(player.getUuidAsString());
        }
    }

    public static final AttachmentType<Life> LIFE = AttachmentRegistry.<Life>builder().persistent(Life.CODEC)
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "villager_life"));
    /** Con quién está casado el jugador (UUID del aldeano, vacío si nadie). */
    public static final AttachmentType<String> SPOUSE = AttachmentRegistry.<String>builder().persistent(Codec.STRING).copyOnDeath()
            .initializer(() -> "").buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "spouse"));

    public static final Item RING = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "engagement_ring"),
            new Item(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));

    private static final List<String> MALE = List.of("Alonso", "Bruno", "Diego", "Esteban", "Fermín", "Gonzalo", "Hernán", "Iñigo", "Julián",
            "Lorenzo", "Martín", "Nuño", "Óscar", "Pablo", "Ramiro", "Sancho", "Tomás", "Vicente", "Rodrigo", "Gaspar");
    private static final List<String> FEMALE = List.of("Alba", "Beatriz", "Carmen", "Dolores", "Elena", "Fátima", "Graciela", "Inés", "Jimena",
            "Leonor", "María", "Nuria", "Olivia", "Paloma", "Rosa", "Sofía", "Teresa", "Urraca", "Violeta", "Ximena");
    static final List<Item> LIKES = List.of(Items.CAKE, Items.COOKIE, Items.BREAD, Items.PUMPKIN_PIE, Items.APPLE, Items.GOLDEN_CARROT,
            Items.POPPY, Items.DANDELION, Items.CORNFLOWER, Items.SUNFLOWER, Items.BOOK, Items.HONEY_BOTTLE, Items.SWEET_BERRIES,
            Items.MELON_SLICE, Items.AMETHYST_SHARD, Items.GLOW_BERRIES, Items.BLUE_ORCHID, Items.LILY_OF_THE_VALLEY);
    static final List<Item> DISLIKES = List.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.BONE, Items.GUNPOWDER,
            Items.INK_SAC, Items.DIRT, Items.SLIME_BALL, Items.PUFFERFISH);
    /** Regalos que gustan a todos (+5). */
    static final List<Item> VALUABLE = List.of(Items.EMERALD, Items.DIAMOND, Items.GOLD_INGOT);

    /** Si es true, el clic al aldeano hace lo de siempre (lo usa "Comerciar"). */
    public static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> false);

    /** Crea (la primera vez) la vida del aldeano: nombre, personalidad y gustos, sacados de su UUID. */
    public static Life life(VillagerEntity villager) {
        Life life = villager.getAttached(LIFE);
        if (life != null) return life;
        Random rng = new Random(villager.getUuid().getMostSignificantBits());
        boolean female = rng.nextBoolean();
        List<Item> likes = new ArrayList<>(LIKES), dislikes = new ArrayList<>(DISLIKES);
        java.util.Collections.shuffle(likes, rng);
        java.util.Collections.shuffle(dislikes, rng);
        life = new Life((female ? FEMALE : MALE).get(rng.nextInt(20)), female, Personality.values()[rng.nextInt(Personality.values().length)],
                likes.subList(0, 3).stream().map(i -> Registries.ITEM.getId(i).toString()).toList(),
                dislikes.subList(0, 2).stream().map(i -> Registries.ITEM.getId(i).toString()).toList(), Map.of(), Map.of(), "", "");
        villager.setAttached(LIFE, life);
        if (villager.getCustomName() == null) villager.setCustomName(Text.literal(life.name()));
        return life;
    }

    private static Life with(Life l, Map<String, Integer> relations, Map<String, Long> days, String spouse) {
        return new Life(l.name(), l.female(), l.personality(), l.likes(), l.dislikes(), relations, days, spouse, l.parent());
    }

    public static void setRelation(VillagerEntity villager, PlayerEntity player, int value) {
        Life l = life(villager);
        Map<String, Integer> relations = new HashMap<>(l.relations());
        relations.put(player.getUuidAsString(), Math.max(-100, Math.min(100, value)));
        villager.setAttached(LIFE, with(l, relations, l.days(), l.spouse()));
    }

    /** Cambia la relación; las subidas grandes también suben la reputación con las aldeas. */
    public static void change(VillagerEntity villager, ServerPlayerEntity player, int amount) {
        if (amount > 0) {
            amount += com.mimod.rpg.Skills.relationBonus(player);
            com.mimod.rpg.Skills.onRelation(player, amount);
        }
        setRelation(villager, player, life(villager).relation(player) + amount);
        if (amount >= 4) Reputation.add(player, 1);
        ((ServerWorld) villager.getWorld()).spawnParticles(amount > 0 ? ParticleTypes.HEART : ParticleTypes.ANGRY_VILLAGER,
                villager.getX(), villager.getEyeY() + 0.4, villager.getZ(), amount > 0 ? 3 : 1, 0.3, 0.2, 0.3, 0);
    }

    /** ¿Ya hizo {@code action} hoy (o en los últimos {@code days} días)? Si no, lo apunta. */
    private static boolean used(VillagerEntity villager, PlayerEntity player, String action, long day, int days) {
        Life l = life(villager);
        String key = action + ":" + player.getUuidAsString();
        Long last = l.days().get(key);
        if (last != null && day < last + days) return true;
        Map<String, Long> map = new HashMap<>(l.days());
        map.put(key, day);
        villager.setAttached(LIFE, with(l, l.relations(), map, l.spouse()));
        return false;
    }

    private static Text line(String key, Object... args) {
        return Text.translatable("villager.mimod." + key, args);
    }

    public static long day(ServerWorld world) {
        return world.getTimeOfDay() / 24000L;
    }

    /** Trabajo de jornalero que hace según su oficio. */
    public static Townsfolk.Job jobFor(VillagerProfession profession) {
        String id = Registries.VILLAGER_PROFESSION.getId(profession).getPath();
        return switch (id) {
            case "farmer", "shepherd" -> Townsfolk.Job.FARMER;
            case "toolsmith", "armorer", "weaponsmith", "mason" -> Townsfolk.Job.MINER;
            case "fletcher", "leatherworker" -> Townsfolk.Job.LUMBERJACK;
            case "none", "nitwit" -> Townsfolk.Job.GUARD;
            default -> Townsfolk.Job.MERCHANT;
        };
    }

    /** Hace la acción y devuelve lo que dice el aldeano. {@code day}: día del mundo (los tests lo fijan). */
    public static Text act(ServerPlayerEntity player, VillagerEntity villager, Action action, long day) {
        Life life = life(villager);
        int relation = life.relation(player);
        Personality p = life.personality();
        boolean liked = Reputation.standing(player).ordinal() >= Reputation.Standing.FRIEND.ordinal();
        var random = villager.getRandom();
        if (relation < Tier.STRANGER.min && action != Action.GIFT && action != Action.TALK && action != Action.STORY) return line("refuse");
        switch (action) {
            case TALK -> {
                if (used(villager, player, "talk", day, 1)) return line("talk.again");
                change(villager, player, p.talk + (liked ? 1 : 0));
                Tier tier = Tier.of(life(villager).relation(player));
                String group = tier.ordinal() >= Tier.CLOSE.ordinal() ? "close" : tier.ordinal() >= Tier.ACQUAINTANCE.ordinal() ? "friend" : "stranger";
                return line("talk." + group + "." + random.nextInt(3), player.getName());
            }
            case GREET -> {
                if (used(villager, player, "greet", day, 1)) return line("greet.again");
                change(villager, player, 1 + (liked ? 1 : 0));
                return line("greet." + p.name().toLowerCase(), player.getName());
            }
            case JOKE -> {
                if (used(villager, player, "joke", day, 1)) return line("joke.again");
                boolean good = random.nextFloat() < p.joke;
                change(villager, player, good ? 4 : -3);
                return line(good ? "joke.good" : "joke.bad");
            }
            case GIFT -> {
                ItemStack stack = player.getMainHandStack();
                if (stack.isEmpty() || stack.isOf(RING)) return line("gift.empty");
                if (used(villager, player, "gift", day, 1)) return line("gift.again");
                String id = Registries.ITEM.getId(stack.getItem()).toString();
                int amount = life.likes().contains(id) ? (p == Personality.PROUD ? 10 : 8) : life.dislikes().contains(id) ? -6
                        : VALUABLE.contains(stack.getItem()) ? 5 : 2;
                stack.decrementUnlessCreative(1, player);
                change(villager, player, amount);
                villager.playSound(amount > 0 ? SoundEvents.ENTITY_VILLAGER_YES : SoundEvents.ENTITY_VILLAGER_NO, 1F, 1F);
                return line(amount >= 8 ? "gift.love" : amount < 0 ? "gift.hate" : "gift.ok", stack.getName());
            }
            case TRADE -> {
                if (!Reputation.canTrade(player)) {
                    villager.playSound(SoundEvents.ENTITY_VILLAGER_NO, 1F, 1F);
                    return line("hated");
                }
                if (relation < Tier.STRANGER.min) return line("refuse");
                BYPASS.set(true);
                try {
                    villager.interact(player, Hand.MAIN_HAND);
                } finally {
                    BYPASS.set(false);
                }
                return line("trade");
            }
            case HIRE -> {
                if (villager.isBaby() || relation < HIRE_MIN) return line("hire.no", HIRE_MIN);
                Townsfolk.Job job = jobFor(villager.getVillagerData().getProfession());
                var worker = job.type().create(villager.getWorld());
                if (worker == null) return line("hire.no", HIRE_MIN);
                worker.refreshPositionAndAngles(villager.getX(), villager.getY(), villager.getZ(), villager.getYaw(), 0);
                if (!worker.hire(player)) return line("hire.price", job.price);
                worker.setCustomName(Text.literal(life.name()));
                villager.getWorld().spawnEntity(worker);
                villager.discard();
                return line("hire.yes", Text.translatable("hireling.mimod.job." + job.key()));
            }
            case FLIRT -> {
                if (villager.isBaby() || relation < FLIRT_MIN || !life.spouse().isEmpty() && !life.marriedTo(player)) return line("flirt.no");
                if (used(villager, player, "flirt", day, 1)) return line("flirt.again");
                boolean good = random.nextFloat() < p.flirt;
                change(villager, player, good ? 6 : -4);
                return line(good ? "flirt.good" : "flirt.bad");
            }
            case PROPOSE -> {
                if (!life.spouse().isEmpty() || !player.getAttachedOrElse(SPOUSE, "").isEmpty() || villager.isBaby()) return line("propose.taken");
                if (relation < MARRY_MIN) return line("propose.no", MARRY_MIN);
                if (!player.getMainHandStack().isOf(RING)) return line("propose.ring");
                player.getMainHandStack().decrementUnlessCreative(1, player);
                villager.setAttached(LIFE, with(life(villager), life(villager).relations(), life(villager).days(), player.getUuidAsString()));
                player.setAttached(SPOUSE, villager.getUuidAsString());
                Reputation.add(player, 20);
                var advancement = player.getServer().getAdvancementLoader().get(Identifier.of(DragonRealmMod.MOD_ID, "married"));
                if (advancement != null) player.getAdvancementTracker().grantCriterion(advancement, "married");
                change(villager, player, 10);
                villager.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1F, 1F);
                return line("propose.yes", player.getName());
            }
            case STORY -> {
                return com.mimod.quest.Story.talk(player);
            }
            case DIVORCE -> {
                if (!life.marriedTo(player)) return line("divorce.no");
                villager.setAttached(LIFE, with(life, life.relations(), life.days(), ""));
                player.setAttached(SPOUSE, "");
                change(villager, player, -40);
                Reputation.add(player, -10);
                return line("divorce.yes");
            }
            case CHILD -> {
                if (!life.marriedTo(player) || relation < CHILD_MIN) return line("child.no", CHILD_MIN);
                if (used(villager, player, "child", day, CHILD_DAYS)) return line("child.wait", CHILD_DAYS);
                VillagerEntity baby = EntityType.VILLAGER.create(villager.getWorld());
                if (baby == null) return line("child.no", CHILD_MIN);
                baby.refreshPositionAndAngles(villager.getX(), villager.getY(), villager.getZ(), 0, 0);
                baby.initialize((ServerWorld) villager.getWorld(), villager.getWorld().getLocalDifficulty(villager.getBlockPos()), SpawnReason.BREEDING, null);
                baby.setBreedingAge(-24000 * CHILD_DAYS);
                Life child = life(baby);
                baby.setAttached(LIFE, new Life(child.name(), child.female(), child.personality(), child.likes(), child.dislikes(),
                        Map.of(player.getUuidAsString(), 60), Map.of(), "", player.getUuidAsString()));
                villager.getWorld().spawnEntity(baby);
                change(villager, player, 5);
                return line("child.yes", baby.getName());
            }
        }
        return Text.empty();
    }

    // ------------------------------------------------------------------------------------------- red

    /** Abre (o refresca) el menú: nombre, personalidad, relación, lo que dijo y qué botones se pueden usar. */
    public record MenuPayload(int entity, Text name, String personality, int relation, Text line, int flags) implements CustomPayload {
        public static final Id<MenuPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "villager_menu"));
        public static final PacketCodec<RegistryByteBuf, MenuPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, MenuPayload::entity, TextCodecs.REGISTRY_PACKET_CODEC, MenuPayload::name,
                PacketCodecs.STRING, MenuPayload::personality, PacketCodecs.VAR_INT, MenuPayload::relation,
                TextCodecs.REGISTRY_PACKET_CODEC, MenuPayload::line, PacketCodecs.VAR_INT, MenuPayload::flags, MenuPayload::new);
        public static final int MARRIED = 1, CAN_FLIRT = 2, CAN_PROPOSE = 4, CAN_CHILD = 8, CAN_HIRE = 16, BABY = 32;

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record ActionPayload(int entity, String action) implements CustomPayload {
        public static final Id<ActionPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "villager_action"));
        public static final PacketCodec<RegistryByteBuf, ActionPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, ActionPayload::entity, PacketCodecs.STRING, ActionPayload::action, ActionPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static int flags(PlayerEntity player, VillagerEntity villager) {
        Life l = life(villager);
        int r = l.relation(player), f = 0;
        boolean free = l.spouse().isEmpty() && player.getAttachedOrElse(SPOUSE, "").isEmpty();
        if (l.marriedTo(player)) f |= MenuPayload.MARRIED;
        if (!villager.isBaby() && r >= FLIRT_MIN) f |= MenuPayload.CAN_FLIRT;
        if (!villager.isBaby() && free && r >= MARRY_MIN) f |= MenuPayload.CAN_PROPOSE;
        if (l.marriedTo(player) && r >= CHILD_MIN) f |= MenuPayload.CAN_CHILD;
        if (!villager.isBaby() && r >= HIRE_MIN) f |= MenuPayload.CAN_HIRE;
        if (villager.isBaby()) f |= MenuPayload.BABY;
        return f;
    }

    public static void openMenu(ServerPlayerEntity player, VillagerEntity villager, Text line) {
        Life l = life(villager);
        ServerPlayNetworking.send(player, new MenuPayload(villager.getId(), villager.getDisplayName(), l.personality().name(), l.relation(player), line,
                flags(player, villager)));
    }

    /** Regalos que trae el cónyuge por la mañana (idea de MCA). */
    public static final List<net.minecraft.item.Item> SPOUSE_GIFTS = List.of(net.minecraft.item.Items.BREAD, net.minecraft.item.Items.COOKIE,
            net.minecraft.item.Items.POPPY, net.minecraft.item.Items.DANDELION, net.minecraft.item.Items.APPLE, net.minecraft.item.Items.EMERALD,
            net.minecraft.item.Items.PUMPKIN_PIE, net.minecraft.item.Items.CAKE);

    /** Si tu cónyuge está cerca por la mañana, te da un regalo una vez al día. */
    public static boolean spouseGift(ServerPlayerEntity player) {
        return player.getServerWorld().getTimeOfDay() % 24000 <= 6000 && giveSpouseGift(player);
    }

    public static boolean giveSpouseGift(ServerPlayerEntity player) {
        String id = player.getAttachedOrElse(SPOUSE, "");
        if (id.isEmpty()) return false;
        if (!(player.getServerWorld().getEntity(java.util.UUID.fromString(id)) instanceof VillagerEntity spouse)
                || !life(spouse).marriedTo(player) || spouse.squaredDistanceTo(player) > 24 * 24) return false;
        if (used(spouse, player, "spouse_gift", day(player.getServerWorld()), 1)) return false;
        var gift = new net.minecraft.item.ItemStack(SPOUSE_GIFTS.get(spouse.getRandom().nextInt(SPOUSE_GIFTS.size())));
        player.sendMessage(Text.literal("<" + life(spouse).name() + "> ").append(line("spouse.gift", gift.getName())), false);
        player.getInventory().offerOrDrop(gift);
        spouse.playSound(SoundEvents.ENTITY_VILLAGER_CELEBRATE, 1F, 1F);
        return true;
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 200 == 0) server.getPlayerManager().getPlayerList().forEach(VillagerLife::spouseGift);
        });
        PayloadTypeRegistry.playS2C().register(MenuPayload.ID, MenuPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (!(player.getServerWorld().getEntityById(payload.entity()) instanceof VillagerEntity villager) || villager.squaredDistanceTo(player) > 8 * 8) return;
            Action action;
            try {
                action = Action.valueOf(payload.action());
            } catch (IllegalArgumentException e) {
                return;
            }
            Text said = act(player, villager, action, day(player.getServerWorld()));
            if (villager.isAlive() && action != Action.TRADE) openMenu(player, villager, said);
            else player.sendMessage(Text.literal("<" + life(villager).name() + "> ").append(said), false);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof VillagerEntity villager) life(villager);
        });
    }
}
