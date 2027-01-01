package com.libri.mixin;

import com.libri.gem.GemMining;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExperienceOrb.class)
public class ExperienceOrbGemMixin {
    @ModifyReturnValue(method = "repairPlayerItems", at = @At("RETURN"))
    private int libri$storeRepair(int left, ServerPlayer player) {
        return GemMining.storeExperience(player, left);
    }
}
