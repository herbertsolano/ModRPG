package com.mimod.entity;

import com.mimod.DragonRealmMod;
import com.mimod.storage.BigChests.BigChestHandler;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.RideableInventory;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.VehicleInventory;
import net.minecraft.fluid.FluidState;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Barcos grandes y aeronaves con bodega. W/S avanza y A/D gira; las aeronaves suben o bajan mirando arriba o abajo
 * y queman carbón de su bodega. Agachado + clic derecho (o el inventario a bordo) abre la carga.
 */
public final class Vessels {
    private Vessels() {}

    public enum Kind {
        SLOOP(false, 9, 6, 4, 0.5, 3F, 2.2F, 1.2F, 0.95), GALLEON(false, 15, 6, 8, 0.42, 1.8F, 3.6F, 1.8F, 1.45),
        AIRSHIP(true, 9, 6, 4, 0.45, 2.5F, 2.0F, 1.4F, 0.75), GYROCOPTER(true, 9, 1, 2, 0.8, 4.5F, 1.4F, 1.4F, 0.65);

        public final boolean flies;
        public final int cols, rows, seats;
        /** Velocidad punta en bloques por tick, y grados de giro por tick. */
        public final double speed;
        final float turn, width, height;
        /** Altura del asiento sobre la quilla. */
        final double seat;

        Kind(boolean flies, int cols, int rows, int seats, double speed, float turn, float width, float height, double seat) {
            this.flies = flies;
            this.cols = cols;
            this.rows = rows;
            this.seats = seats;
            this.speed = speed;
            this.turn = turn;
            this.width = width;
            this.height = height;
            this.seat = seat;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Sitio de cada pasajero respecto al centro (x = derecha, z = proa): el piloto atrás y los demás en dos filas delante. */
        Vec3d seat(int index) {
            if (index == 0) return new Vec3d(0, seat, this == GYROCOPTER ? 0.1 : -width * 0.33);
            if (this == GYROCOPTER) return new Vec3d(0, seat, -0.85);
            return new Vec3d((index % 2 == 0 ? 1 : -1) * width * 0.2, seat, width * 0.15 + (index - 1) / 2 * 0.9);
        }
    }

    /** Calado: lo que se hunde la quilla. */
    private static final double DRAFT = 0.5;

    public static class Vessel extends Entity implements VehicleInventory, RideableInventory, ExtendedScreenHandlerFactory<Integer> {
        private static final TrackedData<Boolean> BURNING = DataTracker.registerData(Vessel.class, TrackedDataHandlerRegistry.BOOLEAN);
        /** Daño acumulado: se cura solo, y al pasar de {@link #TOUGHNESS} la nave se rompe. */
        private static final TrackedData<Float> DAMAGE = DataTracker.registerData(Vessel.class, TrackedDataHandlerRegistry.FLOAT);
        private static final float TOUGHNESS = 40;

        private DefaultedList<ItemStack> cargo;
        private RegistryKey<LootTable> lootTable;
        private long lootSeed;
        private int fuel;
        private float spin;
        private int lerpSteps;
        private double lerpX, lerpY, lerpZ, lerpYaw, lerpPitch;

        public Vessel(EntityType<? extends Vessel> type, World world) {
            super(type, world);
            intersectionChecked = true;
            cargo = DefaultedList.ofSize(size(), ItemStack.EMPTY);
            setNoGravity(kind().flies); // sin esto el servidor expulsa al piloto por «volar»
        }

        public Kind kind() {
            for (Kind kind : Kind.values()) if (TYPES.get(kind) == getType()) return kind;
            return Kind.SLOOP;
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            builder.add(BURNING, false);
            builder.add(DAMAGE, 0F);
        }

        public boolean burning() {
            return dataTracker.get(BURNING);
        }

        // ------------------------------------------------------------ movimiento
        @Override
        public void tick() {
            super.tick();
            if (!getWorld().isClient && wobble() > 0) dataTracker.set(DAMAGE, wobble() - 1);
            LivingEntity pilot = getControllingPassenger();
            if (isLogicalSideForUpdatingMovement()) {
                lerpSteps = 0;
                updateTrackedPosition(getX(), getY(), getZ());
                if (pilot == null) drive(0, 0, 0, false);
                else drive(pilot.forwardSpeed, pilot.sidewaysSpeed, pilot.getPitch(), true);
            } else {
                spin = 0;
                setVelocity(Vec3d.ZERO);
                if (lerpSteps > 0) lerpPosAndRotation(lerpSteps--, lerpX, lerpY, lerpZ, lerpYaw, lerpPitch);
            }
            onLanding();
            if (!getWorld().isClient && kind().flies && pilot != null) burn(pilot.forwardSpeed != 0);
            if (getWorld().isClient && kind().flies && pilot != null && burning() && age % 4 == 0) {
                Vec3d back = getPos().add(Vec3d.fromPolar(0, getYaw()).multiply(-1.2));
                getWorld().addParticle(ParticleTypes.SMOKE, back.x, back.y + 0.8, back.z, 0, 0.03, 0);
            }
        }

