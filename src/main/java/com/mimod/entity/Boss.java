package com.mimod.entity;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.minecraft.entity.mob.MobEntity;

/** Jefe: quien lo tiene cerca ve su barra de vida, y no desaparece al alejarse. */
public interface Boss {
    /** Su barra; null si este ejemplar no la lleva (copias, monstruos corrientes). */
    BossBarSupport bossBar();

    /** Los que nacen solos por el mundo también se van solos. */
    default boolean stays() {
        return true;
    }

    static void init() {
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof Boss boss && boss.bossBar() != null) boss.bossBar().add(player);
        });
        EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> {
            if (entity instanceof Boss boss && boss.bossBar() != null) boss.bossBar().remove(player);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Boss boss && boss.stays() && entity instanceof MobEntity mob) mob.setPersistent();
        });
    }
}
