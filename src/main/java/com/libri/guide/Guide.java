package com.libri.guide;

import com.libri.LibriMod;
import com.libri.artifact.ModArtifacts;
import com.libri.gem.Gem;
import com.libri.gem.ModGems;
import com.libri.meteorite.ModMeteorite;
import com.libri.network.ModNetworking;
import com.libri.savage.ModSavages;
import com.libri.savage.SavageKind;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * The Book of Libri: its item and its table of contents. A page is opened by an advancement of the mod, so the book
 * keeps no progress of its own. The enchantments section is made by the client from the alchemy recipes.
 */
public final class Guide {
    public enum Section {
        GUIDES, CHARMS, UPGRADES, GEMS, LORE, BESTIARY;

        public String key() {
            return "guide.libri.section." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * @param title  translation key of the heading
     * @param unlock path of the advancement that opens the page, or null when it is always open
     * @param grid   nine items of a crafting recipe (null is an empty cell) that makes the icon, or an empty list
     * @param savage the creature of a bestiary page, otherwise null
     * @param gem    the stone of a gemstone page, otherwise null
     */
    public record Entry(Section section, String id, String title, Item icon, @Nullable String unlock, List<Item> grid, @Nullable SavageKind savage, @Nullable Gem gem) {
        public boolean isOpen(Set<String> done) {
            return unlock == null || done.contains(unlock);
        }

        /** Whether the player already knows the numbers and the tale of the creature. */
        public boolean isSlain(Set<String> done) {
            return savage != null && done.contains("book/slain_" + savage.id);
        }

        public String text() {
            return "guide.libri." + id + ".text";
        }

        /** What to do to open the page. */
        public String hint() {
            return "guide.libri.hint." + (savage != null ? "meet" : unlock);
        }
    }

    /** The advancement that opens the enchantments. */
    public static final String CHARMS_UNLOCK = "alchemy_table";

    private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "guide"));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
            new GuideItem(new Item.Properties().setId(ITEM_KEY).stacksTo(1).rarity(Rarity.UNCOMMON)));

    private static List<Entry> entries;

    private Guide() {}

    /** Loads the class, which registers the item. */
    public static void register() {}

    public static List<Entry> entries() {
        if (entries == null) {
            entries = List.copyOf(create());
        }
        return entries;
    }

    private static List<Entry> create() {
        List<Entry> list = new ArrayList<>();
        Item amethyst = Items.AMETHYST_SHARD, book = Items.BOOK, gold = Items.GOLD_INGOT, planks = Items.OAK_PLANKS;
        Item bricks = Items.STONE_BRICKS, shard = LibriMod.ACHERONITE, diamond = Items.DIAMOND, obsidian = Items.OBSIDIAN;
        Item leather = Items.LEATHER, chest = Items.CHEST, iron = Items.IRON_INGOT;

        page(list, Section.GUIDES, "start", ITEM, null);
        recipe(list, Section.GUIDES, LibriMod.ALCHEMY_TABLE_ITEM, null, amethyst, book, amethyst, gold, planks, gold, planks, null, planks);
        page(list, Section.GUIDES, "books", Items.ENCHANTED_BOOK, "alchemy_table");
        recipe(list, Section.GUIDES, LibriMod.FORGE_ITEM, null, bricks, Items.ANVIL, bricks, bricks, Items.BLAST_FURNACE, bricks, bricks, bricks, bricks);
        page(list, Section.GUIDES, "artifacts", ModArtifacts.TIDE_RING, null);
        page(list, Section.GUIDES, "night", Items.IRON_SWORD, null);
        page(list, Section.GUIDES, "search", Items.COMPASS, "acheronite");

        recipe(list, Section.UPGRADES, ModArtifacts.WANDERER_BELT, null, leather, leather, leather, chest, gold, chest, leather, leather, leather);
        recipe(list, Section.UPGRADES, ModArtifacts.GUARD_BELT, "belt", iron, iron, iron, diamond, ModArtifacts.WANDERER_BELT, diamond, iron, iron, iron);
        recipe(list, Section.UPGRADES, ModArtifacts.KEEPER_BELT, "guard_belt", Items.GOLD_BLOCK, Items.EMERALD_BLOCK, Items.GOLD_BLOCK,
                Items.AMETHYST_BLOCK, ModArtifacts.GUARD_BELT, Items.AMETHYST_BLOCK, Items.GOLD_BLOCK, Items.NETHERITE_INGOT, Items.GOLD_BLOCK);
        recipe(list, Section.UPGRADES, LibriMod.RUNE_ALTAR_ITEM, "acheronite", shard, book, shard, diamond, obsidian, diamond, obsidian, obsidian, obsidian);
        page(list, Section.UPGRADES, "levels", Items.EXPERIENCE_BOTTLE, "rune_altar");

        page(list, Section.GEMS, "stones", ModGems.raw(Gem.OPAL), null);
        page(list, Section.GEMS, "sockets", LibriMod.FORGE_ITEM, "forge");
        for (Gem gem : Gem.values()) {
            list.add(new Entry(Section.GEMS, gem.id, "item.libri." + gem.id, ModGems.cut(gem), "book/gem_" + gem.id, List.of(), null, gem));
        }

        page(list, Section.LORE, "keeper", ITEM, null);
        page(list, Section.LORE, "infected", Items.BONE, "savage");
        page(list, Section.LORE, "soul_shard", shard, "acheronite");
        page(list, Section.LORE, "sky_stone", ModMeteorite.CRYSTAL_ITEM, "meteorite");
        page(list, Section.LORE, "relics", ModArtifacts.MOON_PENDANT, "first_artifact");
        page(list, Section.LORE, "banished", ModArtifacts.ANGEL_RING, "angel_ring");

        for (SavageKind kind : SavageKind.values()) {
            list.add(new Entry(Section.BESTIARY, kind.entityName(), "entity.libri." + kind.entityName(),
                    ModSavages.SPAWN_EGGS.get(kind), "book/met_" + kind.id, List.of(), kind, null));
        }
        return list;
    }

    private static void page(List<Entry> list, Section section, String id, ItemLike icon, @Nullable String unlock) {
        list.add(new Entry(section, id, "guide.libri." + id, icon.asItem(), unlock, List.of(), null, null));
    }

    private static void recipe(List<Entry> list, Section section, Item result, @Nullable String unlock, Item... grid) {
        String id = BuiltInRegistries.ITEM.getKey(result).getPath();
        list.add(new Entry(section, id, result.getDescriptionId(), result, unlock, Arrays.asList(grid), null, null));
    }

    /** Paths of the mod's advancements this player has completed, the hidden ones included. */
    public static Set<String> progress(ServerPlayer player) {
        Set<String> done = new java.util.HashSet<>();
        for (var advancement : player.level().getServer().getAdvancements().getAllAdvancements()) {
            if (advancement.id().getNamespace().equals(LibriMod.MOD_ID) && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                done.add(advancement.id().getPath());
            }
        }
        return done;
    }

    public static void open(ServerPlayer player) {
        ServerPlayNetworking.send(player, new ModNetworking.OpenGuidePayload(List.copyOf(progress(player))));
    }
}
