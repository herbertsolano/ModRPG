package com.mimod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mimod.world.ModSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Las criaturas del mod hablan con la voz que les da {@link ModSounds#VOICES}; las demás no cambian. */
@Mixin(LivingEntity.class)
public abstract class CreatureVoiceMixin {
    private ModSounds.Voice mimod$voice() {
        return ModSounds.voice((LivingEntity) (Object) this);
    }

    @ModifyExpressionValue(method = {"playHurtSound", "onDamaged"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getHurtSound(Lnet/minecraft/entity/damage/DamageSource;)Lnet/minecraft/sound/SoundEvent;"))
    private SoundEvent mimod$hurt(SoundEvent sound) {
        ModSounds.Voice voice = mimod$voice();
        return voice == null ? sound : voice.family().hurt();
    }

    @ModifyExpressionValue(method = {"damage", "handleStatus"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getDeathSound()Lnet/minecraft/sound/SoundEvent;"))
    private SoundEvent mimod$death(SoundEvent sound) {
        ModSounds.Voice voice = mimod$voice();
        return voice == null ? sound : voice.family().death();
    }

    @ModifyReturnValue(method = "getSoundPitch", at = @At("RETURN"))
    private float mimod$pitch(float pitch) {
        ModSounds.Voice voice = mimod$voice();
        return voice == null ? pitch : pitch * voice.pitch();
    }

    @ModifyReturnValue(method = "getSoundVolume", at = @At("RETURN"))
    private float mimod$volume(float volume) {
        ModSounds.Voice voice = mimod$voice();
        return voice == null ? volume : volume * voice.volume();
    }
}
