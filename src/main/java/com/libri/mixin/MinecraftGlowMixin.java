package com.libri.mixin;

import com.libri.artifact.ArtifactEffects;
import com.libri.artifact.ModArtifacts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Eye of the Abyss: a sneaking wearer sees nearby mobs outlined. Nobody else does. */
@Mixin(Minecraft.class)
public class MinecraftGlowMixin {
    @Shadow
    public LocalPlayer player;

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void libri$revealMobs(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (player != null && player.isShiftKeyDown() && entity instanceof Mob && entity.distanceToSqr(player) <= 16 * 16
                && ArtifactEffects.isWearing(player, ModArtifacts.ABYSS_EYE)) {
            cir.setReturnValue(true);
        }
    }
}
