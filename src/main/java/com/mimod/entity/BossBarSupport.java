package com.mimod.entity;

import com.mimod.world.ModParticles;
import com.mimod.world.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import static com.mimod.DragonRealmMod.id;

/** Barra de jefe que ven los jugadores que tienen cargada la entidad. */
public class BossBarSupport {
    private final ServerBossBar bar;

    public BossBarSupport(String translationKey, Formatting color, BossBar.Color barColor) {
        bar = new ServerBossBar(Text.translatable(translationKey).formatted(color), barColor, BossBar.Style.NOTCHED_10);
    }

    public static final String PHASE_TWO = "mimod_phase_two";

    /** Actualiza la barra; true una sola vez (queda guardado con la entidad) cuando la vida baja de la mitad. */
    public boolean tick(LivingEntity entity) {
        update(entity);
        // Todos los jefes asustan a aldeanos y animales; los muy grandes (≥ 2 de ancho) rompen bloques blandos al chocar.
        if (entity instanceof MobEntity mob && !mob.getWorld().isClient) {
            if (mob.age % 20 == 0) BigCreatures.scare(mob, 16);
            if (mob.getWidth() >= 2.0F) BigCreatures.smash(mob);
        }
        if (entity.getHealth() > entity.getMaxHealth() / 2 || !entity.addCommandTag(PHASE_TWO)) return false;
        bar.setStyle(BossBar.Style.NOTCHED_20);
        return true;
    }

    public static boolean phaseTwo(Entity entity) {
        return entity.getCommandTags().contains(PHASE_TWO);
    }

    public static final String WEAKENED = "mimod_weakened";

    /** Jefe debilitado (mazmorras y eclipse): mitad de vida y 40 % menos de daño. */
    public static void weaken(LivingEntity boss) {
        if (!boss.addCommandTag(WEAKENED)) return;
        var id = id("weakened");
        var op = EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        var health = boss.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) health.addPersistentModifier(new EntityAttributeModifier(id, -0.5, op));
        var damage = boss.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage != null) damage.addPersistentModifier(new EntityAttributeModifier(id, -0.4, op));
        boss.setHealth(boss.getMaxHealth());
    }

    /** Aparece {@code count} criaturas alrededor del jefe. */
    public static void summon(ServerWorld world, LivingEntity boss, EntityType<?> type, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            var pos = BlockPos.ofFloored(boss.getX() + Math.cos(angle) * 3, boss.getY(), boss.getZ() + Math.sin(angle) * 3);
            type.spawn(world, pos, SpawnReason.MOB_SUMMONED);
        }
        world.spawnParticles(ModParticles.SOUL_FLAME, boss.getX(), boss.getBodyY(0.5), boss.getZ(), 40, 2, 1, 2, 0.05);
        boss.playSound(ModSounds.SUMMON, 1.5F, 1F);
    }

    public void visible(boolean visible) {
        bar.setVisible(visible);
    }

    public void update(LivingEntity entity) {
        bar.setPercent(entity.getHealth() / entity.getMaxHealth());
    }

    public void add(ServerPlayerEntity player) {
        bar.addPlayer(player);
    }

    public void remove(ServerPlayerEntity player) {
        bar.removePlayer(player);
    }

    public Iterable<ServerPlayerEntity> players() {
        return bar.getPlayers();
    }
}
