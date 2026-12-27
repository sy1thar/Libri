package com.libri.mixin;

import com.libri.config.ModConfig;
import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.enchantment.ModEnchantments;
import com.libri.helper.TelepathyHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDropMixin {

    @Inject(method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("HEAD"))
    private void onDropStart(ServerLevel world, DamageSource source, CallbackInfo ci) {
        TelepathyHelper.TELEKINESIS_ATTACKER.set(null);
        LivingEntity entity = (LivingEntity) (Object) this;
        if (source.getEntity() instanceof ServerPlayer player) {
            ItemStack weapon = player.getMainHandItem();
            if (!weapon.isEmpty() && weapon.isEnchanted()) {
                var ench = EnchantmentHelper.getEnchantmentsForCrafting(weapon);
                if (!(entity instanceof Player)
                        && (ModEnchantmentHelper.getLevel(ModEnchantments.TELEKINESIS, ench) > 0
                        || ModEnchantmentHelper.getLevel(ModEnchantments.SACRIFICE, ench) > 0)) {
                    TelepathyHelper.TELEKINESIS_ATTACKER.set(player);
                }

                int trophyLevel = ModEnchantmentHelper.getLevel(ModEnchantments.TROPHY, ench);
                if (trophyLevel > 0) {
                    ModConfig config = ModConfig.get();

                    TelepathyHelper.IS_TROPHY_DROP.set(true);
                    try {
                        float headChance = config.trophyHeadBaseChance + (trophyLevel * config.trophyHeadLevelMultiplier);
                        if (world.getRandom().nextFloat() < headChance) {
                            ItemStack headStack = ItemStack.EMPTY;
                            if (entity.getType() == EntityTypes.ZOMBIE) headStack = new ItemStack(Items.ZOMBIE_HEAD);
                            else if (entity.getType() == EntityTypes.SKELETON) headStack = new ItemStack(Items.SKELETON_SKULL);
                            else if (entity.getType() == EntityTypes.CREEPER) headStack = new ItemStack(Items.CREEPER_HEAD);
                            else if (entity.getType() == EntityTypes.WITHER_SKELETON) headStack = new ItemStack(Items.WITHER_SKELETON_SKULL);
                            else if (entity.getType() == EntityTypes.PIGLIN) headStack = new ItemStack(Items.PIGLIN_HEAD);
                            else if (entity instanceof Player victim) {
                                headStack = new ItemStack(Items.PLAYER_HEAD);
                                headStack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(victim.getGameProfile()));
                            }

                            if (!headStack.isEmpty()) {
                                entity.spawnAtLocation(world, headStack);
                            }
                        }

                        if (trophyLevel >= config.trophyEggMinLevel) {
                            if (world.getRandom().nextFloat() < config.trophyEggChance) {
                                SpawnEggItem.byId(entity.getType()).ifPresent(eggHolder ->
                                        entity.spawnAtLocation(world, new ItemStack(eggHolder.value())));
                            }
                        }
                    } finally {
                        TelepathyHelper.IS_TROPHY_DROP.remove();
                    }
                }
            }
        }
    }

    @Inject(method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("RETURN"))
    private void onDropEnd(ServerLevel world, DamageSource source, CallbackInfo ci) {
        TelepathyHelper.TELEKINESIS_ATTACKER.remove();
    }
}
