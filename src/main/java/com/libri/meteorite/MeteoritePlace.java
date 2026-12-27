package com.libri.meteorite;

import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;

/**
 * Chooses the chunk of the meteorite from the world seed. The game would pick a random point and look for a suitable
 * biome only a hundred blocks around, which often leaves it in the middle of an ocean.
 */
public final class MeteoritePlace {
    public static final int NEAREST = 1700;
    public static final int FARTHEST = 3500;
    private static final int TRIES = 600;
    private static final int[] CHECK_RADII = {48, 96};
    private static final int CHECK_POINTS = 8;
    private static final int HEIGHT = 72;

    private MeteoritePlace() {}

    /** The first random place with land all around it, or the best one found when the world is mostly water. */
    public static ChunkPos choose(long seed, HolderSet<Biome> lands, BiomeResolver biomes) {
        RandomSource random = RandomSource.create(seed ^ 0x6c696272696d6574L);
        ChunkPos best = null;
        int bestLand = -1;
        int all = 1 + CHECK_RADII.length * CHECK_POINTS;
        for (int i = 0; i < TRIES && bestLand < all; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = NEAREST + random.nextDouble() * (FARTHEST - NEAREST);
            int x = (int) (Math.cos(angle) * distance), z = (int) (Math.sin(angle) * distance);
            int land = land(lands, biomes, x, z);
            if (land > bestLand) {
                bestLand = land;
                best = new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
            }
        }
        return best;
    }

    private static int land(HolderSet<Biome> lands, BiomeResolver biomes, int x, int z) {
        if (!isLand(lands, biomes, x, z)) return 0;
        int count = 1;
        for (int radius : CHECK_RADII) {
            for (int i = 0; i < CHECK_POINTS; i++) {
                double angle = i * Math.PI * 2 / CHECK_POINTS;
                if (isLand(lands, biomes, x + (int) (Math.cos(angle) * radius), z + (int) (Math.sin(angle) * radius))) count++;
            }
        }
        return count;
    }

    private static boolean isLand(HolderSet<Biome> lands, BiomeResolver biomes, int x, int z) {
        return lands.contains(biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(HEIGHT), QuartPos.fromBlock(z)));
    }
}
