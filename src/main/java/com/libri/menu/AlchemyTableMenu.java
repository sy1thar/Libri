package com.libri.menu;

import com.libri.LibriMod;
import com.libri.recipe.AlchemyInput;
import com.libri.recipe.AlchemyRecipe;
import com.libri.recipe.ModRecipes;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.Optional;
import java.util.stream.IntStream;

/** Book in the middle, four ingredients around it. The recipes are data: {@link AlchemyRecipe}. */
public class AlchemyTableMenu extends AbstractContainerMenu {
    public static final int BOOK_SLOT = 0;
    public static final int RESULT_SLOT = 5;
    private static final int OWN_SLOTS = 6;
    private static final int ALL_SLOTS = OWN_SLOTS + 36;

    private final ContainerLevelAccess access;
    private final Player player;
    private final DataSlot cost = DataSlot.standalone();
    private final ResultContainer result = new ResultContainer();
    private final Container inputs = new SimpleContainer(1 + AlchemyRecipe.INGREDIENTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };

    public AlchemyTableMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public AlchemyTableMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.ALCHEMY_TABLE, id);
        this.access = access;
        this.player = inventory.player;
        addSlot(new Slot(inputs, BOOK_SLOT, 51, 51) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BOOK);
            }
        });
        addSlot(new Slot(inputs, 1, 51, 22));
        addSlot(new Slot(inputs, 2, 80, 51));
        addSlot(new Slot(inputs, 3, 51, 80));
        addSlot(new Slot(inputs, 4, 22, 51));
        addSlot(new Slot(result, 0, 139, 51) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return player.hasInfiniteMaterials() || player.experienceLevel >= cost.get();
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (player instanceof ServerPlayer serverPlayer) {
                    craft(serverPlayer, stack);
                }
            }
        });
        addStandardInventorySlots(inventory, 8, 108);
        addDataSlot(cost);
    }

    /** Price of the current result in levels, 0 when there is none. */
    public int cost() {
        return cost.get();
    }

    private AlchemyInput ingredients() {
        return new AlchemyInput(IntStream.rangeClosed(1, AlchemyRecipe.INGREDIENTS).mapToObj(inputs::getItem).toList());
    }

    /** Only the server knows the recipes; the client receives the result and the price. */
    private Optional<AlchemyRecipe> findRecipe() {
        if (!(player.level() instanceof ServerLevel level) || !inputs.getItem(BOOK_SLOT).is(Items.BOOK)) {
            return Optional.empty();
        }
        return level.recipeAccess().getRecipeFor(ModRecipes.ALCHEMY, ingredients(), level).map(RecipeHolder::value);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == inputs && !player.level().isClientSide()) {
            Optional<AlchemyRecipe> recipe = findRecipe();
            result.setItem(0, recipe.map(found -> found.assemble(ingredients())).orElse(ItemStack.EMPTY));
            cost.set(recipe.map(AlchemyRecipe::cost).orElse(0));
            broadcastChanges();
        }
    }

    private void craft(ServerPlayer player, ItemStack book) {
        AlchemyRecipe recipe = findRecipe().orElse(null);
        if (recipe == null) {
            return;
        }
        int[] amounts = recipe.amounts(ingredients());
        inputs.removeItem(BOOK_SLOT, 1);
        for (int i = 0; i < amounts.length; i++) {
            inputs.removeItem(1 + i, amounts[i]);
        }
        if (!player.hasInfiniteMaterials()) {
            player.giveExperienceLevels(-recipe.cost());
        }
        player.awardStat(Stats.ENCHANT_ITEM);
        CriteriaTriggers.ENCHANTED_ITEM.trigger(player, book, recipe.cost());
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.0f));
    }

    public static void open(ServerPlayer player, ContainerLevelAccess access) {
        player.openMenu(new SimpleMenuProvider((id, inventory, ignored) -> new AlchemyTableMenu(id, inventory, access),
                Component.translatable("block.libri.alchemy_table")));
    }

    /** A double click must not collect finished books. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LibriMod.ALCHEMY_TABLE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, inputs));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < OWN_SLOTS
                ? moveItemStackTo(stack, OWN_SLOTS, ALL_SLOTS, true)
                : moveItemStackTo(stack, BOOK_SLOT, RESULT_SLOT, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (index == RESULT_SLOT) {
            slot.onTake(player, before);
            return before;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }
}
