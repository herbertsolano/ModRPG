package com.mimod.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

import static com.mimod.DragonRealmMod.id;

/** Monstruo cuya variante (textura) sale de la dimensión donde aparece; se guarda como "Variant". */
public abstract class DimensionalMonster extends Brawler {
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(DimensionalMonster.class, TrackedDataHandlerRegistry.INTEGER);

    protected DimensionalMonster(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, 0);
    }

    public DimensionVariant getVariant() {
        return DimensionVariant.values()[Math.floorMod(dataTracker.get(VARIANT), DimensionVariant.values().length)];
    }

    public void setVariant(DimensionVariant variant) {
        dataTracker.set(VARIANT, variant.ordinal());
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
        setVariant(DimensionVariant.of(world.toServerWorld().getRegistryKey()));
        return super.initialize(world, difficulty, reason, data);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("Variant", getVariant().id());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        for (DimensionVariant v : DimensionVariant.values()) if (v.id().equals(nbt.getString("Variant"))) setVariant(v);
    }

    /** textures/entity/&lt;tipo&gt;_&lt;variante&gt;.png (la del mundo normal es la de base, sin variante). */
    public Identifier texture() {
        return id("textures/entity/" + Registries.ENTITY_TYPE.getId(getType()).getPath() + (getVariant() == DimensionVariant.OVERWORLD ? "" : "_" + getVariant().id()) + ".png");
    }
}
