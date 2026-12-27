package com.libri.mixin;

import com.libri.config.FurnaceEnchantmentData;
import com.libri.enchantment.ModEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

@Mixin(BlockBehaviour.class)
public class BlockBehaviourDropMixin {

    @Inject(method = "getDrops", at = @At("RETURN"))
    private void libri$preserveFurnaceEnchantments(BlockState state, LootParams.Builder builder, CallbackInfoReturnable<List<ItemStack>> cir) {
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            return;
        }

        FurnaceEnchantmentData data = (FurnaceEnchantmentData) furnace;
        int speed = data.libri$getSmeltingSpeed();
        int fuel = data.libri$getFuelEfficiency();
        if (speed <= 0 && fuel <= 0) {
            return;
        }

        List<ItemStack> drops = cir.getReturnValue();
        if (drops == null || drops.isEmpty()) {
            return;
        }

        var registry = builder.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Optional<Holder.Reference<Enchantment>> speedEnch = speed > 0 ? registry.get(ModEnchantments.SMELTING_SPEED) : Optional.empty();
        Optional<Holder.Reference<Enchantment>> fuelEnch = fuel > 0 ? registry.get(ModEnchantments.FUEL_EFFICIENCY) : Optional.empty();

        for (ItemStack stack : drops) {
            if (stack.is(state.getBlock().asItem())) {
                ItemEnchantments existing = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                var mutable = new ItemEnchantments.Mutable(existing);
                speedEnch.ifPresent(entry -> mutable.upgrade(entry, speed));
                fuelEnch.ifPresent(entry -> mutable.upgrade(entry, fuel));
                stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
            }
        }
    }
}
