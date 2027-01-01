package com.libri.mixin;

import com.libri.gem.GemPerks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NaturalSpawner.class)
public class NaturalSpawnerGemMixin {
    @ModifyReturnValue(method = "isValidSpawnPostitionForType", at = @At("RETURN"))
    private static boolean libri$quietMining(boolean valid, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) MobCategory category, @Local(argsOnly = true) BlockPos.MutableBlockPos pos) {
        return valid && !(category == MobCategory.MONSTER && GemPerks.isQuiet(level, pos));
    }
}
