package com.libri.gem;

import com.libri.LibriMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Registers the gemstones, their ores and the sockets of gear. */
public final class ModGems {
    public static final DataComponentType<Sockets> SOCKETS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("sockets"),
            new DataComponentType.Builder<Sockets>().persistent(Sockets.CODEC).networkSynchronized(Sockets.STREAM_CODEC).build());

    private static final Map<Gem, GemItem> RAW = new EnumMap<>(Gem.class);
    private static final Map<Gem, GemItem> CUT = new EnumMap<>(Gem.class);
    private static final Map<Gem, GemItem> FLAWLESS = new EnumMap<>(Gem.class);
    private static final Map<Gem, Block> ORES = new EnumMap<>(Gem.class);
    private static final Map<Gem, Block> DEEPSLATE_ORES = new EnumMap<>(Gem.class);
    private static final List<Item> ORE_ITEMS = new ArrayList<>();

    static {
        for (Gem gem : Gem.values()) {
            RAW.put(gem, item("raw_" + gem.id, gem, GemItem.Stage.RAW));
            CUT.put(gem, item(gem.id, gem, GemItem.Stage.CUT));
            FLAWLESS.put(gem, item("flawless_" + gem.id, gem, GemItem.Stage.FLAWLESS));
            ORES.put(gem, switch (gem.host) {
                case OVERWORLD -> ore(gem.id + "_ore", 3, SoundType.STONE, MapColor.STONE);
                case NETHER -> ore(gem.id + "_ore", 3, SoundType.NETHER_ORE, MapColor.NETHER);
                case END -> ore(gem.id + "_ore", 4, SoundType.STONE, MapColor.SAND);
                case CRATER -> ore(gem.id + "_ore", 3, SoundType.BASALT, MapColor.COLOR_BLACK);
                case METEORITE -> ore(gem.id + "_ore", 6, SoundType.DEEPSLATE, MapColor.COLOR_BLACK);
            });
            if (gem.host == Gem.Host.OVERWORLD) {
                DEEPSLATE_ORES.put(gem, ore("deepslate_" + gem.id + "_ore", 4.5f, SoundType.DEEPSLATE, MapColor.DEEPSLATE));
            }
        }
    }

    /** Light of heliodor; it has no item. */
    public static final Block LIGHT = Registry.register(BuiltInRegistries.BLOCK, id("gem_light"), new GemLightBlock(BlockBehaviour.Properties.of()
            .noCollision().noOcclusion().instabreak().replaceable().noLootTable().pushReaction(net.minecraft.world.level.material.PushReaction.POPPED)
            .lightLevel(state -> state.getValue(GemLightBlock.LASTING) ? 13 : 12).setId(ResourceKey.create(Registries.BLOCK, id("gem_light")))));
    /** Nacre in a tool: repair points saved for later. */
    public static final DataComponentType<Integer> RESERVE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("repair_reserve"),
            new DataComponentType.Builder<Integer>().persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    private ModGems() {}

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, id("gem_veins"), GemVeins.CODEC);
        BiomeModifications.addFeature(BiomeSelectors.all(), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, id("gem_veins")));
        GemPerks.register();
        GemMining.register();
    }

    public static GemItem raw(Gem gem) {
        return RAW.get(gem);
    }

    public static GemItem cut(Gem gem) {
        return CUT.get(gem);
    }

    public static GemItem flawless(Gem gem) {
        return FLAWLESS.get(gem);
    }

    public static Block ore(Gem gem) {
        return ORES.get(gem);
    }

    /** The ore inside deepslate; the same as {@link #ore} outside the Overworld. */
    public static Block deepslateOre(Gem gem) {
        return DEEPSLATE_ORES.getOrDefault(gem, ORES.get(gem));
    }

    public static List<Item> oreItems() {
        return List.copyOf(ORE_ITEMS);
    }

    static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, name);
    }

    private static GemItem item(String name, Gem gem, GemItem.Stage stage) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new GemItem(new Item.Properties().setId(key).rarity(gem.rank.rarity), gem, stage));
    }

    private static Block ore(String name, float hardness, SoundType sound, MapColor color) {
        Identifier id = id(name);
        Block block = Registry.register(BuiltInRegistries.BLOCK, id, new DropExperienceBlock(UniformInt.of(3, 7), BlockBehaviour.Properties.of()
                .mapColor(color).requiresCorrectToolForDrops().strength(hardness, 3).sound(sound).setId(ResourceKey.create(Registries.BLOCK, id))));
        ORE_ITEMS.add(Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block,
                new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix())));
        return block;
    }
}
