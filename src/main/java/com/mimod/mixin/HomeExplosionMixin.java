package com.mimod.mixin;

import com.mimod.world.PlayerHome;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las explosiones que no provoca un jugador (creepers, ghasts, jefes) no rompen bloques en el terreno de una casa. */
@Mixin(Explosion.class)
public abstract class HomeExplosionMixin {
    @Shadow @Final private World world;
    @Shadow @Final private ObjectArrayList<BlockPos> affectedBlocks;

    @Shadow
    public abstract LivingEntity getCausingEntity();

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void mimod$protectHomes(boolean particles, CallbackInfo ci) {
        if (!world.isClient && !(getCausingEntity() instanceof PlayerEntity)) affectedBlocks.removeIf(pos -> PlayerHome.protects(world, pos));
    }
}
