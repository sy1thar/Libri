package com.libri.mixin;

import com.libri.gem.Gem;
import com.libri.gem.GemPerks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(LivingEntity.class)
public abstract class LivingEntityGemMixin {
    /** A little above the water: a player who touches it stops sprinting. */
    @Unique
    private static final VoxelShape LIBRI$WATER_SURFACE = Block.box(0, 0, 0, 16, 15, 16);

    @Shadow
    protected abstract int calculateFallDamage(double distance, float multiplier);

    @WrapMethod(method = "getDamageAfterArmorAbsorb")
    private float libri$pierceArmor(DamageSource source, float amount, Operation<Float> original) {
        return GemPerks.pierceArmor(source, amount, original.call(source, amount));
    }

    @WrapMethod(method = "getDamageAfterMagicAbsorb")
    private float libri$capDamage(DamageSource source, float amount, Operation<Float> original) {
        return GemPerks.capDamage((LivingEntity) (Object) this, source, original.call(source, amount));
    }

    @WrapMethod(method = "heal")
    private void libri$shareHealing(float amount, Operation<Void> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        float before = self.getHealth();
        original.call(amount);
        float healed = self.getHealth() - before;
        GemPerks.shareHealing(self, healed, amount - healed);
    }

    @WrapMethod(method = "causeFallDamage")
    private boolean libri$passFall(double distance, float multiplier, DamageSource source, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        return !GemPerks.passFall(self, calculateFallDamage(distance, multiplier)) && original.call(distance, multiplier, source);
    }

    @Inject(method = "randomTeleport(DDDZLjava/util/function/Predicate;)Z", at = @At("HEAD"), cancellable = true)
    private void libri$holdTeleport(double x, double y, double z, boolean particles, Predicate<BlockState> ground, CallbackInfoReturnable<Boolean> cir) {
        if (GemPerks.cannotTeleport((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

    @ModifyReturnValue(method = "canBeAffected", at = @At("RETURN"))
    private boolean libri$resistPoison(boolean affected, MobEffectInstance effect) {
        return affected && !(effect.is(MobEffects.POISON) && GemPerks.armor((LivingEntity) (Object) this, Gem.PERIDOT) > 0);
    }

    /** Labradorite: a sneaking player is seen from half the distance. */
    @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
    private double libri$hide(double visibility) {
        LivingEntity self = (LivingEntity) (Object) this;
        float labradorite = self.isShiftKeyDown() ? GemPerks.armor(self, Gem.LABRADORITE) : 0;
        return labradorite > 0 ? visibility * 0.5 / labradorite : visibility;
    }

    @ModifyReturnValue(method = "canStandOnFluid", at = @At("RETURN"))
    private boolean libri$runOnWater(boolean stands, FluidState fluid) {
        return stands || fluid.is(FluidTags.WATER) && libri$runsOnWater();
    }

    @ModifyReturnValue(method = "getLiquidCollisionShape", at = @At("RETURN"))
    private VoxelShape libri$waterSurface(VoxelShape shape) {
        return libri$runsOnWater() ? LIBRI$WATER_SURFACE : shape;
    }

    /** Only a running player whose feet are at the surface: a swimmer must stay in the water. */
    @Unique
    private boolean libri$runsOnWater() {
        return (Object) this instanceof Player player && player.isSprinting() && !player.isShiftKeyDown() && !player.isSwimming()
                && player.getFluidHeight(FluidTags.WATER) <= 0.25 && GemPerks.armor(player, Gem.AQUAMARINE) > 0;
    }
}
