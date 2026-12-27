package com.libri.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enchantment.class)
public class EnchantmentNameMixin {
    /** The game has names only for the first ten levels; the higher ones are shown as numbers. */
    @WrapOperation(method = "getFullname", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent libri$numberInsteadOfMissingName(String key, Operation<MutableComponent> original, @Local(argsOnly = true) int level) {
        return level > 10 ? Component.literal(Integer.toString(level)) : original.call(key);
    }
}
