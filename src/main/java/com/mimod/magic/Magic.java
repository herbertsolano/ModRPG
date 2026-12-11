package com.mimod.magic;

import com.mimod.DragonRealmMod;
import com.mimod.item.ArmorSets;
import com.mimod.item.ModItems;
import com.mimod.rpg.Classes;
import com.mimod.rpg.Skills;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.EnumMap;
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

    public enum Spell {
        FIREBALL(School.FIRE, 10, 15), FIRE_RAIN(School.FIRE, 30, 80),
        FROST_BOLT(School.ICE, 12, 20), FROST_NOVA(School.ICE, 25, 60),
        LIGHTNING(School.LIGHTNING, 25, 50), CHAIN_LIGHTNING(School.LIGHTNING, 30, 60),
        HEAL(School.LIFE, 20, 40), REGENERATION(School.LIFE, 30, 200),
        DRAIN(School.SHADOW, 15, 30), SHADOW_WOLVES(School.SHADOW, 40, 400),
        STONE_WALL(School.EARTH, 20, 100), PUSH(School.EARTH, 15, 40);

        public final School school;
        public final int cost, cooldown;

        Spell(School school, int cost, int cooldown) {
            this.school = school;
            this.cost = cost;
            this.cooldown = cooldown;
        }

        public String key() {
            return name().toLowerCase();
        }

        public Text title() {
            return Text.translatable("spell.mimod." + key());
        }
    }

    public static final AttachmentType<Integer> MANA = AttachmentRegistry.<Integer>builder().persistent(Codec.INT).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "mana"));
    public static final AttachmentType<List<String>> KNOWN = AttachmentRegistry.<List<String>>builder().persistent(Codec.STRING.listOf())
            .copyOnDeath().buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "known_spells"));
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
            tooltip.add(Text.translatable("spell.mimod.cost", spell.cost).formatted(Formatting.AQUA));
        }
    }

    public static final StaffItem WOODEN_STAFF = staff("wooden_staff", 1.0F, 1.0F, Rarity.COMMON);
    public static final StaffItem CRYSTAL_STAFF = staff("crystal_staff", 1.3F, 0.9F, Rarity.UNCOMMON);
    public static final StaffItem ABYSS_STAFF = staff("abyss_staff", 1.6F, 0.8F, Rarity.RARE);
    public static final StaffItem DRAGON_STAFF = staff("dragon_staff", 2.0F, 0.7F, Rarity.EPIC);
    public static final Map<Spell, Item> BOOKS = new EnumMap<>(Spell.class);

    static {
        for (Spell s : Spell.values())
            BOOKS.put(s, ModItems.register("spell_book_" + s.key(), new SpellBookItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON), s)));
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
        List<Spell> out = new ArrayList<>();
        for (String s : player.getAttachedOrElse(KNOWN, List.of())) {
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
        if (selected(player) == null) player.setAttached(SELECTED, spell.name());
        player.sendMessage(Text.translatable("spell.mimod.learned", spell.title()).formatted(Formatting.LIGHT_PURPLE), false);
        sound(player, SoundEvents.ENTITY_PLAYER_LEVELUP);
        sync(player);
        return true;
    }

    public static Spell selected(PlayerEntity player) {
        String s = player.getAttached(SELECTED);
        if (s == null) return null;
        try {
            Spell spell = Spell.valueOf(s);
            return known(player).contains(spell) ? spell : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Pasa al siguiente hechizo aprendido (tecla B). */
    public static Spell cycle(ServerPlayerEntity player) {
        List<Spell> known = known(player);
        if (known.isEmpty()) {
            player.sendMessage(Text.translatable("spell.mimod.none").formatted(Formatting.GRAY), true);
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
        switch (spell) {
            case FIREBALL -> {
                fireball(player, player.getEyePos().add(look), look.multiply(1.5));
                sound(player, SoundEvents.ENTITY_BLAZE_SHOOT);
                return 0;
            }
            case FIRE_RAIN -> {
                Vec3d at = aim(player, 24);
                for (int i = 0; i < 4 + Math.round(power * 3); i++) {
                    Vec3d from = at.add(world.random.nextGaussian() * 2.5, 12 + i, world.random.nextGaussian() * 2.5);
                    fireball(player, from, new Vec3d(0, -1.2, 0));
                }
                sound(player, SoundEvents.ITEM_FIRECHARGE_USE);
                return 0;
            }
            case FROST_BOLT -> {
                LivingEntity t = target(player, 24);
                line(player, t == null ? aim(player, 24) : t.getEyePos(), ParticleTypes.SNOWFLAKE);
                sound(player, SoundEvents.BLOCK_GLASS_BREAK);
                if (t == null) return 0;
                t.damage(magic(player), 5F * power);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3), player);
                t.setFrozenTicks(t.getMinFreezeDamageTicks() + 100);
                return 1;
            }
            case FROST_NOVA -> {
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
            case LIGHTNING -> {
                LivingEntity t = target(player, 32);
                Vec3d at = t == null ? aim(player, 32) : t.getPos();
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                if (bolt == null) return 0;
                bolt.refreshPositionAfterTeleport(at);
                bolt.setChanneler(player);
                bolt.setCosmetic(true);
                world.spawnEntity(bolt);
                int hit = 0;
                for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(BlockPos.ofFloored(at)).expand(2), e -> foe(player, e))) {
                    e.damage(magic(player), 8F * power);
                    hit++;
                }
                return hit;
            }
            case CHAIN_LIGHTNING -> {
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
            case HEAL -> {
                for (PlayerEntity p : allies(player, 8)) p.heal(6F * power);
                world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.8), player.getZ(), 10, 2, 0.5, 2, 0);
                sound(player, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME);
                return 0;
            }
            case REGENERATION -> {
                for (PlayerEntity p : allies(player, 10))
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(200 * power), 1));
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getBodyY(0.5), player.getZ(), 30, 3, 1, 3, 0);
                sound(player, SoundEvents.BLOCK_BEACON_POWER_SELECT);
                return 0;
            }
            case DRAIN -> {
                LivingEntity t = target(player, 16);
                if (t == null) return 0;
                line(player, t.getEyePos(), ParticleTypes.SOUL);
                float dmg = 5F * power;
                t.damage(magic(player), dmg);
                player.heal(dmg / 2);
                sound(player, SoundEvents.PARTICLE_SOUL_ESCAPE.value());
                return 1;
            }
            case SHADOW_WOLVES -> {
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
            case STONE_WALL -> {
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
            case PUSH -> {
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
        return 0;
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

    /** Servidor → cliente: maná, maná máximo y hechizo elegido (-1 = ninguno). */
    public record SyncPayload(int mana, int max, int spell) implements CustomPayload {
        public static final Id<SyncPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "mana_sync"));
        public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, SyncPayload::mana,
                PacketCodecs.VAR_INT, SyncPayload::max, PacketCodecs.VAR_INT, SyncPayload::spell, SyncPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null || !ServerPlayNetworking.canSend(player, SyncPayload.ID)) return;
        Spell s = selected(player);
        ServerPlayNetworking.send(player, new SyncPayload(mana(player), maxMana(player), s == null ? -1 : s.ordinal()));
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(CyclePayload.ID, CyclePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CyclePayload.ID, (payload, context) -> cycle(context.player()));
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
