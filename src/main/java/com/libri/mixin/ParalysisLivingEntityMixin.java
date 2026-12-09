package com.libri.mixin;

import com.libri.LibriMod;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ParalysisLivingEntityMixin {

    @Inject(method = "jumpFromGround()V", at = @At("HEAD"), cancellable = true)
    private void libri$preventParalyzedJump(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (LibriMod.PARALYSIS_EFFECT_HOLDER != null && self.hasEffect(LibriMod.PARALYSIS_EFFECT_HOLDER)) {
            ci.cancel();
        }
    }
}