        /** Un tick de timón: {@code forward}/{@code side} como el jugador (izquierda positiva) y {@code pitch} de su mirada. */
        public void drive(float forward, float side, float pitch, boolean piloted) {
            Kind kind = kind();
            Vec3d v = getVelocity();
            double depth = kind.flies ? 0 : depth();
            boolean powered = kind.flies ? piloted && burning() : depth > 0.05;
            spin = spin * 0.8F - (powered ? side * kind.turn * 0.2F : 0);
            setYaw(getYaw() + spin);
            double drag = powered ? 0.92 : kind.flies && !isOnGround() ? 0.95 : 0.6;
            // Con lluvia hay viento: las velas empujan un 20 % más
            double push = powered ? forward * (forward < 0 ? 0.4 : 1) * kind.speed * (1 - drag) * (!kind.flies && getWorld().isRaining() ? 1.2 : 1) : 0;
            Vec3d bow = Vec3d.fromPolar(0, getYaw());
            double y;
            if (kind.flies) {
                double climb = !powered ? -0.12 : forward > 0 && Math.abs(pitch) > 12 ? -MathHelper.sin(pitch * MathHelper.RADIANS_PER_DEGREE) * kind.speed * 0.7 : 0;
                y = v.y + (climb - v.y) * 0.15;
            } else y = depth > 0 ? (v.y + MathHelper.clamp((depth - DRAFT) * 0.08, -0.04, 0.06)) * 0.8 : v.y - 0.04;
            setVelocity(v.x * drag + bow.x * push, y, v.z * drag + bow.z * push);
            move(MovementType.SELF, getVelocity());
        }

        /** Cuánto queda la quilla por debajo de la superficie del agua (0 = fuera). */
        private double depth() {
            double r = getWidth() * 0.4, best = 0;
            for (double[] o : new double[][] {{0, 0}, {r, r}, {r, -r}, {-r, r}, {-r, -r}}) {
                for (int y = MathHelper.floor(getY() + 2); y >= MathHelper.floor(getY()); y--) {
                    BlockPos pos = BlockPos.ofFloored(getX() + o[0], y, getZ() + o[1]);
                    FluidState fluid = getWorld().getFluidState(pos);
                    if (!fluid.isIn(FluidTags.WATER)) continue;
                    best = Math.max(best, y + fluid.getHeight(getWorld(), pos) - getY());
                    break;
                }
            }
            return best;
        }

        /** Gasta combustible si el motor empuja; al acabarse coge más de la bodega. */
        public void burn(boolean throttle) {
            if (throttle && fuel > 0) fuel--;
            if (fuel <= 0) {
                for (int i = 0; i < size() && fuel <= 0; i++) {
                    ItemStack stack = cargo.get(i);
                    if (!isFuel(stack)) continue;
                    fuel = AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(stack.getItem(), 0);
                    if (stack.isOf(Items.LAVA_BUCKET)) cargo.set(i, new ItemStack(Items.BUCKET));
                    else stack.decrement(1);
                }
                if (fuel <= 0 && getControllingPassenger() instanceof PlayerEntity player && age % 40 == 0)
                    player.sendMessage(Text.translatable("vessel.mimod.no_fuel").formatted(Formatting.RED), true);
            }
            dataTracker.set(BURNING, fuel > 0);
        }

        @Override
        public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps) {
            lerpX = x;
            lerpY = y;
            lerpZ = z;
            lerpYaw = yaw;
            lerpPitch = pitch;
            lerpSteps = 10;
        }

        @Override public double getLerpTargetX() { return lerpSteps > 0 ? lerpX : getX(); }
        @Override public double getLerpTargetY() { return lerpSteps > 0 ? lerpY : getY(); }
        @Override public double getLerpTargetZ() { return lerpSteps > 0 ? lerpZ : getZ(); }
        @Override public float getLerpTargetYaw() { return lerpSteps > 0 ? (float) lerpYaw : getYaw(); }
        @Override public float getLerpTargetPitch() { return lerpSteps > 0 ? (float) lerpPitch : getPitch(); }

