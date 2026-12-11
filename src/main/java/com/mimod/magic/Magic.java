package com.mimod.magic;

import com.mimod.DragonRealmMod;
import com.mimod.item.ArmorSets;
import com.mimod.item.ModItems;
import com.mimod.rpg.Classes;
import com.mimod.rpg.Skills;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Magia: maná (adjunto del jugador), báculos que lanzan el hechizo elegido (tecla B lo cambia) y libros que enseñan hechizos.
 *  El maná máximo sube con la rama Magia, la clase mago y los zafiros de la armadura; el set de hueso potencia la sombra. */
public final class Magic {
    private Magic() {}

    public enum School { FIRE, ICE, LIGHTNING, LIFE, SHADOW, EARTH }

    /** Rango del hechizo. */
    public enum Tier { LOW, MEDIUM, HIGH, KING, DIVINE;
        public Text title() {
            return Text.translatable("spell.mimod.tier." + name().toLowerCase());
        }
    }

    /** Forma de un hechizo generado; cada escuela le pone su efecto (ver {@link #hit}). */
    public enum Mechanic { BOLT, NOVA, BLAST, CONE, BEAM, STRIKES, DASH, BUFF, ALLY_BUFF, HEAL }

    /** Plantilla de hechizo generado: {@code mult} multiplica el daño base del rango. */
    public record Template(String id, Tier tier, Mechanic mechanic, float mult, float range, float radius, int count) {}

    /** Hechizo. Los 30 primeros están hechos a mano; el resto sale de {@link #TEMPLATES} × escuela
     *  (por escuela: 15 bajos, 9 medios, 7 altos, 5 reyes y 3 divinos). El nombre se guarda en el jugador: no cambiarlo. */
    public static final class Spell {
        private static final List<Spell> ALL = new ArrayList<>();
        private static final Map<String, Spell> BY_NAME = new java.util.HashMap<>();
        /** Mantener igual que TEMPLATES en tools/gen_textures.py. */
        public static final List<Template> TEMPLATES = List.of(
                new Template("dart", Tier.LOW, Mechanic.BOLT, 1.0F, 20, 0, 0), new Template("touch", Tier.LOW, Mechanic.BOLT, 1.3F, 4, 0, 0),
                new Template("shard", Tier.LOW, Mechanic.BOLT, 0.8F, 32, 0, 0), new Template("pulse", Tier.LOW, Mechanic.NOVA, 0.8F, 0, 3, 0),
                new Template("strike", Tier.LOW, Mechanic.CONE, 1.0F, 4, 0, 0), new Template("breath", Tier.LOW, Mechanic.CONE, 0.8F, 5, 0, 0),
                new Template("fist", Tier.LOW, Mechanic.BOLT, 1.2F, 6, 0, 0), new Template("sting", Tier.LOW, Mechanic.BOLT, 0.9F, 16, 0, 0),
                new Template("flash", Tier.LOW, Mechanic.BLAST, 0.8F, 20, 2, 0), new Template("orb", Tier.LOW, Mechanic.BLAST, 1.0F, 24, 2.5F, 0),
                new Template("mark", Tier.LOW, Mechanic.BOLT, 0.6F, 40, 0, 0), new Template("ward", Tier.LOW, Mechanic.BUFF, 1.0F, 0, 0, 0),
                new Template("stride", Tier.LOW, Mechanic.DASH, 0.8F, 6, 0, 0), new Template("blessing", Tier.LOW, Mechanic.HEAL, 1.0F, 0, 0, 0),
                new Template("spear", Tier.MEDIUM, Mechanic.BEAM, 1.0F, 24, 0, 0), new Template("wave", Tier.MEDIUM, Mechanic.NOVA, 1.0F, 0, 5, 0),
                new Template("burst", Tier.MEDIUM, Mechanic.BLAST, 1.0F, 24, 3.5F, 0), new Template("fan", Tier.MEDIUM, Mechanic.CONE, 1.0F, 7, 0, 0),
                new Template("volley", Tier.MEDIUM, Mechanic.STRIKES, 1.0F, 24, 3, 3), new Template("armor", Tier.MEDIUM, Mechanic.BUFF, 1.0F, 0, 0, 0),
                new Template("rush", Tier.MEDIUM, Mechanic.DASH, 1.0F, 8, 0, 0), new Template("aura", Tier.MEDIUM, Mechanic.ALLY_BUFF, 1.0F, 0, 0, 0),
                new Template("whirlwind", Tier.HIGH, Mechanic.NOVA, 1.2F, 0, 6, 0), new Template("ray", Tier.HIGH, Mechanic.BEAM, 1.3F, 32, 0, 0),
                new Template("barrage", Tier.HIGH, Mechanic.STRIKES, 1.0F, 28, 4, 5), new Template("aegis", Tier.HIGH, Mechanic.ALLY_BUFF, 1.0F, 0, 0, 0),
                new Template("tempest", Tier.HIGH, Mechanic.BLAST, 1.1F, 28, 5, 0), new Template("onslaught", Tier.HIGH, Mechanic.DASH, 1.3F, 10, 0, 0),
                new Template("judgment", Tier.KING, Mechanic.BEAM, 1.5F, 40, 0, 0), new Template("dominion", Tier.KING, Mechanic.NOVA, 1.2F, 0, 9, 0),
                new Template("avatar", Tier.KING, Mechanic.BUFF, 1.0F, 0, 0, 0), new Template("deluge", Tier.KING, Mechanic.STRIKES, 1.0F, 32, 6, 8),
                new Template("apocalypse", Tier.DIVINE, Mechanic.NOVA, 1.3F, 0, 16, 0), new Template("ascension", Tier.DIVINE, Mechanic.ALLY_BUFF, 1.0F, 0, 0, 0));
        private static final int[] COST = {10, 25, 35, 50, 80}, COOLDOWN = {20, 60, 120, 300, 1200};

