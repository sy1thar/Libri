package com.libri.mixin;

import com.libri.gem.Gem;
import com.libri.gem.GemKind;
import com.libri.gem.GemMining;
import com.libri.gem.GemPerks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerGemMixin {
    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float libri$gemSpeed(float speed, BlockState state) {
        return GemMining.speed((Player) (Object) this, state, speed);
    }

    @ModifyReturnValue(method = "getDesiredPose", at = @At("RETURN"))
    private Pose libri$crawl(Pose pose) {
        return (pose == Pose.CROUCHING || pose == Pose.STANDING) && GemPerks.crawls((Player) (Object) this) ? Pose.SWIMMING : pose;
    }

    @Inject(method = "causeFoodExhaustion", at = @At("HEAD"), cancellable = true)
    private void libri$freeRunning(float amount, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.isSprinting() && GemPerks.armor(self, Gem.JASPER) > 0) ci.cancel();
    }

    /** A real hit uses resetOnlyAttackStrengthTicker, so this one is a swing at nothing. */
    @Inject(method = "resetAttackStrengthTicker", at = @At("HEAD"), cancellable = true)
    private void libri$keepSwing(CallbackInfo ci) {
        if (GemPerks.power(((Player) (Object) this).getMainHandItem(), Gem.JASPER, GemKind.WEAPON) > 0) ci.cancel();
    }
}
