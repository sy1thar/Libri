package com.libri.menu;

import com.libri.LibriMod;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Raises the level of an enchanted book by one for acheronite and experience. */
public class RuneAltarMenu extends AbstractContainerMenu {
    public static final int BOOK_SLOT = 0;
    public static final int SHARD_SLOT = 1;
    public static final int RESULT_SLOT = 2;
    private static final int OWN_SLOTS = 3;
    private static final int ALL_SLOTS = OWN_SLOTS + 36;

    private static final TagKey<Enchantment> RAISABLE = TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "raisable"));

    /** The highest level the game can store. */
    public static final int MAX_LEVEL = 255;
    /** One stack, because there is a single slot for the shards. */
    private static final int MAX_SHARDS = 64;
    private static final int MAX_EXPERIENCE = 100;

    private final ContainerLevelAccess access;
    private final Player player;
    private final DataSlot shards = DataSlot.standalone();
    private final DataSlot experience = DataSlot.standalone();
    private final ResultContainer result = new ResultContainer();
    private final Container inputs = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };

    public RuneAltarMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public RuneAltarMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.RUNE_ALTAR, id);
        this.access = access;
        this.player = inventory.player;
        addSlot(new Slot(inputs, BOOK_SLOT, 28, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return upgradableLevel(stack) > 0;
            }
        });
        addSlot(new Slot(inputs, SHARD_SLOT, 74, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(LibriMod.ACHERONITE);
            }
        });
        addSlot(new Slot(result, 0, 134, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return player.hasInfiniteMaterials() || player.experienceLevel >= experience.get();
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (player instanceof ServerPlayer serverPlayer) {
                    upgrade(serverPlayer, stack);
                }
            }
        });
        addStandardInventorySlots(inventory, 8, 108);
        addDataSlot(shards);
        addDataSlot(experience);
    }

    /** Shards needed to go from this level to the next one: 2, 5, 9, 14, 20 … 54 for the tenth level. */
    public static int shardCost(int level) {
        return Math.min(MAX_SHARDS, level * (level + 3) / 2);
    }

    /** Experience levels for the same step: 2, 6, 10, 14, 20 … 50 for the tenth level. */
    public static int experienceCost(int level) {
        return Math.min(MAX_EXPERIENCE, Math.round(level * (level + 5) / 2.5f));
    }

    /** Level of a book that can be raised, otherwise 0. The book must hold exactly one enchantment that gets stronger with levels. */
    public static int upgradableLevel(ItemStack stack) {
        Holder<Enchantment> enchantment = enchantment(stack);
        if (enchantment == null || !canBeRaised(enchantment)) return 0;
        int level = stack.get(DataComponents.STORED_ENCHANTMENTS).getLevel(enchantment);
        return level < MAX_LEVEL ? level : 0;
    }

    /** Vanilla enchantments with several levels, and Libri's own ones from the tag: those all have max_level 1. */
    public static boolean canBeRaised(Holder<Enchantment> enchantment) {
        return enchantment.value().getMaxLevel() > 1 || enchantment.is(RAISABLE);
    }

    private static Holder<Enchantment> enchantment(ItemStack stack) {
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        return !stack.is(Items.ENCHANTED_BOOK) || stored == null || stored.size() != 1 ? null : stored.keySet().iterator().next();
    }

    private static ItemStack upgraded(ItemStack book) {
        Holder<Enchantment> enchantment = enchantment(book);
        ItemStack copy = book.copyWithCount(1);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(book.get(DataComponents.STORED_ENCHANTMENTS));
        enchantments.set(enchantment, enchantments.getLevel(enchantment) + 1);
        copy.set(DataComponents.STORED_ENCHANTMENTS, enchantments.toImmutable());
        return copy;
    }

    /** Price of the next level of the book on the altar, 0 when there is no suitable book. */
    public int shardCost() {
        return shards.get();
    }

    public int experienceCost() {
        return experience.get();
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == inputs && !player.level().isClientSide()) {
            ItemStack book = inputs.getItem(BOOK_SLOT);
            int level = upgradableLevel(book);
            shards.set(level == 0 ? 0 : shardCost(level));
            experience.set(level == 0 ? 0 : experienceCost(level));
            boolean enough = level > 0 && inputs.getItem(SHARD_SLOT).getCount() >= shards.get();
            result.setItem(0, enough ? upgraded(book) : ItemStack.EMPTY);
            broadcastChanges();
        }
    }

    private void upgrade(ServerPlayer player, ItemStack book) {
        int shardPrice = shards.get(), experiencePrice = experience.get(); // both change as soon as the inputs do
        inputs.removeItem(SHARD_SLOT, shardPrice);
        inputs.removeItem(BOOK_SLOT, 1);
        if (!player.hasInfiniteMaterials()) {
            player.giveExperienceLevels(-experiencePrice);
        }
        player.awardStat(Stats.ENCHANT_ITEM);
        CriteriaTriggers.ENCHANTED_ITEM.trigger(player, book, experiencePrice);
        access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.8f);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8f, 0.7f);
        });
    }

    public static void open(ServerPlayer player, ContainerLevelAccess access) {
        player.openMenu(new SimpleMenuProvider((id, inventory, ignored) -> new RuneAltarMenu(id, inventory, access),
                Component.translatable("block.libri.rune_altar")));
    }

    /** A double click must not collect finished books. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LibriMod.RUNE_ALTAR);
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
