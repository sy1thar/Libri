package com.libri.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;

/** One of the forge's tabs. Every tab is a menu of its own, so the first two keep the exact anvil and grindstone rules. */
public interface ForgeMenu {
    int COMBINE = 0;
    int DISENCHANT = 1;
    int GEMS = 2;
    int INVENTORY_X = 36;
    int INVENTORY_Y = 108;

    int tab();

    ContainerLevelAccess forgeAccess();

    static void open(ServerPlayer player, ContainerLevelAccess access) {
        openTab(player, access, COMBINE);
    }

    static void switchTab(ServerPlayer player, int tab) {
        AbstractContainerMenu current = player.containerMenu;
        if (current instanceof ForgeMenu forge && forge.tab() != tab && tab >= COMBINE && tab <= GEMS && current.stillValid(player)) {
            openTab(player, forge.forgeAccess(), tab);
        }
    }

    private static void openTab(ServerPlayer player, ContainerLevelAccess access, int tab) {
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("container.libri.forge." + switch (tab) {
                    case DISENCHANT -> "disenchant";
                    case GEMS -> "gems";
                    default -> "combine";
                });
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player owner) {
                return switch (tab) {
                    case DISENCHANT -> new ForgeDisenchantMenu(id, inventory, access);
                    case GEMS -> new ForgeGemsMenu(id, inventory, access);
                    default -> new ForgeCombineMenu(id, inventory, access);
                };
            }

            /** Replacing the screen directly keeps the mouse pointer on the tab. */
            @Override
            public boolean shouldCloseCurrentScreen() {
                return false;
            }
        });
    }
}
