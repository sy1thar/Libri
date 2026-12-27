package com.libri.mixin;

import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactEffects;
import com.libri.artifact.ArtifactHolder;
import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.enchantment.ModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerArtifactMixin implements ArtifactHolder {
    @Unique
    private final ArtifactContainer libri$artifacts = new ArtifactContainer();

    @Unique
    private boolean libri$flightGrantedByRing = false;

    @Override
    public ArtifactContainer libri$getArtifacts() {
        return libri$artifacts;
    }

    @Override
    public boolean libri$isFlightGrantedByRing() {
        return libri$flightGrantedByRing;
    }

    @Override
    public void libri$setFlightGrantedByRing(boolean granted) {
        this.libri$flightGrantedByRing = granted;
    }

    @Unique
    private long libri$phoenixReadyAt = 0L;

    @Override
    public long libri$getPhoenixReadyAt() {
        return libri$phoenixReadyAt;
    }

    @Override
    public void libri$setPhoenixReadyAt(long gameTime) {
        this.libri$phoenixReadyAt = gameTime;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void libri$saveArtifacts(ValueOutput output, CallbackInfo ci) {
        libri$artifacts.save(output.child("LibriArtifacts"));
        output.putBoolean("LibriRingFlight", libri$flightGrantedByRing);
        output.putLong("LibriPhoenixReadyAt", libri$phoenixReadyAt);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void libri$loadArtifacts(ValueInput input, CallbackInfo ci) {
        input.child("LibriArtifacts").ifPresent(libri$artifacts::load);
        libri$flightGrantedByRing = input.getBooleanOr("LibriRingFlight", false);
        libri$phoenixReadyAt = input.getLongOr("LibriPhoenixReadyAt", 0L);
    }

    @Inject(method = "dropEquipment", at = @At("TAIL"))
    private void libri$dropArtifactsOnDeath(ServerLevel level, CallbackInfo ci) {
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            return;
        }

        Player self = (Player) (Object) this;
        for (int i = 0; i < libri$artifacts.getContainerSize(); i++) {
            ItemStack stack = libri$artifacts.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }

            if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                libri$artifacts.setItem(i, ItemStack.EMPTY);
                continue;
            }

            if (ModEnchantmentHelper.getLevel(ModEnchantments.SOULBOUND, stack) > 0) {
                continue;
            }

            ItemEntity itemEntity = self.createItemStackToDrop(stack, true, false);
            if (itemEntity != null) {
                level.addFreshEntity(itemEntity);
            }
            libri$artifacts.setItem(i, ItemStack.EMPTY);
        }

        if (self instanceof ServerPlayer serverPlayer) {
            ArtifactEffects.syncFlight(serverPlayer);
        }
    }
}