        public static final Spell FIREBALL = new Spell("FIREBALL", School.FIRE, Tier.LOW, 10, 15, null);
        public static final Spell FIRE_RAIN = new Spell("FIRE_RAIN", School.FIRE, Tier.MEDIUM, 30, 80, null);
        public static final Spell FLAME_WAVE = new Spell("FLAME_WAVE", School.FIRE, Tier.HIGH, 35, 100, null);
        public static final Spell METEOR = new Spell("METEOR", School.FIRE, Tier.KING, 50, 300, null);
        public static final Spell INFERNO = new Spell("INFERNO", School.FIRE, Tier.DIVINE, 80, 1200, null);
        public static final Spell FROST_BOLT = new Spell("FROST_BOLT", School.ICE, Tier.LOW, 12, 20, null);
        public static final Spell FROST_NOVA = new Spell("FROST_NOVA", School.ICE, Tier.MEDIUM, 25, 60, null);
        public static final Spell BLIZZARD = new Spell("BLIZZARD", School.ICE, Tier.HIGH, 35, 100, null);
        public static final Spell ICE_PRISON = new Spell("ICE_PRISON", School.ICE, Tier.KING, 50, 300, null);
        public static final Spell ABSOLUTE_ZERO = new Spell("ABSOLUTE_ZERO", School.ICE, Tier.DIVINE, 80, 1200, null);
        public static final Spell SPARK = new Spell("SPARK", School.LIGHTNING, Tier.LOW, 8, 15, null);
        public static final Spell LIGHTNING = new Spell("LIGHTNING", School.LIGHTNING, Tier.MEDIUM, 25, 50, null);
        public static final Spell CHAIN_LIGHTNING = new Spell("CHAIN_LIGHTNING", School.LIGHTNING, Tier.HIGH, 30, 60, null);
        public static final Spell STORM = new Spell("STORM", School.LIGHTNING, Tier.KING, 50, 300, null);
        public static final Spell WRATH_OF_HEAVEN = new Spell("WRATH_OF_HEAVEN", School.LIGHTNING, Tier.DIVINE, 80, 1200, null);
        public static final Spell HEAL = new Spell("HEAL", School.LIFE, Tier.LOW, 20, 40, null);
        public static final Spell REGENERATION = new Spell("REGENERATION", School.LIFE, Tier.MEDIUM, 30, 200, null);
        public static final Spell PURIFY = new Spell("PURIFY", School.LIFE, Tier.HIGH, 35, 200, null);
        public static final Spell SANCTUARY = new Spell("SANCTUARY", School.LIFE, Tier.KING, 50, 400, null);
        public static final Spell REBIRTH = new Spell("REBIRTH", School.LIFE, Tier.DIVINE, 80, 1200, null);
        public static final Spell DRAIN = new Spell("DRAIN", School.SHADOW, Tier.LOW, 15, 30, null);
        public static final Spell SHADOW_WOLVES = new Spell("SHADOW_WOLVES", School.SHADOW, Tier.MEDIUM, 40, 400, null);
        public static final Spell CURSE = new Spell("CURSE", School.SHADOW, Tier.HIGH, 35, 120, null);
        public static final Spell SHADOW_STEP = new Spell("SHADOW_STEP", School.SHADOW, Tier.KING, 50, 200, null);
        public static final Spell ECLIPSE = new Spell("ECLIPSE", School.SHADOW, Tier.DIVINE, 80, 1200, null);
        public static final Spell PUSH = new Spell("PUSH", School.EARTH, Tier.LOW, 15, 40, null);
        public static final Spell STONE_WALL = new Spell("STONE_WALL", School.EARTH, Tier.MEDIUM, 20, 100, null);
        public static final Spell EARTHQUAKE = new Spell("EARTHQUAKE", School.EARTH, Tier.HIGH, 35, 120, null);
        public static final Spell STONE_SKIN = new Spell("STONE_SKIN", School.EARTH, Tier.KING, 50, 400, null);
        public static final Spell CATACLYSM = new Spell("CATACLYSM", School.EARTH, Tier.DIVINE, 80, 1200, null);

        static {
            for (School school : School.values())
                for (Template t : TEMPLATES) {
                    boolean support = t.mechanic() == Mechanic.BUFF || t.mechanic() == Mechanic.ALLY_BUFF || t.mechanic() == Mechanic.HEAL;
                    int i = t.tier().ordinal();
                    new Spell(school.name() + "_" + t.id().toUpperCase(), school, t.tier(), COST[i] + (support ? 5 : 0), COOLDOWN[i] * (support ? 3 : 1), t);
                }
        }

        public final School school;
        public final Tier tier;
        public final int cost, cooldown;
        /** null = hecho a mano en {@link #perform}. */
        public final Template template;
        private final String name;
        private final int ordinal;

        private Spell(String name, School school, Tier tier, int cost, int cooldown, Template template) {
            this.name = name;
            this.school = school;
            this.tier = tier;
            this.cost = cost;
            this.cooldown = cooldown;
            this.template = template;
            this.ordinal = ALL.size();
            ALL.add(this);
            BY_NAME.put(name, this);
        }

        public String name() {
            return name;
        }

        public int ordinal() {
            return ordinal;
        }

        public static Spell[] values() {
            return ALL.toArray(new Spell[0]);
        }

        public static Spell valueOf(String name) {
            Spell s = BY_NAME.get(name);
            if (s == null) throw new IllegalArgumentException(name);
            return s;
        }

        public String key() {
            return name.toLowerCase();
        }

