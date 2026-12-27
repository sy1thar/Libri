package com.libri.menu;

import com.libri.LibriMod;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.MenuType;

/** A grindstone, including Libri's way to move an enchantment onto a book. */
public class ForgeDisenchantMenu extends GrindstoneMenu implements ForgeMenu {
    private final ContainerLevelAccess forgeAccess;

    public ForgeDisenchantMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ForgeDisenchantMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(id, inventory, access);
        this.forgeAccess = access;
        ModMenus.arrange(this, INVENTORY_X, INVENTORY_Y, 67, 33, 67, 59, 145, 46);
    }

    @Override
    public MenuType<?> getType() {
        return ModMenus.FORGE_DISENCHANT;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(forgeAccess, player, LibriMod.FORGE);
    }

    @Override
    public int tab() {
        return DISENCHANT;
    }

    @Override
    public ContainerLevelAccess forgeAccess() {
        return forgeAccess;
    }
}
