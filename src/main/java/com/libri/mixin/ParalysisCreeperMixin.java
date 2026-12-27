package com.libri.mixin;

import com.libri.LibriMod;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class ParalysisCreeperMixin {

    @Shadow
    public abstract void setSwellDir(int state);

    @Inject(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Creeper;getSwellDir()I"))
    private void libri$stopParalyzedSwell(CallbackInfo ci) {
        Creeper self = (Creeper) (Object) this;
        if (LibriMod.PARALYSIS_EFFECT_HOLDER != null && self.hasEffect(LibriMod.PARALYSIS_EFFECT_HOLDER)) {
            this.setSwellDir(-1);
        }
    }

    @Inject(method = "explodeCreeper()V", at = @At("HEAD"), cancellable = true)
    private void libri$preventParalyzedExplode(CallbackInfo ci) {
        Creeper self = (Creeper) (Object) this;
        if (LibriMod.PARALYSIS_EFFECT_HOLDER != null && self.hasEffect(LibriMod.PARALYSIS_EFFECT_HOLDER)) {
            this.setSwellDir(-1);
            ci.cancel();
        }
    }
}
