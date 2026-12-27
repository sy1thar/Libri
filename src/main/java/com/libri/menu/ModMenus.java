package com.libri.menu;

import com.libri.LibriMod;
import com.libri.mixin.SlotAccessor;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    public static final MenuType<AlchemyTableMenu> ALCHEMY_TABLE = register("alchemy_table", AlchemyTableMenu::new);
    public static final MenuType<ForgeCombineMenu> FORGE_COMBINE = register("forge_combine", ForgeCombineMenu::new);
    public static final MenuType<ForgeDisenchantMenu> FORGE_DISENCHANT = register("forge_disenchant", ForgeDisenchantMenu::new);
    public static final MenuType<ForgeGemsMenu> FORGE_GEMS = register("forge_gems", ForgeGemsMenu::new);

    public static final MenuType<RuneAltarMenu> RUNE_ALTAR = register("rune_altar", RuneAltarMenu::new);

    private ModMenus() {}

    /** Loads the class, which registers every menu. */
    public static void register() {}

    private static <T extends AbstractContainerMenu> MenuType<T> register(String name, MenuType.MenuSupplier<T> supplier) {
        return Registry.register(BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, name),
                new MenuType<>(supplier, FeatureFlags.VANILLA_SET));
    }

    /**
     * Moves the slots of a vanilla menu to the places drawn in the Libri textures.
     * The menu must hold its own slots first, then the inventory and the hotbar.
     *
     * @param own x, y of each of the menu's own slots
     */
    static void arrange(AbstractContainerMenu menu, int inventoryX, int inventoryY, int... own) {
        int ownSlots = own.length / 2;
        for (int i = 0; i < ownSlots; i++) {
            move(menu, i, own[i * 2], own[i * 2 + 1]);
        }
        for (int i = 0; i < 36; i++) {
            int y = i < 27 ? inventoryY + i / 9 * 18 : inventoryY + 58;
            move(menu, ownSlots + i, inventoryX + i % 9 * 18, y);
        }
    }

    private static void move(AbstractContainerMenu menu, int slot, int x, int y) {
        SlotAccessor accessor = (SlotAccessor) menu.getSlot(slot);
        accessor.libri$setX(x);
        accessor.libri$setY(y);
    }
}
