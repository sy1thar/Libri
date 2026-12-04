package com.libri.mixin;

import net.minecraft.core.component.BlockTransformer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockTransformer.class)
public class BlockTransformerMixin {

    @Redirect(
            method = "transformBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;isStackable()Z"
            )
    )
    private boolean libri$neverConsumeDamageableToolsOnBlockTransform(ItemStack stack) {
        // If another mod makes damageable tools stackable, tilling/stripping/flattening
        // must still damage durability instead of consuming the entire tool stack.
        return stack.isStackable() && !stack.isDamageableItem();
    }
}
