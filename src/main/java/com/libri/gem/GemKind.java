package com.libri.gem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

/** What a stone does depends on the gear it is set into. An axe is both a weapon and a tool. */
public enum GemKind {
    WEAPON, ARMOR, TOOL;

    /** The key that wakes a power; the texts name it. */
    public static final String KEY = "key.libri.gem";

    public final String id = name().toLowerCase(java.util.Locale.ROOT);

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty() || !stack.has(DataComponents.MAX_DAMAGE)) return false;
        boolean tool = stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
        return switch (this) {
            case WEAPON -> !tool && (stack.has(DataComponents.WEAPON) || stack.is(ItemTags.SPEARS) || stack.getItem() instanceof ProjectileWeaponItem);
            case ARMOR -> {
                var equippable = stack.get(DataComponents.EQUIPPABLE);
                yield equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
            }
            case TOOL -> tool || stack.is(ItemTags.AXES);
        };
    }

    public static boolean isGear(ItemStack stack) {
        return WEAPON.matches(stack) || ARMOR.matches(stack) || TOOL.matches(stack);
    }

    public MutableComponent title() {
        return Component.translatable("gem.libri.kind." + id);
    }
}
