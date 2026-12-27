package com.libri.menu;

import com.libri.LibriMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Holds one piece of gear. The three gem sockets accept nothing until Libri has gems of its own. */
public class ForgeGemsMenu extends AbstractContainerMenu implements ForgeMenu {
    public static final int GEAR_SLOT = 0;
    private static final int OWN_SLOTS = 4;
    private static final int ALL_SLOTS = OWN_SLOTS + 36;

    private final ContainerLevelAccess access;
    private final Container items = new SimpleContainer(OWN_SLOTS);

    public ForgeGemsMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ForgeGemsMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.FORGE_GEMS, id);
        this.access = access;
        addSlot(new Slot(items, GEAR_SLOT, 61, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isGear(stack);
            }
        });
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(items, 1 + i, 105 + i * 26, 46) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
    }

    /** Armor, tools and weapons. */
    public static boolean isGear(ItemStack stack) {
        return stack.is(ItemTags.DURABILITY_ENCHANTABLE) || stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LibriMod.FORGE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, items));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < OWN_SLOTS
                ? moveItemStackTo(stack, OWN_SLOTS, ALL_SLOTS, true)
                : moveItemStackTo(stack, GEAR_SLOT, GEAR_SLOT + 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public int tab() {
        return GEMS;
    }

    @Override
    public ContainerLevelAccess forgeAccess() {
        return access;
    }
}