        @Override
        public boolean isPushedByFluids() {
            return false;
        }

        @Override
        public boolean canHit() {
            return !isRemoved();
        }

        @Override
        public boolean isCollidable() {
            return true;
        }

        @Override
        public boolean collidesWith(Entity other) {
            return BoatEntity.canCollide(this, other);
        }

        /** El dibujo es mucho más grande que la caja de golpes. */
        @Override
        public Box getVisibilityBoundingBox() {
            return getBoundingBox().expand(5, 7, 5);
        }

        // ------------------------------------------------------------ pasajeros
        /** Lleva el timón el primer jugador, aunque un animal subiera antes. */
        @Override
        public LivingEntity getControllingPassenger() {
            for (Entity e : getPassengerList()) if (e instanceof PlayerEntity player) return player;
            return null;
        }

        @Override
        protected boolean canAddPassenger(Entity passenger) {
            return getPassengerList().size() < kind().seats;
        }

        @Override
        protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scale) {
            int index = 0;
            Entity pilot = getControllingPassenger();
            if (passenger != pilot) {
                index = 1;
                for (Entity e : getPassengerList()) {
                    if (e == passenger) break;
                    if (e != pilot) index++;
                }
            }
            return kind().seat(index).multiply(-1, 1, 1).rotateY(-getYaw() * MathHelper.RADIANS_PER_DEGREE);
        }

        @Override
        protected void updatePassengerPosition(Entity passenger, PositionUpdater updater) {
            super.updatePassengerPosition(passenger, updater);
            passenger.setYaw(passenger.getYaw() + spin);
            passenger.setHeadYaw(passenger.getHeadYaw() + spin);
        }

        /** Con rienda: suben los animales que llevas atados, o bajan los que ya iban a bordo. */
        private boolean herd(PlayerEntity player) {
            var led = getWorld().getEntitiesByClass(MobEntity.class, getBoundingBox().expand(8), m -> m.getLeashHolder() == player);
            if (led.isEmpty()) {
                var aboard = getPassengerList().stream().filter(e -> e instanceof MobEntity).toList();
                aboard.forEach(Entity::stopRiding);
                return !aboard.isEmpty();
            }
            boolean any = false;
            for (MobEntity mob : led) {
                if (!mob.startRiding(this)) continue;
                mob.detachLeash(true, !player.isCreative());
                any = true;
            }
            return any;
        }

        @Override
        public ActionResult interact(PlayerEntity player, Hand hand) {
            boolean client = getWorld().isClient;
            if (player.shouldCancelInteraction()) return open(player);
            boolean leading = player.getStackInHand(hand).isOf(Items.LEAD)
                    || !getWorld().getEntitiesByClass(MobEntity.class, getBoundingBox().expand(8), m -> m.getLeashHolder() == player).isEmpty();
            if (leading) {
                if (!client) herd(player);
                return ActionResult.success(client);
            }
            if (!canAddPassenger(player)) return ActionResult.PASS;
            if (client) return ActionResult.SUCCESS;
            return player.startRiding(this) ? ActionResult.CONSUME : ActionResult.PASS;
        }

        // ------------------------------------------------------------ rotura
        public float wobble() {
            return dataTracker.get(DAMAGE);
        }

        @Override
        public ItemStack getPickBlockStack() {
            return new ItemStack(ITEMS.get(kind()));
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (getWorld().isClient || isRemoved()) return true;
            if (isInvulnerableTo(source)) return false;
            boolean creative = source.getAttacker() instanceof PlayerEntity player && player.getAbilities().creativeMode;
            dataTracker.set(DAMAGE, wobble() + amount * 10);
            if (!creative && wobble() <= TOUGHNESS) return true;
            if (!creative && getWorld().getGameRules().getBoolean(GameRules.DO_ENTITY_DROPS)) dropStack(getPickBlockStack());
            kill();
            return true;
        }

        @Override
        public void remove(RemovalReason reason) {
            if (!getWorld().isClient && reason.shouldDestroy()) ItemScatterer.spawn(getWorld(), this, this);
            super.remove(reason);
        }

        // ------------------------------------------------------------ bodega
        @Override
        public int size() {
            return kind().cols * kind().rows;
        }

        @Override
        public Integer getScreenOpeningData(ServerPlayerEntity player) {
            return kind().cols * 100 + kind().rows;
        }

