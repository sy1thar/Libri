package com.libri.meteorite;

import com.libri.LibriMod;
import com.libri.gem.Gem;
import com.libri.gem.GemKind;
import com.libri.gem.GemPerks;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;

/** Blocks and structures of the meteorites; {@link Meteorites} finds them in a world. */
public final class ModMeteorite {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "meteorite");
    public static final ResourceKey<StructureSet> STRUCTURE_SET = ResourceKey.create(Registries.STRUCTURE_SET, ID);
    /** Ordinary meteorites that lie around the great one. */
    public static final ResourceKey<StructureSet> CLUSTER_SET = ResourceKey.create(Registries.STRUCTURE_SET, Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "meteorite_cluster"));

    public static final Block METEORITE = block("meteorite", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(6, 9).sound(SoundType.DEEPSLATE));
    public static final Block CRYSTAL = block("meteor_crystal", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(3, 6).sound(SoundType.AMETHYST).lightLevel(state -> 9));
    public static final Item METEORITE_ITEM = item("meteorite", METEORITE);
    public static final Item CRYSTAL_ITEM = item("meteor_crystal", CRYSTAL);

    public static final StructureType<MeteoriteStructure> STRUCTURE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, ID, () -> MeteoriteStructure.CODEC);
    public static final StructurePieceType PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, ID, (context, tag) -> new MeteoritePiece(tag));

    private ModMeteorite() {}

    public static void register() {
        StarFall.register();
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
            if (state.is(CRYSTAL) && level instanceof ServerLevel server && !player.hasInfiniteMaterials() && player.hasCorrectToolForDrops(state)) moreCrystals(server, player, pos, state);
        });
    }

    /** A star that has just fallen gives twice as much, and so does tektite in the tool. */
    private static void moreCrystals(ServerLevel level, Player player, BlockPos pos, BlockState state) {
        float more = (StarFall.isHot(level, pos) ? 1 : 0) + GemPerks.power(player.getMainHandItem(), Gem.TEKTITE, GemKind.TOOL);
        int copies = (int) more + (level.getRandom().nextFloat() < more - (int) more ? 1 : 0);
        for (int i = 0; i < copies; i++) Block.dropResources(state, level, pos, null, player, player.getMainHandItem());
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
