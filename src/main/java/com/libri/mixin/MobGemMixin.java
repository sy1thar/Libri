package com.libri.mixin;

import com.libri.gem.GemPerks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class MobGemMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void libri$loseTarget(@Nullable LivingEntity target, CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        // goals that end clear the target, but a maddened creature must not forget its victim
        if (target == null ? GemPerks.keepsTarget(self) : GemPerks.cannotTarget(self, target)) ci.cancel();
    }
}
