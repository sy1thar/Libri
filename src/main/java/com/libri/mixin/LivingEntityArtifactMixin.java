package com.libri.mixin;

import com.libri.artifact.ArtifactCombat;
import com.libri.artifact.ArtifactEffects;
import com.libri.artifact.ModArtifacts;
import com.libri.gem.GemPerks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityArtifactMixin {
    @WrapMethod(method = "hurtServer")
    private boolean libri$applyArtifactDamage(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        float before = self.getHealth() + self.getAbsorptionAmount();
        boolean hurt = original.call(level, source, GemPerks.modifyDamage(self, source, ArtifactCombat.modifyDamage(self, source, amount)));
        if (hurt) {
            float dealt = before - self.getHealth() - self.getAbsorptionAmount();
            ArtifactCombat.afterDamage(level, self, source, dealt);
            GemPerks.afterDamage(level, self, source, dealt);
        }
        return hurt;
    }

    @WrapMethod(method = "dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V")
    private void libri$doubleLootWithClover(ServerLevel level, DamageSource source, boolean killedByPlayer, Operation<Void> original) {
        original.call(level, source, killedByPlayer);
        if (ArtifactEffects.isWearing(source.getEntity(), ModArtifacts.CLOVER_CHARM) && level.getRandom().nextFloat() < 0.2f) {
            original.call(level, source, killedByPlayer);
        }
        if (GemPerks.doublesLoot((LivingEntity) (Object) this, source)) {
            original.call(level, source, killedByPlayer);
        }
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void libri$ignoreDarkness(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if (effect.is(MobEffects.DARKNESS) && ArtifactEffects.isWearing((LivingEntity) (Object) this, ModArtifacts.ABYSS_EYE)) {
            cir.setReturnValue(false);
        }
    }
}
