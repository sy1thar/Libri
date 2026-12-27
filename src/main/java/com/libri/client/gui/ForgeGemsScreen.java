package com.libri.client.gui;

import com.libri.menu.ForgeGemsMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ForgeGemsScreen extends ForgeScreen<ForgeGemsMenu> {
    public ForgeGemsScreen(ForgeGemsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