        @Override
        public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
            return new BigChestHandler(syncId, inventory, this, kind().cols, kind().rows);
        }

        @Override
        public void openInventory(PlayerEntity player) {
            player.openHandledScreen(this);
        }

        @Override public ItemStack getStack(int slot) { return getInventoryStack(slot); }
        @Override public ItemStack removeStack(int slot, int amount) { return removeInventoryStack(slot, amount); }
        @Override public ItemStack removeStack(int slot) { return removeInventoryStack(slot); }
        @Override public void setStack(int slot, ItemStack stack) { setInventoryStack(slot, stack); }
        @Override public StackReference getStackReference(int slot) { return getInventoryStackReference(slot); }
        @Override public void markDirty() {}
        @Override public boolean canPlayerUse(PlayerEntity player) { return canPlayerAccess(player); }
        @Override public void clear() { clearInventory(); }
        @Override public DefaultedList<ItemStack> getInventory() { return cargo; }
        @Override public void resetInventory() { cargo = DefaultedList.ofSize(size(), ItemStack.EMPTY); }
        @Override public RegistryKey<LootTable> getLootTable() { return lootTable; }
        @Override public void setLootTable(RegistryKey<LootTable> table) { lootTable = table; }
        @Override public long getLootTableSeed() { return lootSeed; }
        @Override public void setLootTableSeed(long seed) { lootSeed = seed; }

        @Override
        protected void writeCustomDataToNbt(NbtCompound nbt) {
            writeInventoryToNbt(nbt, getRegistryManager());
            nbt.putInt("Fuel", fuel);
        }

        @Override
        protected void readCustomDataFromNbt(NbtCompound nbt) {
            readInventoryFromNbt(nbt, getRegistryManager());
            fuel = nbt.getInt("Fuel");
            setNoGravity(kind().flies);
            dataTracker.set(BURNING, fuel > 0);
        }
    }

    /** Solo combustibles de verdad: así no quema la madera que lleves de carga. */
    public static boolean isFuel(ItemStack stack) {
        return stack.isIn(ItemTags.COALS) || stack.isOf(Items.COAL_BLOCK) || stack.isOf(Items.BLAZE_ROD) || stack.isOf(Items.LAVA_BUCKET) || stack.isOf(Items.DRIED_KELP_BLOCK);
    }

    // ---------------------------------------------------------------- objeto
    public static class VesselItem extends Item {
        private final Kind kind;

        public VesselItem(Kind kind) {
            super(new Item.Settings().maxCount(1));
            this.kind = kind;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            BlockHitResult hit = raycast(world, player, RaycastContext.FluidHandling.ANY);
            if (hit.getType() == HitResult.Type.MISS) return TypedActionResult.pass(stack);
            if (world.isClient) return TypedActionResult.success(stack);
            String problem = !kind.flies && !world.getFluidState(hit.getBlockPos()).isIn(FluidTags.WATER) ? "vessel.mimod.needs_water"
                    : place(world, hit.getPos(), player.getYaw()) == null ? "vessel.mimod.no_room" : null;
            if (problem != null) {
                player.sendMessage(Text.translatable(problem).formatted(Formatting.RED), true);
                return TypedActionResult.fail(stack);
            }
            stack.decrementUnlessCreative(1, player);
            return TypedActionResult.consume(stack);
        }

        /** Pone la nave ahí, o null si no cabe. */
        public Vessel place(World world, Vec3d pos, float yaw) {
            Vessel vessel = TYPES.get(kind).create(world);
            if (vessel == null) return null;
            vessel.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0);
            if (!world.isSpaceEmpty(vessel, vessel.getBoundingBox())) return null;
            world.spawnEntity(vessel);
            vessel.playSound(SoundEvents.BLOCK_WOOD_PLACE, 1F, 0.7F);
            return vessel;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("vessel.mimod.stats", kind.seats, kind.cols * kind.rows, Math.round(kind.speed * 20)).formatted(Formatting.GRAY));
            tooltip.add(Text.translatable(kind.flies ? "vessel.mimod.flies" : "vessel.mimod.sails").formatted(Formatting.DARK_GRAY));
        }
    }

    public static final Map<Kind, EntityType<Vessel>> TYPES = new EnumMap<>(Kind.class);
    public static final Map<Kind, VesselItem> ITEMS = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            Identifier id = Identifier.of(DragonRealmMod.MOD_ID, kind.id());
            TYPES.put(kind, Registry.register(Registries.ENTITY_TYPE, id, EntityType.Builder.<Vessel>create(Vessel::new, SpawnGroup.MISC)
                    .dimensions(kind.width, kind.height).maxTrackingRange(10).trackingTickInterval(3).build(id.toString())));
            ITEMS.put(kind, Registry.register(Registries.ITEM, id, new VesselItem(kind)));
        }
    }

    public static void init() {}
}
