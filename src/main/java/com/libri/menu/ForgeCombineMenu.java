package com.libri.menu;

import com.libri.LibriMod;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

/** An anvil that never wears out. */
public class ForgeCombineMenu extends AnvilMenu implements ForgeMenu {
    public ForgeCombineMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ForgeCombineMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(id, inventory, access);
        ModMenus.arrange(this, INVENTORY_X, INVENTORY_Y, 55, 55, 99, 55, 163, 55);
    }

    @Override
    public MenuType<?> getType() {
        return ModMenus.FORGE_COMBINE;
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.is(LibriMod.FORGE);
    }

    @Override
    public int tab() {
        return COMBINE;
    }

    @Override
    public ContainerLevelAccess forgeAccess() {
        return access;
    }
}
