package com.libri.gem;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.jspecify.annotations.Nullable;

/** Runs once in a chunk and lays the veins of every gemstone that belongs to the biomes there. */
public class GemVeins implements Feature {
    public static final GemVeins INSTANCE = new GemVeins();
    public static final MapCodec<GemVeins> CODEC = MapCodec.unit(INSTANCE);
    /** Air, water and other biomes are common at the heights of some stones, so a vein looks for its place several times. */
    private static final int TRIES = 24;

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        boolean placed = false;
        int x = origin.getX() & ~15, z = origin.getZ() & ~15;
        for (Gem gem : Gem.values()) {
            if (gem.fromSky()) continue;
            if (random.nextInt(gem.rank.chunks) != 0) continue;
            for (int i = 0; i < TRIES; i++) {
                BlockPos pos = new BlockPos(x + random.nextInt(16), random.nextIntBetweenInclusive(gem.minY, gem.maxY), z + random.nextInt(16));
                if (oreFor(gem, level.getBlockState(pos)) != null && isHome(gem, level.getBiome(pos))) {
                    vein(level, random, gem, pos);
                    placed = true;
                    break;
                }
            }
        }
        return placed;
    }

    private static boolean isHome(Gem gem, Holder<Biome> biome) {
        return gem.biomes.stream().anyMatch(biome::is);
    }

    private static void vein(WorldGenLevel level, RandomSource random, Gem gem, BlockPos start) {
        int size = random.nextIntBetweenInclusive(gem.rank.minVein, gem.rank.maxVein);
        BlockPos pos = start;
        for (int i = 0, steps = 0; i < size && steps < 16; steps++) {
            Block ore = oreFor(gem, level.getBlockState(pos));
            if (ore != null) {
                level.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
                i++;
            }
            BlockPos next = pos.relative(Direction.getRandom(random));
            if (next.distManhattan(start) <= 2) pos = next;
        }
    }

    /** The ore that replaces this rock, or null. */
    public static @Nullable Block oreFor(Gem gem, BlockState rock) {
        return switch (gem.host) {
            case OVERWORLD -> rock.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) ? ModGems.deepslateOre(gem)
                    : rock.is(BlockTags.STONE_ORE_REPLACEABLES) || rock.is(Blocks.SMOOTH_BASALT) ? ModGems.ore(gem) : null;
            case NETHER -> rock.is(BlockTags.BASE_STONE_NETHER) ? ModGems.ore(gem) : null;
            case END -> rock.is(Blocks.END_STONE) ? ModGems.ore(gem) : null;
            case CRATER, METEORITE -> null;
        };
    }
}
