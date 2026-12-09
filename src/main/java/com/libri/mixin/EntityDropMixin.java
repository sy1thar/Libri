package com.libri.mixin;

import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.enchantment.ModEnchantments;
import com.libri.helper.TelepathyHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityDropMixin {

    @Inject(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("HEAD"), cancellable = true)
    private void onDropStack(ServerLevel world, ItemStack stack, Vec3 offset, CallbackInfoReturnable<ItemEntity> ci) {
        var player = TelepathyHelper.TELEKINESIS_ATTACKER.get();
        if (player == null) return;
        if (stack.isEmpty()) return;

        boolean isTrophyDrop = Boolean.TRUE.equals(TelepathyHelper.IS_TROPHY_DROP.get());
        boolean hasTelekinesis = false;
        ItemStack weapon = player.getMainHandItem();
        if (!weapon.isEmpty() && weapon.isEnchanted()) {
            var ench = EnchantmentHelper.getEnchantmentsForCrafting(weapon);
            hasTelekinesis = ModEnchantmentHelper.getLevel(ModEnchantments.TELEKINESIS, ench) > 0;
            if (!isTrophyDrop && ModEnchantmentHelper.getLevel(ModEnchantments.SACRIFICE, ench) > 0) {
                int baseXp = stack.isDamageableItem() ? 5 : 2;
                int lootingLevel = ModEnchantmentHelper.getLevel(Enchantments.LOOTING, ench);
                int xp = (int) (stack.getCount() * baseXp * (1.0f + lootingLevel * 0.5f));
                if (xp > 0) {
                    player.level().addFreshEntity(new ExperienceOrb(
                        player.level(), player.getX(), player.getY(), player.getZ(), xp));
                }
                ci.setReturnValue(null);
                return;
            }
        }

        if (isTrophyDrop && !hasTelekinesis) {
            return;
        }

        player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        ci.setReturnValue(null);
    }
}
