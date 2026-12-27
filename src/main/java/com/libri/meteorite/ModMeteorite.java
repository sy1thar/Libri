package com.libri.meteorite;

import com.libri.LibriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** The single meteorite of the world: its blocks, its structure and its place. */
public final class ModMeteorite {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "meteorite");
    public static final ResourceKey<StructureSet> STRUCTURE_SET = ResourceKey.create(Registries.STRUCTURE_SET, ID);

    public static final Block METEORITE = block("meteorite", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(6, 9).sound(SoundType.DEEPSLATE));
    public static final Block CRYSTAL = block("meteor_crystal", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(3, 6).sound(SoundType.AMETHYST).lightLevel(state -> 9));
    public static final Item METEORITE_ITEM = item("meteorite", METEORITE);
    public static final Item CRYSTAL_ITEM = item("meteor_crystal", CRYSTAL);

    public static final StructureType<MeteoriteStructure> STRUCTURE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, ID, () -> MeteoriteStructure.CODEC);
    public static final StructurePieceType PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, ID, (context, tag) -> new MeteoritePiece(tag));

    private static final Map<ServerLevel, Optional<BlockPos>> PLACES = new WeakHashMap<>();

    private ModMeteorite() {}

    /** Loads the class, which registers everything above. */
    public static void register() {}

    /** Where the meteorite lies (y is meaningless), or null when this world has none. */
    public static @Nullable BlockPos find(ServerLevel level) {
        return PLACES.computeIfAbsent(level, ModMeteorite::locate).orElse(null);
    }

    private static Optional<BlockPos> locate(ServerLevel level) {
        var state = level.getChunkSource().getGeneratorState();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (set.is(STRUCTURE_SET) && set.value().placement() instanceof ConcentricRingsStructurePlacement rings) {
                List<ChunkPos> places = state.getRingPositionsFor(rings);
                if (places != null && !places.isEmpty()) {
                    return Optional.of(places.getFirst().getMiddleBlockPosition(0));
                }
            }
        }
        return Optional.empty();
    }

    private static Block block(String name, BlockBehaviour.Properties properties) {
        Identifier id = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, name);
        return Registry.register(BuiltInRegistries.BLOCK, id, new Block(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
    }

    private static Item item(String name, Block block) {
        Identifier id = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, name);
        return Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block,
                new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
    }
}
