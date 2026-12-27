package com.libri.mixin;

import com.libri.enchantment.ModEnchantmentHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {

    private static final TagKey<net.minecraft.world.item.Item> FURNACE_TAG = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("libri", "enchantable/furnace"));

    @Inject(method = "canStoreEnchantments", at = @At("HEAD"), cancellable = true)
    private static void onCanHaveEnchantments(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(FURNACE_TAG)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "setEnchantments(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V", at = @At("TAIL"))
    private static void libri$applyCustomBookModelOnSet(ItemStack stack, ItemEnchantments enchantments, CallbackInfo ci) {
        ModEnchantmentHelper.applyCustomBookModelIfModEnchanted(stack);
    }

    @Redirect(
            method = "selectEnchantment",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/random/WeightedRandom;getRandomItem(Lnet/minecraft/util/RandomSource;Ljava/util/List;Ljava/util/function/ToIntFunction;)Ljava/util/Optional;"
            )
    )
    private static <T> Optional<T> libri$smoothEnchantingTableWeights(RandomSource random, List<T> items, ToIntFunction<T> weightGetter) {
        // Compress extreme 1..10 weight ratios (1->2, 2->3, 4->4, 5->5, 10->6) so common
        // enchantments don't starve rare vanilla and mod enchantments in the expanded pool.
        return WeightedRandom.getRandomItem(random, items, item -> {
            int raw = Math.max(1, weightGetter.applyAsInt(item));
            return Math.max(2, (int) Math.ceil(Math.sqrt(raw) * 1.8));
        });
    }
}
