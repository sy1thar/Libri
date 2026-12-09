package com.libri.mixin;

import com.libri.LibriMod;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enderman.class)
public abstract class ParalysisEndermanMixin {

    @Inject(method = "teleport()Z", at = @At("HEAD"), cancellable = true)
    private void libri$preventParalyzedRandomTeleport(CallbackInfoReturnable<Boolean> cir) {
        Enderman self = (Enderman) (Object) this;
        if (LibriMod.PARALYSIS_EFFECT_HOLDER != null && self.hasEffect(LibriMod.PARALYSIS_EFFECT_HOLDER)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void libri$preventParalyzedTargetedTeleport(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        Enderman self = (Enderman) (Object) this;
        if (LibriMod.PARALYSIS_EFFECT_HOLDER != null && self.hasEffect(LibriMod.PARALYSIS_EFFECT_HOLDER)) {
            cir.setReturnValue(false);
        }
    }
}
