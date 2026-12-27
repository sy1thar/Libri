package com.libri.mixin;

import com.libri.artifact.ArtifactEffects;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Drunk potions and the Alchemist's Hourglass. */
@Mixin(PotionContents.class)
public class PotionContentsMixin {
    @WrapOperation(method = "lambda$applyToLivingEntity$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private static boolean libri$extendDrunkPotion(LivingEntity target, MobEffectInstance effect, Operation<Boolean> original) {
        return original.call(target, ArtifactEffects.extendPotion(target, effect));
    }
}
