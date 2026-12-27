package com.libri.mixin;

import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.enchantment.ModEnchantments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The client predicts its own mining sounds, so Hush has to mute them here as well as on the server. */
@Mixin(ClientLevel.class)
public abstract class HushClientLevelMixin {

    @Shadow @Final private Minecraft minecraft;

    @Shadow public abstract void addDestroyBlockEffect(BlockPos pos, BlockState state);

    @Unique
    private boolean libri$localPlayerHasHush() {
        return minecraft.player != null
                && ModEnchantmentHelper.getLevel(ModEnchantments.HUSH, minecraft.player.getItemBySlot(EquipmentSlot.LEGS)) > 0;
    }

    @Inject(method = "playBreakingSound", at = @At("HEAD"), cancellable = true)
    private void libri$muteHitSound(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (libri$localPlayerHasHush()) {
            ci.cancel();
        }
    }

    @Inject(method = "levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V", at = @At("HEAD"), cancellable = true)
    private void libri$muteBreakSound(Entity source, int type, BlockPos pos, int data, CallbackInfo ci) {
        if (type == LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK && source != null && source == minecraft.player && libri$localPlayerHasHush()) {
            addDestroyBlockEffect(pos, Block.stateById(data));
            ci.cancel();
        }
    }
}
