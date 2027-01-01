package com.mimod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mimod.world.ModSounds;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.sound.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** La voz suelta de las criaturas del mod (ver {@link CreatureVoiceMixin}). */
@Mixin(MobEntity.class)
public abstract class AmbientVoiceMixin {
    @ModifyExpressionValue(method = "playAmbientSound",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/mob/MobEntity;getAmbientSound()Lnet/minecraft/sound/SoundEvent;"))
    private SoundEvent mimod$ambient(SoundEvent sound) {
        ModSounds.Voice voice = ModSounds.voice((MobEntity) (Object) this);
        return voice == null ? sound : voice.family().ambient();
    }
}
