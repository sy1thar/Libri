package com.libri.artifact;

import com.libri.LibriMod;
import com.libri.item.ArtifactItem;
import com.libri.item.BeltItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModArtifacts {
    private static final List<Item> ARTIFACTS = new ArrayList<>();
    private static final List<Item> BELTS = new ArrayList<>();

    public static final Item ANGEL_RING = artifact("angel_ring", ArtifactSlotType.RING, Rarity.EPIC);
    public static final Item SALAMANDER_RING = artifact("salamander_ring", ArtifactSlotType.RING, Rarity.RARE);
    public static final Item TIDE_RING = artifact("tide_ring", ArtifactSlotType.RING, Rarity.RARE);
    public static final Item BLOOD_RING = artifact("blood_ring", ArtifactSlotType.RING, Rarity.RARE);
    public static final Item DRAGON_NECKLACE = artifact("dragon_necklace", ArtifactSlotType.NECKLACE, Rarity.RARE);
    public static final Item WOLF_NECKLACE = artifact("wolf_necklace", ArtifactSlotType.NECKLACE, Rarity.RARE);
    public static final Item PHOENIX_PENDANT = artifact("phoenix_pendant", ArtifactSlotType.PENDANT, Rarity.RARE);
    public static final Item MOON_PENDANT = artifact("moon_pendant", ArtifactSlotType.PENDANT, Rarity.RARE);
    public static final Item STAR_PENDANT = artifact("star_pendant", ArtifactSlotType.PENDANT, Rarity.RARE);
    public static final Item TITAN_BRACELET = artifact("titan_bracelet", ArtifactSlotType.BRACELET, Rarity.RARE);
    public static final Item THUNDER_BRACELET = artifact("thunder_bracelet", ArtifactSlotType.BRACELET, Rarity.RARE);
    public static final Item MINER_BRACELET = artifact("miner_bracelet", ArtifactSlotType.BRACELET, Rarity.RARE);
    public static final Item CLOVER_CHARM = artifact("clover_charm", ArtifactSlotType.CHARM, Rarity.RARE);
    public static final Item ABYSS_EYE = artifact("abyss_eye", ArtifactSlotType.CHARM, Rarity.RARE);
    public static final Item ALCHEMIST_HOURGLASS = artifact("alchemist_hourglass", ArtifactSlotType.CHARM, Rarity.RARE);

    public static final Item WANDERER_BELT = belt("wanderer_belt", 1, Rarity.UNCOMMON);
    public static final Item GUARD_BELT = belt("guard_belt", 2, Rarity.RARE);
    public static final Item KEEPER_BELT = belt("keeper_belt", 3, Rarity.EPIC);

    private ModArtifacts() {}

    /** Loads the class, which registers every item. */
    public static void register() {}

    /** Every artifact, the Angel Ring first. */
    public static List<Item> artifacts() {
        return List.copyOf(ARTIFACTS);
    }

    public static List<Item> belts() {
        return List.copyOf(BELTS);
    }

    private static Item artifact(String name, ArtifactSlotType type, Rarity rarity) {
        Item item = register(name, rarity, properties -> new ArtifactItem(properties, type));
        ARTIFACTS.add(item);
        return item;
    }

    private static Item belt(String name, int columns, Rarity rarity) {
        Item item = register(name, rarity, properties -> new BeltItem(properties, columns * ArtifactContainer.SLOTS_PER_COLUMN));
        BELTS.add(item);
        return item;
    }

    private static Item register(String name, Rarity rarity, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key,
                factory.apply(new Item.Properties().setId(key).stacksTo(1).rarity(rarity)));
    }
}
