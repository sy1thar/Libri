package com.libri.mixin;

import com.libri.artifact.ArtifactEffects;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Splash and lingering potions and the Alchemist's Hourglass. */
@Mixin({ThrownSplashPotion.class, AreaEffectCloud.class})
public class ThrownPotionMixin {
    @WrapOperation(method = {"onHitAsPotion", "serverTick"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean libri$extendThrownPotion(LivingEntity target, MobEffectInstance effect, Entity source, Operation<Boolean> original) {
        return original.call(target, ArtifactEffects.extendPotion(target, effect), source);
    }
}
