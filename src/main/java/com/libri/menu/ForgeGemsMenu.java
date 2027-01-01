package com.libri.menu;

import com.libri.LibriMod;
import com.libri.gem.GemItem;
import com.libri.gem.GemKind;
import com.libri.gem.ModGems;
import com.libri.gem.Sockets;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Sets gemstones into gear and cuts them. The socket slots only mirror the component of the gear, so the stones always belong to the gear:
 * they leave with it and are never given back on their own when the menu closes.
 */
public class ForgeGemsMenu extends AbstractContainerMenu implements ForgeMenu {
    public static final int GEAR_SLOT = 0;
    public static final int FIRST_SOCKET = 1;
    public static final int STONE_SLOT = 4;
    public static final int RESULT_SLOT = 5;
    private static final int OWN_SLOTS = 6;
    private static final int ALL_SLOTS = OWN_SLOTS + 36;
    /** The button of {@link #clickMenuButton} that opens the next socket. */
    public static final int OPEN_SOCKET = 0;
    public static final int STONES_FOR_FLAWLESS = 3;

    private final ContainerLevelAccess access;
    private final Player player;
    private boolean loading;
    private final Container gear = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            loadSockets();
        }
    };
    private final Container sockets = new SimpleContainer(Sockets.MAX) {
        @Override
        public void setChanged() {
            super.setChanged();
            storeSockets();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };
    private final Container stone = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            result.setItem(0, product(getItem(0)));
        }
    };
    private final ResultContainer result = new ResultContainer();

    public ForgeGemsMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ForgeGemsMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.FORGE_GEMS, id);
        this.access = access;
        this.player = inventory.player;
        addSlot(new Slot(gear, 0, 61, 29) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isGear(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < Sockets.MAX; i++) {
            addSlot(new SocketSlot(i, 105 + i * 26, 29));
        }
        addSlot(new Slot(stone, 0, 61, 67) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof GemItem gem && gem.stage != GemItem.Stage.FLAWLESS;
            }
        });
        addSlot(new Slot(result, 0, 127, 67) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return canPay(player, cutCost());
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                int cost = cutCost(), used = stonesUsed(); // both change as soon as the stones do
                stone.removeItem(0, used);
                pay(player, cost);
                sound(SoundEvents.GRINDSTONE_USE, 1.3f);
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1);
                super.onTake(player, stack);
            }
        });
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
    }

    private class SocketSlot extends Slot {
        private final int index;

        SocketSlot(int index, int x, int y) {
            super(sockets, index, x, y);
            this.index = index;
        }

        /** A full socket takes nothing: swapping stones would skip the price of taking one out. */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return index < openSockets() && !hasItem() && stack.getItem() instanceof GemItem gem && sockets().accepts(gem);
        }

        @Override
        public boolean mayPickup(Player player) {
            return canPay(player, removeCost(getItem()));
        }

        @Override
        public void setByPlayer(ItemStack stack, ItemStack previous) {
            super.setByPlayer(stack, previous);
            if (!stack.isEmpty()) sound(SoundEvents.AMETHYST_BLOCK_PLACE, 0.9f);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            pay(player, removeCost(stack));
            sound(SoundEvents.AMETHYST_BLOCK_BREAK, 1);
            super.onTake(player, stack);
        }
    }

    /** Armor, tools and weapons that wear out. */
    public static boolean isGear(ItemStack stack) {
        return GemKind.isGear(stack);
    }

    private static boolean canPay(Player player, int levels) {
        return player.hasInfiniteMaterials() || player.experienceLevel >= levels;
    }

    private static void pay(Player player, int levels) {
        if (!player.hasInfiniteMaterials()) player.giveExperienceLevels(-levels);
    }

    private void sound(SoundEvent sound, float pitch) {
        access.execute((level, pos) -> level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8f, pitch));
    }

    public ItemStack gear() {
        return gear.getItem(0);
    }

    public Sockets sockets() {
        return Sockets.of(gear());
    }

    public int openSockets() {
        return gear().isEmpty() ? 0 : sockets().open();
    }

    /** Acheronite for the next socket of the gear, 0 when there is nothing to open. */
    public int openCost() {
        return gear().isEmpty() ? 0 : sockets().nextCost();
    }

    public static int removeCost(ItemStack stack) {
        return stack.getItem() instanceof GemItem gem ? gem.gem.rank.removeCost : 0;
    }

    /** Experience levels for the stone on the wheel, 0 when there is nothing to cut. */
    public int cutCost() {
        if (product(stone.getItem(0)).isEmpty() || !(stone.getItem(0).getItem() instanceof GemItem gem)) return 0;
        return gem.stage == GemItem.Stage.RAW ? gem.gem.rank.cutCost : gem.gem.rank.flawlessCost;
    }

    private int stonesUsed() {
        return stone.getItem(0).getItem() instanceof GemItem gem && gem.stage == GemItem.Stage.CUT ? STONES_FOR_FLAWLESS : 1;
    }

    /** A raw stone becomes a cut one, three equal cut stones become a flawless one. */
    public static ItemStack product(ItemStack stones) {
        if (!(stones.getItem() instanceof GemItem gem)) return ItemStack.EMPTY;
        return switch (gem.stage) {
            case RAW -> new ItemStack(ModGems.cut(gem.gem));
            case CUT -> stones.getCount() >= STONES_FOR_FLAWLESS ? new ItemStack(ModGems.flawless(gem.gem)) : ItemStack.EMPTY;
            case FLAWLESS -> ItemStack.EMPTY;
        };
    }

    private void loadSockets() {
        loading = true;
        List<Item> stones = sockets().stones();
        for (int i = 0; i < Sockets.MAX; i++) {
            sockets.setItem(i, i < stones.size() && !gear().isEmpty() ? new ItemStack(stones.get(i)) : ItemStack.EMPTY);
        }
        loading = false;
    }

    private void storeSockets() {
        if (loading || player.level().isClientSide() || openSockets() == 0) return;
        List<Item> stones = new ArrayList<>();
        for (int i = 0; i < openSockets(); i++) {
            stones.add(sockets.getItem(i).isEmpty() ? Items.AIR : sockets.getItem(i).getItem());
        }
        gear().set(ModGems.SOCKETS, new Sockets(stones));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        int cost = openCost();
        if (button != OPEN_SOCKET || cost == 0) return false;
        if (!player.hasInfiniteMaterials()) {
            Inventory inventory = player.getInventory();
            if (inventory.countItem(LibriMod.ACHERONITE) < cost) return false;
            for (int i = 0, left = cost; i < inventory.getContainerSize() && left > 0; i++) {
                if (inventory.getItem(i).is(LibriMod.ACHERONITE)) left -= inventory.removeItem(i, left).getCount();
            }
        }
        gear().set(ModGems.SOCKETS, sockets().opened());
        sound(SoundEvents.SMITHING_TABLE_USE, 0.8f);
        sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f);
        broadcastChanges();
        return true;
    }

    /** A double click must not collect stones from the gear or finished ones. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != sockets && slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LibriMod.FORGE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> {
            clearContainer(player, gear);
            clearContainer(player, stone);
        });
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem().copy(); // the sockets mirror the gear, so the original must change only through the slot
        ItemStack before = stack.copy();
        boolean moved;
        if (index < OWN_SLOTS) {
            moved = moveItemStackTo(stack, OWN_SLOTS, ALL_SLOTS, true);
        } else if (stack.getItem() instanceof GemItem gem) {
            moved = gem.stage != GemItem.Stage.RAW && moveItemStackTo(stack, FIRST_SOCKET, FIRST_SOCKET + Sockets.MAX, false)
                    || moveItemStackTo(stack, STONE_SLOT, STONE_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, GEAR_SLOT, GEAR_SLOT + 1, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        boolean priced = index >= FIRST_SOCKET && index < FIRST_SOCKET + Sockets.MAX || index == RESULT_SLOT;
        if (priced) {
            if (index != RESULT_SLOT) slot.set(ItemStack.EMPTY);
            slot.onTake(player, before);
            return index == RESULT_SLOT ? before : ItemStack.EMPTY;
        }
        slot.setByPlayer(stack);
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