        public Text title() {
            return Text.translatable("spell.mimod." + key());
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final AttachmentType<Integer> MANA = AttachmentRegistry.<Integer>builder().persistent(Codec.INT).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "mana"));
    public static final AttachmentType<List<String>> KNOWN = AttachmentRegistry.<List<String>>builder().persistent(Codec.STRING.listOf())
            .copyOnDeath().buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "known_spells"));
    public static final AttachmentType<List<String>> EQUIPPED = AttachmentRegistry.<List<String>>builder().persistent(Codec.STRING.listOf())
            .copyOnDeath().buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "equipped_spells"));
    public static final AttachmentType<String> SELECTED = AttachmentRegistry.<String>builder().persistent(Codec.STRING).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "selected_spell"));

    // ---- objetos ----
    /** Báculo: {@code power} multiplica el efecto y {@code discount} el coste de maná. */
    public static class StaffItem extends Item {
        public final float power, discount;

        public StaffItem(Settings settings, float power, float discount) {
            super(settings);
            this.power = power;
            this.discount = discount;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (world.isClient) return TypedActionResult.success(stack);
            return cast((ServerPlayerEntity) user, stack) ? TypedActionResult.success(stack) : TypedActionResult.fail(stack);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("item.mimod.staff.desc", Math.round(power * 100), Math.round((1 - discount) * 100)).formatted(Formatting.GRAY));
        }
    }

    /** Libro de hechizo: al usarlo aprendes el hechizo y el libro se gasta. */
    public static class SpellBookItem extends Item {
        public final Spell spell;

        public SpellBookItem(Settings settings, Spell spell) {
            super(settings);
            this.spell = spell;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (world.isClient) return TypedActionResult.success(stack);
            if (!learn((ServerPlayerEntity) user, spell)) {
                user.sendMessage(Text.translatable("spell.mimod.already", spell.title()).formatted(Formatting.GRAY), true);
                return TypedActionResult.fail(stack);
            }
            stack.decrementUnlessCreative(1, user);
            return TypedActionResult.success(stack);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("spell.mimod." + spell.key() + ".desc").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("spell.mimod.tier_line", Text.translatable("spell.mimod.school." + spell.school.name().toLowerCase()), spell.tier.title()).formatted(Formatting.GOLD));
            tooltip.add(Text.translatable("spell.mimod.cost", spell.cost).formatted(Formatting.AQUA));
        }
    }

    public static final StaffItem WOODEN_STAFF = staff("wooden_staff", 1.0F, 1.0F, Rarity.COMMON);
    public static final StaffItem CRYSTAL_STAFF = staff("crystal_staff", 1.3F, 0.9F, Rarity.UNCOMMON);
    public static final StaffItem ABYSS_STAFF = staff("abyss_staff", 1.6F, 0.8F, Rarity.RARE);
    public static final StaffItem DRAGON_STAFF = staff("dragon_staff", 2.0F, 0.7F, Rarity.EPIC);
    public static final Map<Spell, Item> BOOKS = new java.util.LinkedHashMap<>();

    static {
        for (Spell s : Spell.values())
            BOOKS.put(s, ModItems.register("spell_book_" + s.key(), new SpellBookItem(new Item.Settings().maxCount(1).rarity(Rarity.values()[Math.min(3, s.tier.ordinal())]), s)));
    }

    private static StaffItem staff(String id, float power, float discount, Rarity rarity) {
        return (StaffItem) ModItems.register(id, new StaffItem(new Item.Settings().maxCount(1).maxDamage(250 + (int) (power * 300)).rarity(rarity), power, discount));
    }

    public static List<Item> items() {
        List<Item> all = new ArrayList<>(List.of(WOODEN_STAFF, CRYSTAL_STAFF, ABYSS_STAFF, DRAGON_STAFF));
        all.addAll(BOOKS.values());
        return all;
    }

    // ---- maná ----
    public static int maxMana(PlayerEntity player) {
        int max = 50 + 5 * Skills.level(player, Skills.Line.MAGIC);
        if (Classes.get(player) == Classes.PlayerClass.MAGE) max += 50;
        for (ItemStack armor : player.getArmorItems()) max += 10 * com.mimod.gem.Gems.count(armor, com.mimod.gem.Gems.Type.SAPPHIRE);
        return max;
    }

    public static int mana(PlayerEntity player) {
        Integer m = player.getAttached(MANA);
        return m == null ? maxMana(player) : Math.min(m, maxMana(player));
    }

    public static void setMana(PlayerEntity player, int value) {
        player.setAttached(MANA, Math.max(0, Math.min(value, maxMana(player))));
    }

    /** Gasta maná si hay suficiente (en creativo es gratis). */
    public static boolean spend(PlayerEntity player, int cost) {
        if (player.isCreative()) return true;
        int m = mana(player);
        if (m < cost) {
            player.sendMessage(Text.translatable("spell.mimod.no_mana", cost).formatted(Formatting.BLUE), true);
            return false;
        }
        setMana(player, m - cost);
        return true;
    }

    // ---- hechizos conocidos ----
    public static List<Spell> known(PlayerEntity player) {
        return parse(player.getAttachedOrElse(KNOWN, List.of()));
    }

    public static List<Spell> equipped(PlayerEntity player) {
        return parse(player.getAttachedOrElse(EQUIPPED, List.of()));
    }

    /** Espacios del grimorio. */
    public static final int SLOTS = 6;

    /** Reglas del grimorio: como mucho {@link #SLOTS} hechizos y un solo divino; con un divino, de los otros elementos
     *  solo cabe un hechizo por encima de bajo, y como mucho alto. Sin divino: hasta 3 reyes y, con reyes, el resto medio o bajo. Devuelve la clave del motivo, o null si vale. */
    public static String problem(List<Spell> spells) {
        if (spells.size() > SLOTS) return "spell.mimod.rule.slots";
        for (School school : School.values())
            if (spells.stream().filter(s -> s.school == school && s.tier == Tier.KING).count() > 2) return "spell.mimod.rule.two_kings";
        List<Spell> divine = spells.stream().filter(s -> s.tier == Tier.DIVINE).toList();
        if (divine.size() > 1) return "spell.mimod.rule.one_divine";
        if (divine.isEmpty()) {
            // sin divino: hasta 3 reyes, y si llevas alguno el resto solo medio o bajo
            long kings = spells.stream().filter(s -> s.tier == Tier.KING).count();
            if (kings > 3) return "spell.mimod.rule.three_kings";
            if (kings > 0 && spells.stream().anyMatch(s -> s.tier == Tier.HIGH)) return "spell.mimod.rule.kings_medium";
            return null;
        }
        School own = divine.get(0).school;
        List<Spell> others = spells.stream().filter(s -> s.school != own && s.tier != Tier.LOW).toList();
        if (others.size() > 1) return "spell.mimod.rule.basics";
        if (!others.isEmpty() && others.get(0).tier.ordinal() > Tier.HIGH.ordinal()) return "spell.mimod.rule.high";
        return null;
    }

    /** Pone o quita un hechizo del grimorio; false (con aviso) si rompe las reglas o no lo conoce. */
    public static boolean equip(ServerPlayerEntity player, Spell spell, boolean on) {
        List<Spell> list = new ArrayList<>(equipped(player));
        if (on) {
            if (!known(player).contains(spell) || list.contains(spell)) return false;
            list.add(spell);
            String why = problem(list);
            if (why != null) {
                player.sendMessage(Text.translatable(why).formatted(Formatting.RED), true);
                return false;
            }
        } else if (!list.remove(spell)) return false;
        player.setAttached(EQUIPPED, list.stream().map(Spell::name).toList());
        if (on && selected(player) == null) player.setAttached(SELECTED, spell.name());
        sync(player);
        return true;
    }

    private static List<Spell> parse(List<String> ids) {
        List<Spell> out = new ArrayList<>();
        for (String s : ids) {
            try {
                out.add(Spell.valueOf(s));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return out;
    }

    public static boolean learn(ServerPlayerEntity player, Spell spell) {
        List<Spell> known = known(player);
        if (known.contains(spell)) return false;
        List<String> ids = new ArrayList<>(player.getAttachedOrElse(KNOWN, List.of()));
        ids.add(spell.name());
        player.setAttached(KNOWN, ids);
        if (problem(append(equipped(player), spell)) == null) {
            player.setAttached(EQUIPPED, append(equipped(player), spell).stream().map(Spell::name).toList());
            if (selected(player) == null) player.setAttached(SELECTED, spell.name());
        }
        player.sendMessage(Text.translatable("spell.mimod.learned", spell.title()).formatted(Formatting.LIGHT_PURPLE), false);
        sound(player, SoundEvents.ENTITY_PLAYER_LEVELUP);
        sync(player);
        return true;
    }

    private static List<Spell> append(List<Spell> list, Spell spell) {
        List<Spell> out = new ArrayList<>(list);
        out.add(spell);
        return out;
    }

    public static Spell selected(PlayerEntity player) {
        String s = player.getAttached(SELECTED);
        if (s == null) return null;
        try {
            Spell spell = Spell.valueOf(s);
            return equipped(player).contains(spell) ? spell : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Pasa al siguiente hechizo aprendido (tecla B). */
    public static Spell cycle(ServerPlayerEntity player) {
        List<Spell> known = equipped(player);
        if (known.isEmpty()) {
            player.sendMessage(Text.translatable(known(player).isEmpty() ? "spell.mimod.none" : "spell.mimod.equip_some").formatted(Formatting.GRAY), true);
            return null;
        }
        Spell next = known.get((known.indexOf(selected(player)) + 1) % known.size());
        player.setAttached(SELECTED, next.name());
        player.sendMessage(Text.translatable("spell.mimod.selected", next.title()).formatted(Formatting.LIGHT_PURPLE), true);
        sync(player);
        return next;
    }

    /** Lanza el hechizo elegido con el báculo. */
    public static boolean cast(ServerPlayerEntity player, ItemStack staff) {
        Spell spell = selected(player);
        if (spell == null || !(staff.getItem() instanceof StaffItem item)) {
            player.sendMessage(Text.translatable("spell.mimod.none").formatted(Formatting.GRAY), true);
            return false;
        }
        if (player.getItemCooldownManager().isCoolingDown(item)) return false;
        if (!spend(player, Math.max(1, Math.round(spell.cost * item.discount)))) return false;
        float power = item.power * (1F + 0.05F * com.mimod.rpg.WeaponUpgrade.level(staff));
        if (spell.school == School.SHADOW && ArmorSets.fullSet(player) == com.mimod.adventure.LichKing.BONE_ARMOR_MATERIAL) power *= 1.5F;
        perform(player, spell, power);
        player.getItemCooldownManager().set(item, Math.round(spell.cooldown * Skills.cooldownMultiplier(player)));
        staff.damage(1, player, LivingEntity.getSlotForHand(player.getActiveHand()));
        sync(player);
        return true;
    }

    /** Efecto del hechizo; devuelve a cuántas criaturas alcanzó (para los tests). */
    public static int perform(ServerPlayerEntity player, Spell spell, float power) {
        ServerWorld world = player.getServerWorld();
        Vec3d look = player.getRotationVector();
        switch (spell.name()) {
            case "FIREBALL" -> {
                fireball(player, player.getEyePos().add(look), look.multiply(1.5));
                sound(player, SoundEvents.ENTITY_BLAZE_SHOOT);
                return 0;
            }
            case "FIRE_RAIN" -> {
                Vec3d at = aim(player, 24);
                for (int i = 0; i < 4 + Math.round(power * 3); i++) {
                    Vec3d from = at.add(world.random.nextGaussian() * 2.5, 12 + i, world.random.nextGaussian() * 2.5);
                    fireball(player, from, new Vec3d(0, -1.2, 0));
                }
                sound(player, SoundEvents.ITEM_FIRECHARGE_USE);
                return 0;
            }
            case "FROST_BOLT" -> {
                LivingEntity t = target(player, 24);
                line(player, t == null ? aim(player, 24) : t.getEyePos(), ParticleTypes.SNOWFLAKE);
                sound(player, SoundEvents.BLOCK_GLASS_BREAK);
                if (t == null) return 0;
                t.damage(magic(player), 5F * power);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3), player);
                t.setFrozenTicks(t.getMinFreezeDamageTicks() + 100);
                return 1;
            }
            case "FROST_NOVA" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 6)) {
                    e.damage(magic(player), 4F * power);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 4), player);
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 120);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getBodyY(0.5), player.getZ(), 80, 3, 0.5, 3, 0.05);
                sound(player, SoundEvents.ENTITY_PLAYER_HURT_FREEZE);
                return hit;
            }
            case "LIGHTNING" -> {
                LivingEntity t = target(player, 32);
                return bolt(player, t == null ? aim(player, 32) : t.getPos(), 8F * power);
            }
            case "CHAIN_LIGHTNING" -> {
                LivingEntity t = target(player, 24);
                if (t == null) return 0;
                List<LivingEntity> struck = new ArrayList<>();
                Vec3d from = player.getEyePos();
                for (LivingEntity cur = t; cur != null && struck.size() < 4; ) {
                    line(player, from, cur.getEyePos(), ParticleTypes.ELECTRIC_SPARK);
                    cur.damage(magic(player), 6F * power);
                    struck.add(cur);
                    from = cur.getEyePos();
                    LivingEntity last = cur;
                    cur = world.getEntitiesByClass(LivingEntity.class, cur.getBoundingBox().expand(6), e -> foe(player, e) && !struck.contains(e))
                            .stream().min(java.util.Comparator.comparingDouble(e -> e.squaredDistanceTo(last))).orElse(null);
                }
                sound(player, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT);
                return struck.size();
            }
            case "HEAL" -> {
                for (PlayerEntity p : allies(player, 8)) p.heal(6F * power);
                world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.8), player.getZ(), 10, 2, 0.5, 2, 0);
                sound(player, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME);
                return 0;
            }
            case "REGENERATION" -> {
                for (PlayerEntity p : allies(player, 10))
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(200 * power), 1));
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getBodyY(0.5), player.getZ(), 30, 3, 1, 3, 0);
                sound(player, SoundEvents.BLOCK_BEACON_POWER_SELECT);
                return 0;
            }
            case "DRAIN" -> {
                LivingEntity t = target(player, 16);
                if (t == null) return 0;
                line(player, t.getEyePos(), ParticleTypes.SOUL);
                float dmg = 5F * power;
                t.damage(magic(player), dmg);
                player.heal(dmg / 2);
                sound(player, SoundEvents.PARTICLE_SOUL_ESCAPE.value());
                return 1;
            }
            case "SHADOW_WOLVES" -> {
                int n = power >= 1.5F ? 3 : 2;
                for (int i = 0; i < n; i++) {
                    WolfEntity wolf = EntityType.WOLF.create(world);
                    if (wolf == null) continue;
                    wolf.refreshPositionAndAngles(player.getX() + i - 1, player.getY(), player.getZ() + 1, player.getYaw(), 0);
                    wolf.setTamed(true, true);
                    wolf.setOwner(player);
                    wolf.setCustomName(Text.translatable("spell.mimod.shadow_wolf"));
                    wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, 1));
                    wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 0));
                    world.spawnEntity(wolf);
                    SUMMONS.add(new Summon(wolf, world.getTime() + 600));
                    world.spawnParticles(ParticleTypes.SMOKE, wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 20, 0.3, 0.3, 0.3, 0.02);
                }
                sound(player, SoundEvents.ENTITY_WOLF_HOWL);
                return n;
            }
            case "STONE_WALL" -> {
                Direction facing = player.getHorizontalFacing();
                BlockPos base = player.getBlockPos().offset(facing, 3);
                Direction side = facing.rotateYClockwise();
                int width = power >= 1.5F ? 2 : 1;
                for (int w = -width; w <= width; w++)
                    for (int h = 0; h < 3; h++) {
                        BlockPos pos = base.offset(side, w).up(h);
                        if (world.getBlockState(pos).isReplaceable()) {
                            world.setBlockState(pos, Blocks.COBBLESTONE.getDefaultState());
                            WALLS.add(new Wall(world.getRegistryKey(), pos, world.getTime() + 200));
                        }
                    }
                sound(player, SoundEvents.BLOCK_STONE_PLACE);
                return 0;
            }
            case "SPARK" -> {
                LivingEntity t = target(player, 20);
                line(player, t == null ? aim(player, 20) : t.getEyePos(), ParticleTypes.ELECTRIC_SPARK);
                sound(player, SoundEvents.BLOCK_COPPER_BULB_TURN_ON);
                if (t == null) return 0;
                t.damage(magic(player), 3F * power);
                return 1;
            }
            case "FLAME_WAVE" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 8)) {
                    if (e.getPos().subtract(player.getPos()).normalize().dotProduct(look) < 0.5) continue;
                    e.damage(magic(player), 6F * power);
                    e.setOnFireFor(5);
                    hit++;
                }
                for (int i = 1; i <= 8; i++)
                    world.spawnParticles(ParticleTypes.FLAME, player.getX() + look.x * i, player.getEyeY() - 0.3, player.getZ() + look.z * i, 6, 0.3 * i / 2, 0.3, 0.3 * i / 2, 0.01);
                sound(player, SoundEvents.ITEM_FIRECHARGE_USE);
                return hit;
            }
            case "METEOR" -> {
                Vec3d at = aim(player, 32);
                int hit = 0;
                for (LivingEntity e : around(player, at, 5)) {
                    e.damage(magic(player), 14F * power);
                    e.setOnFireFor(6);
                    hit++;
                }
                world.createExplosion(player, at.x, at.y, at.z, 3F, false, World.ExplosionSourceType.NONE);
                world.spawnParticles(ParticleTypes.LAVA, at.x, at.y + 1, at.z, 30, 2, 1, 2, 0.1);
                return hit;
            }
            case "INFERNO" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 12)) {
                    e.damage(magic(player), 12F * power);
                    e.setOnFireFor(10);
                    hit++;
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 300, 0));
                world.spawnParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1, player.getZ(), 300, 7, 1, 7, 0.05);
                sound(player, SoundEvents.ENTITY_BLAZE_AMBIENT);
                return hit;
            }
            case "BLIZZARD" -> {
                Vec3d at = aim(player, 24);
                int hit = 0;
                for (LivingEntity e : around(player, at, 5)) {
                    e.damage(magic(player), 6F * power);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 160, 4), player);
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 160);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 3, at.z, 200, 4, 2, 4, 0.05);
                sound(player, SoundEvents.ENTITY_PLAYER_HURT_FREEZE);
                return hit;
            }
            case "ICE_PRISON" -> {
                LivingEntity t = target(player, 24);
                if (t == null) return 0;
                t.damage(magic(player), 10F * power);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 9), player);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 2), player);
                t.setFrozenTicks(t.getMinFreezeDamageTicks() + 200);
                world.spawnParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getBodyY(0.5), t.getZ(), 60, 0.6, 1, 0.6, 0);
                sound(player, SoundEvents.BLOCK_GLASS_PLACE);
                return 1;
            }
            case "ABSOLUTE_ZERO" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 14)) {
                    e.damage(magic(player), 12F * power);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 9), player);
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 300);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1, player.getZ(), 300, 8, 1, 8, 0.05);
                sound(player, SoundEvents.ENTITY_PLAYER_HURT_FREEZE);
                return hit;
            }
            case "STORM" -> {
                LivingEntity t = target(player, 32);
                Vec3d at = t == null ? aim(player, 32) : t.getPos();
                int hit = 0;
                for (int i = 0; i < 5; i++) hit += bolt(player, i == 0 ? at : at.add(world.random.nextGaussian() * 3, 0, world.random.nextGaussian() * 3), 7F * power);
                return hit;
            }
            case "WRATH_OF_HEAVEN" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 16)) hit += bolt(player, e.getPos(), 12F * power);
                return hit;
            }
            case "PURIFY" -> {
                for (PlayerEntity p : allies(player, 8)) {
                    for (var effect : new ArrayList<>(p.getStatusEffects()))
                        if (effect.getEffectType().value().getCategory() == net.minecraft.entity.effect.StatusEffectCategory.HARMFUL) p.removeStatusEffect(effect.getEffectType());
                    p.extinguish();
                    p.heal(8F * power);
                }
                world.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getBodyY(0.5), player.getZ(), 40, 2, 1, 2, 0.02);
                sound(player, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE);
                return 0;
            }
            case "SANCTUARY" -> {
                for (PlayerEntity p : allies(player, 10)) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 300, 1));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 300, 1));
                }
                int hit = 0;
                for (LivingEntity e : foes(player, 10)) {
                    if (!e.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD)) continue;
                    e.damage(magic(player), 10F * power);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.2, player.getZ(), 120, 5, 0.2, 5, 0);
                sound(player, SoundEvents.BLOCK_BEACON_ACTIVATE);
                return hit;
            }
            case "REBIRTH" -> {
                for (PlayerEntity p : allies(player, 16)) {
                    p.setHealth(p.getMaxHealth());
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 1200, 3));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 2));
                }
                world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getBodyY(0.5), player.getZ(), 150, 2, 1.5, 2, 0.4);
                sound(player, SoundEvents.ITEM_TOTEM_USE);
                return 0;
            }
            case "CURSE" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 8)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 160, 1), player);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 160, 1), player);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.SOUL, player.getX(), player.getBodyY(0.5), player.getZ(), 60, 4, 1, 4, 0.02);
                sound(player, SoundEvents.ENTITY_WITHER_AMBIENT);
                return hit;
            }
            case "SHADOW_STEP" -> {
                LivingEntity t = target(player, 20);
                if (t == null) return 0;
                Vec3d behind = t.getPos().subtract(t.getRotationVector().multiply(1.2));
                world.spawnParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getBodyY(0.5), player.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                player.requestTeleport(behind.x, t.getY(), behind.z);
                t.damage(magic(player), 14F * power);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0), player);
                sound(player, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
                return 1;
            }
            case "ECLIPSE" -> {
                int hit = 0;
                float total = 0;
                for (LivingEntity e : foes(player, 14)) {
                    e.damage(magic(player), 10F * power);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 200, 0), player);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 200, 2), player);
                    total += 10F * power;
                    hit++;
                }
                player.heal(total / 3);
                world.spawnParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 250, 7, 1.5, 7, 0.02);
                sound(player, SoundEvents.ENTITY_WARDEN_SONIC_BOOM);
                return hit;
            }
            case "EARTHQUAKE" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 7)) {
                    if (!e.isOnGround()) continue;
                    e.damage(magic(player), 6F * power);
                    e.addVelocity(0, 0.8, 0);
                    e.velocityModified = true;
                    hit++;
                }
                world.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIRT.getDefaultState()),
                        player.getX(), player.getY(), player.getZ(), 120, 4, 0.1, 4, 0.1);
                sound(player, SoundEvents.ENTITY_RAVAGER_ROAR);
                return hit;
            }
            case "STONE_SKIN" -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 400, 2));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 400, 2));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 400, 0));
                sound(player, SoundEvents.BLOCK_DEEPSLATE_PLACE);
                return 0;
            }
            case "CATACLYSM" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 12)) {
                    e.damage(magic(player), 16F * power);
                    e.addVelocity(0, 1.2, 0);
                    e.velocityModified = true;
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 2), player);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY(), player.getZ(), 4, 5, 0.5, 5, 0);
                sound(player, SoundEvents.ENTITY_GENERIC_EXPLODE.value());
                return hit;
            }
            default -> {
                return generated(player, spell, power);
            }
            case "PUSH" -> {
                int hit = 0;
                for (LivingEntity e : foes(player, 7)) {
                    Vec3d to = e.getPos().subtract(player.getPos()).normalize();
                    if (to.dotProduct(look) < 0.3) continue;
                    e.damage(magic(player), 3F * power);
                    e.takeKnockback(1.5 * power, -to.x, -to.z);
                    hit++;
                }
                world.spawnParticles(ParticleTypes.EXPLOSION, player.getX() + look.x * 2, player.getEyeY(), player.getZ() + look.z * 2, 3, 0.5, 0.5, 0.5, 0);
                sound(player, SoundEvents.ENTITY_GENERIC_EXPLODE.value());
                return hit;
            }
        }
    }

    // ---- hechizos generados (plantilla × escuela) ----
    private static final float[] BASE_DAMAGE = {4, 6, 9, 13, 18};

    /** Lanza un hechizo de plantilla; devuelve a cuántas criaturas alcanzó. */
    public static int generated(ServerPlayerEntity player, Spell spell, float power) {
        Template t = spell.template;
        if (t == null) return 0;
        ServerWorld world = player.getServerWorld();
        Vec3d look = player.getRotationVector();
        int tier = spell.tier.ordinal();
        float dmg = BASE_DAMAGE[tier] * t.mult() * power;
        ParticleEffect particle = particle(spell.school);
        int hit = 0;
        switch (t.mechanic()) {
            case BOLT -> {
                LivingEntity e = target(player, t.range());
                line(player, e == null ? aim(player, t.range()) : e.getEyePos(), particle);
                if (e != null) { hit(player, e, dmg, spell); hit = 1; }
            }
            case NOVA -> {
                for (LivingEntity e : foes(player, t.radius())) { hit(player, e, dmg, spell); hit++; }
                world.spawnParticles(particle, player.getX(), player.getBodyY(0.5), player.getZ(), (int) (20 * t.radius()), t.radius() / 2, 0.5, t.radius() / 2, 0.05);
            }
            case BLAST -> {
                Vec3d at = aim(player, t.range());
                for (LivingEntity e : around(player, at, t.radius())) { hit(player, e, dmg, spell); hit++; }
                world.spawnParticles(particle, at.x, at.y + 0.5, at.z, (int) (20 * t.radius()), t.radius() / 2, 0.5, t.radius() / 2, 0.05);
                world.spawnParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
            }
            case CONE -> {
                for (LivingEntity e : foes(player, t.range())) {
                    if (e.getPos().subtract(player.getPos()).normalize().dotProduct(look) < 0.5) continue;
                    hit(player, e, dmg, spell);
                    hit++;
                }
                for (int i = 1; i <= t.range(); i++)
                    world.spawnParticles(particle, player.getX() + look.x * i, player.getEyeY() - 0.3, player.getZ() + look.z * i, 4, 0.2 * i, 0.3, 0.2 * i, 0.01);
            }
            case BEAM -> {
                Vec3d from = player.getEyePos(), end = from.add(look.multiply(t.range()));
                HitResult block = player.raycast(t.range(), 0, false);
                if (block.getType() != HitResult.Type.MISS) end = block.getPos();
                Vec3d to = end;
                for (LivingEntity e : player.getWorld().getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(from, to).expand(1.5),
                        e -> foe(player, e) && distanceToSegment(e.getBoundingBox().getCenter(), from, to) < 1.5)) {
                    hit(player, e, dmg, spell);
                    hit++;
                }
                line(player, to, particle);
            }
            case STRIKES -> {
                LivingEntity e = target(player, t.range());
                Vec3d at = e == null ? aim(player, t.range()) : e.getPos();
                for (int i = 0; i < t.count(); i++) {
                    Vec3d p = i == 0 ? at : at.add(world.random.nextGaussian() * t.radius() / 2, 0, world.random.nextGaussian() * t.radius() / 2);
                    if (spell.school == School.LIGHTNING) {
                        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                        if (bolt != null) {
                            bolt.refreshPositionAfterTeleport(p);
                            bolt.setCosmetic(true);
                            world.spawnEntity(bolt);
                        }
                    }
                    world.spawnParticles(particle, p.x, p.y + 0.5, p.z, 30, 0.8, 0.8, 0.8, 0.05);
                    for (LivingEntity f : around(player, p, 2)) { hit(player, f, dmg, spell); hit++; }
                }
            }
            case DASH -> {
                Vec3d dir = new Vec3d(look.x, 0, look.z).normalize();
                for (LivingEntity e : player.getWorld().getEntitiesByClass(LivingEntity.class,
                        player.getBoundingBox().stretch(dir.multiply(t.range())).expand(1), e -> foe(player, e))) {
                    hit(player, e, dmg, spell);
                    hit++;
                }
                player.setVelocity(dir.x * 0.25 * t.range(), 0.2, dir.z * 0.25 * t.range());
                player.velocityModified = true;
                player.fallDistance = 0;
                world.spawnParticles(particle, player.getX(), player.getY() + 0.3, player.getZ(), 30, 0.5, 0.3, 0.5, 0.05);
            }
            case BUFF -> buff(player, spell);
            case ALLY_BUFF -> {
                for (PlayerEntity p : allies(player, 10)) {
                    buff(p, spell);
                    if (spell.tier == Tier.DIVINE) p.setHealth(p.getMaxHealth());
                }
            }
            case HEAL -> {
                player.heal((spell.school == School.LIFE ? 8F : 4F) * (tier + 1) * power);
                world.spawnParticles(particle, player.getX(), player.getBodyY(0.6), player.getZ(), 20, 0.6, 0.6, 0.6, 0.02);
            }
        }
        sound(player, sound(spell.school));
        return hit;
    }

    /** Golpe de un hechizo generado con el efecto de su escuela. */
    private static void hit(ServerPlayerEntity player, LivingEntity e, float dmg, Spell spell) {
        int tier = spell.tier.ordinal();
        switch (spell.school) {
            case LIGHTNING -> dmg *= 1.2F;
            case LIFE -> {
                dmg *= e.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD) ? 2F : 0.8F;
                player.heal(dmg * 0.25F);
            }
            default -> {}
        }
        e.damage(magic(player), dmg);
        switch (spell.school) {
            case FIRE -> e.setOnFireFor(2 + tier);
            case ICE -> {
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60 + 20 * tier, Math.min(4, 1 + tier)), player);
                e.setFrozenTicks(e.getMinFreezeDamageTicks() + 60 + 20 * tier);
            }
            case LIGHTNING -> e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 60, 0), player);
            case SHADOW -> e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60 + 20 * tier, tier >= 3 ? 1 : 0), player);
            case EARTH -> {
                e.addVelocity(0, 0.3 + 0.1 * tier, 0);
                e.velocityModified = true;
            }
            case LIFE -> {}
        }
    }

    /** Mejoras de un hechizo generado según la escuela. */
    private static void buff(PlayerEntity p, Spell spell) {
        int tier = spell.tier.ordinal(), duration = 200 + 100 * tier, amp = tier >= 4 ? 2 : tier >= 3 ? 1 : 0;
        var effects = switch (spell.school) {
            case FIRE -> List.of(StatusEffects.FIRE_RESISTANCE, StatusEffects.STRENGTH);
            case ICE -> List.of(StatusEffects.RESISTANCE, StatusEffects.SLOW_FALLING);
            case LIGHTNING -> List.of(StatusEffects.SPEED, StatusEffects.HASTE);
            case LIFE -> List.of(StatusEffects.REGENERATION, StatusEffects.ABSORPTION);
            case SHADOW -> List.of(StatusEffects.INVISIBILITY, StatusEffects.STRENGTH);
            case EARTH -> List.of(StatusEffects.RESISTANCE, StatusEffects.ABSORPTION);
        };
        for (var effect : effects) p.addStatusEffect(new StatusEffectInstance(effect, duration, amp));
        if (p.getWorld() instanceof ServerWorld world)
            world.spawnParticles(particle(spell.school), p.getX(), p.getBodyY(0.5), p.getZ(), 25, 0.5, 0.8, 0.5, 0.02);
    }

    private static ParticleEffect particle(School school) {
        return switch (school) {
            case FIRE -> ParticleTypes.FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case LIFE -> ParticleTypes.HAPPY_VILLAGER;
            case SHADOW -> ParticleTypes.SOUL;
            case EARTH -> ParticleTypes.POOF;
        };
    }

    private static SoundEvent sound(School school) {
        return switch (school) {
            case FIRE -> SoundEvents.ITEM_FIRECHARGE_USE;
            case ICE -> SoundEvents.BLOCK_GLASS_BREAK;
            case LIGHTNING -> SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT;
            case LIFE -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            case SHADOW -> SoundEvents.PARTICLE_SOUL_ESCAPE.value();
            case EARTH -> SoundEvents.BLOCK_STONE_BREAK;
        };
    }

    private static double distanceToSegment(Vec3d p, Vec3d a, Vec3d b) {
        Vec3d ab = b.subtract(a);
        double len = ab.lengthSquared();
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, p.subtract(a).dotProduct(ab) / len));
        return p.distanceTo(a.add(ab.multiply(t)));
    }

    // ---- ayudas ----
    private static net.minecraft.entity.damage.DamageSource magic(PlayerEntity player) {
        return player.getDamageSources().indirectMagic(player, player);
    }

    private static boolean foe(PlayerEntity player, Entity e) {
        return e instanceof LivingEntity l && l != player && l.isAlive() && !(e instanceof PlayerEntity)
                && !(e instanceof TameableEntity tame && tame.isTamed());
    }

    private static List<LivingEntity> foes(PlayerEntity player, double r) {
        return player.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(r), e -> foe(player, e));
    }

    private static List<PlayerEntity> allies(PlayerEntity player, double r) {
        return player.getWorld().getEntitiesByClass(PlayerEntity.class, player.getBoundingBox().expand(r), p -> p.isAlive());
    }

    private static List<LivingEntity> around(PlayerEntity player, Vec3d at, double r) {
        return player.getWorld().getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(at, at).expand(r), e -> foe(player, e));
    }

    /** Rayo (sin quemar nada) en {@code at} que hiere a los enemigos a 2 bloques. */
    private static int bolt(ServerPlayerEntity player, Vec3d at, float damage) {
        ServerWorld world = player.getServerWorld();
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt == null) return 0;
        bolt.refreshPositionAfterTeleport(at);
        bolt.setChanneler(player);
        bolt.setCosmetic(true);
        world.spawnEntity(bolt);
        int hit = 0;
        for (LivingEntity e : around(player, at, 2)) {
            e.damage(magic(player), damage);
            hit++;
        }
        return hit;
    }

    private static Vec3d aim(PlayerEntity player, double range) {
        return player.raycast(range, 0, false).getPos();
    }

    private static LivingEntity target(PlayerEntity player, double range) {
        Vec3d from = player.getEyePos(), look = player.getRotationVector();
        HitResult block = player.raycast(range, 0, false);
        Vec3d end = block.getType() == HitResult.Type.MISS ? from.add(look.multiply(range)) : block.getPos();
        EntityHitResult hit = ProjectileUtil.raycast(player, from, end, player.getBoundingBox().stretch(look.multiply(range)).expand(1),
                e -> foe(player, e), from.squaredDistanceTo(end));
        return hit != null && hit.getEntity() instanceof LivingEntity l ? l : null;
    }

    private static void fireball(PlayerEntity player, Vec3d from, Vec3d velocity) {
        SmallFireballEntity ball = new SmallFireballEntity(player.getWorld(), player, velocity);
        ball.setPosition(from.x, from.y, from.z);
        player.getWorld().spawnEntity(ball);
    }

    private static void line(ServerPlayerEntity player, Vec3d to, ParticleEffect particle) {
        line(player, player.getEyePos().subtract(0, 0.2, 0), to, particle);
    }

    private static void line(ServerPlayerEntity player, Vec3d from, Vec3d to, ParticleEffect particle) {
        for (int i = 0; i <= 20; i++) {
            Vec3d p = from.add(to.subtract(from).multiply(i / 20.0));
            player.getServerWorld().spawnParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    private static void sound(PlayerEntity player, SoundEvent sound) {
        player.getWorld().playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 1F, 1F);
    }

    // ---- cosas temporales: muros de piedra y lobos de sombra ----
    private record Wall(RegistryKey<World> world, BlockPos pos, long until) {}
    private record Summon(Entity entity, long until) {}
    private static final List<Wall> WALLS = new ArrayList<>();
    private static final List<Summon> SUMMONS = new ArrayList<>();

    private static void tickTemporary(net.minecraft.server.MinecraftServer server) {
        for (Iterator<Wall> it = WALLS.iterator(); it.hasNext(); ) {
            Wall w = it.next();
            ServerWorld world = server.getWorld(w.world());
            if (world == null) { it.remove(); continue; }
            if (world.getTime() < w.until()) continue;
            if (world.getBlockState(w.pos()).isOf(Blocks.COBBLESTONE)) world.removeBlock(w.pos(), false);
            it.remove();
        }
        for (Iterator<Summon> it = SUMMONS.iterator(); it.hasNext(); ) {
            Summon s = it.next();
            if (s.entity().isRemoved()) { it.remove(); continue; }
            if (s.entity().getWorld().getTime() < s.until()) {
                if (s.entity() instanceof WolfEntity wolf && wolf.getTarget() == null && wolf.age % 20 == 0)
                    wolf.getWorld().getEntitiesByClass(HostileEntity.class, wolf.getBoundingBox().expand(12), LivingEntity::isAlive)
                            .stream().findFirst().ifPresent(wolf::setTarget);
                continue;
            }
            s.entity().discard();
            it.remove();
        }
    }

    // ---- red ----
    public record CyclePayload() implements CustomPayload {
        public static final Id<CyclePayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "cycle_spell"));
        public static final PacketCodec<RegistryByteBuf, CyclePayload> CODEC = PacketCodec.unit(new CyclePayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Cliente → servidor: poner ({@code on}) o quitar un hechizo del grimorio. */
    public record EquipPayload(int spell, boolean on) implements CustomPayload {
        public static final Id<EquipPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "equip_spell"));
        public static final PacketCodec<RegistryByteBuf, EquipPayload> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, EquipPayload::spell,
                PacketCodecs.BOOL, EquipPayload::on, EquipPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Servidor → cliente: maná, maná máximo y hechizo elegido (-1 = ninguno). */
    public record SyncPayload(int mana, int max, int spell, List<Integer> known, List<Integer> equipped) implements CustomPayload {
        public static final Id<SyncPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "mana_sync"));
        public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, SyncPayload::mana,
                PacketCodecs.VAR_INT, SyncPayload::max, PacketCodecs.VAR_INT, SyncPayload::spell,
                PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), SyncPayload::known,
                PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), SyncPayload::equipped, SyncPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null || !ServerPlayNetworking.canSend(player, SyncPayload.ID)) return;
        Spell s = selected(player);
        ServerPlayNetworking.send(player, new SyncPayload(mana(player), maxMana(player), s == null ? -1 : s.ordinal(),
                known(player).stream().map(Spell::ordinal).toList(), equipped(player).stream().map(Spell::ordinal).toList()));
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(CyclePayload.ID, CyclePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CyclePayload.ID, (payload, context) -> cycle(context.player()));
        PayloadTypeRegistry.playC2S().register(EquipPayload.ID, EquipPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EquipPayload.ID, (payload, context) -> {
            Spell[] all = Spell.values();
            if (payload.spell() >= 0 && payload.spell() < all.length) equip(context.player(), all[payload.spell()], payload.on());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickTemporary(server);
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                int regen = Classes.get(player) == Classes.PlayerClass.MAGE ? 3 : 2;
                if (mana(player) < maxMana(player)) setMana(player, mana(player) + regen);
                sync(player);
            }
        });
    }
}
