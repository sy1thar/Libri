package com.libri.mixin;

import com.libri.gem.GemMining;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateGemMixin {
    @ModifyReturnValue(method = "getDestroyProgress", at = @At("RETURN"))
    private float libri$gemProgress(float progress, Player player, BlockGetter level, BlockPos pos) {
        return GemMining.progress(player, (BlockState) (Object) this, pos, progress);
    }
}
