package com.libri.meteorite;

import com.libri.gem.Gem;
import com.libri.gem.GemVeins;
import com.libri.gem.ModGems;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

/**
 * A scorched crater with a meteorite whose top stands above the rim. During the generation of the world it is filled chunk by chunk,
 * so every choice depends only on the block position and the seed.
 */
final class Crater {
    private static final int CLEAR_ABOVE = 20;
    private static final int STAR_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final BlockPos ground;
    private final MeteoriteSize size;
    private final int seed;
    /** True for a star that falls into a world where trees already grow. */
    private final boolean falling;
    private final int centre;
    private final double scale;
    /** Columns with tektite in the crust, and places of the other two ores. */
    private final Map<Long, Gem> crustOres = new HashMap<>();
    private final Map<BlockPos, Gem> deepOres = new HashMap<>();

    Crater(BlockPos ground, MeteoriteSize size, int seed, boolean falling) {
        this.ground = ground;
        this.size = size;
        this.seed = seed;
        this.falling = falling;
        this.centre = ground.getY() - size.depth + (int) Math.round(size.rock * 0.7);
        this.scale = size.rock / MeteoriteSize.GREAT.rock;
        chooseOres();
    }

    /** How far below the ground the lowest ore may lie. */
    static int bottom(MeteoriteSize size) {
        return size.depth + 12;
    }

    private void chooseOres() {
        RandomSource random = RandomSource.create(seed);
        int tektite = size.tektite, alexandrite = size.alexandrite, moissanite = size.moissanite;
        switch (size) {
            case GREAT -> moissanite += random.nextInt(2);
            case ORDINARY -> moissanite += random.nextInt(3) == 0 ? 1 : 0;
            case SHARD -> tektite += random.nextInt(5) < 2 ? 1 + random.nextInt(2) : 0;
        }
        for (int i = 0; i < tektite; i++) {
            double angle = random.nextDouble() * Math.PI * 2, radius = size.rock + 1.5 + random.nextDouble() * (size.crater * 0.75 - size.rock - 1.5);
            crustOres.put(column(ground.getX() + (int) Math.round(Math.cos(angle) * radius), ground.getZ() + (int) Math.round(Math.sin(angle) * radius)), Gem.TEKTITE);
        }
        for (int i = 0; i < alexandrite; i++) {
            double angle = random.nextDouble() * Math.PI * 2, radius = random.nextDouble() * size.rock * 0.8;
            deepOres.put(new BlockPos(ground.getX() + (int) (Math.cos(angle) * radius), centre - (int) Math.ceil(size.rock) - 3 - random.nextInt(3),
                    ground.getZ() + (int) (Math.sin(angle) * radius)), Gem.ALEXANDRITE);
        }
        for (int i = 0, reach = (int) (size.rock * 0.2); deepOres.size() < alexandrite + moissanite && i < 200; i++) {
            deepOres.putIfAbsent(new BlockPos(ground.getX() + random.nextInt(2 * reach + 1) - reach, centre + random.nextInt(2 * reach + 1) - reach,
                    ground.getZ() + random.nextInt(2 * reach + 1) - reach), Gem.MOISSANITE);
        }
    }

    private static long column(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }

    void fill(WorldGenLevel level, int minX, int minZ, int maxX, int maxZ) {
        int reach = size.crater + size.rim;
        for (int x = Math.max(minX, ground.getX() - reach); x <= Math.min(maxX, ground.getX() + reach); x++) {
            for (int z = Math.max(minZ, ground.getZ() - reach); z <= Math.min(maxZ, ground.getZ() + reach); z++) {
                column(level, x, z);
            }
        }
    }

    /** The highest block of the land; trees and grass do not count. */
    static int top(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        while (pos.getY() > level.getMinY()) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.isSolid() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) break;
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    private void column(WorldGenLevel level, int x, int z) {
        double dx = x - ground.getX(), dz = z - ground.getZ();
        double angle = Math.atan2(dz, dx), uneven = size.crater / 30.0;
        double distance = Math.sqrt(dx * dx + dz * dz) + uneven * (1.4 * Math.sin(angle * 3 + seed % 7) + 0.9 * Math.sin(angle * 7 + seed % 5));
        if (distance > size.crater + size.rim) return;

        int top = falling ? top(level, x, z) : level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        boolean flooded = !falling && level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1 > top;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        if (distance > size.crater) { // the thrown-out earth
            double height = Math.min(3, 1 + size.crater / 15.0);
            int raise = (int) Math.round(height * (1 - (distance - size.crater) / size.rim) * (0.6 + 0.6 * chance(x, 1, z)));
            for (int y = 1; y <= raise; y++) {
                set(level, pos.set(x, top + y, z), chance(x, top + y, z) < 0.6 ? Blocks.COARSE_DIRT : crust(x, top + y, z));
            }
            if (chance(x, 2, z) < 0.35) {
                set(level, pos.set(x, top, z), Blocks.COARSE_DIRT);
            }
            return;
        }

        double part = distance / size.crater;
        int floor = ground.getY() - (int) Math.round(size.depth * (1 - part * part));
        if (part > 0.8) { // follow uneven ground at the edge
            double blend = (part - 0.8) / 0.2;
            floor = (int) Math.round(floor * (1 - blend) + top * blend);
        }
        for (int y = floor + 1; y <= Math.max(top, ground.getY()) + (falling ? 2 * CLEAR_ABOVE : CLEAR_ABOVE); y++) {
            pos.set(x, y, z);
            if (!level.getBlockState(pos).isAir()) {
                set(level, pos, flooded && y < level.getSeaLevel() ? Blocks.WATER : Blocks.AIR);
            }
        }
        for (int y = Math.min(floor, top + 1) - 3; y <= floor; y++) {
            if (y < floor - 3 || y > floor - 1 - (int) (2 * chance(x, 3, z)) || level.getBlockState(pos.set(x, y, z)).isAir()) {
                set(level, pos.set(x, y, z), crust(x, y, z));
            }
        }
        Gem ore = crustOres.get(column(x, z));
        if (ore != null) set(level, pos.set(x, floor, z), ModGems.ore(ore));

        // splinters that broke off
        double splinter = chance(x, 4, z);
        if (ore == null && distance > size.rock + 2 * Math.min(1, scale * 2) && part < 0.85 && splinter < 0.022) {
            int height = 1 + (int) (splinter / 0.022 * Math.max(1.5, 4 * uneven));
            for (int y = 1; y <= height; y++) set(level, pos.set(x, floor + y, z), ModMeteorite.CRYSTAL);
        }

        int reach = (int) Math.ceil(size.rock) + 2;
        double bumps = 0.9 * Math.sin(x * 0.7 + seed % 11) + 0.7 * Math.sin(z * 0.9 - x * 0.3);
        for (int y = centre - reach; y <= centre + reach; y++) {
            double dy = y - centre;
            double radius = size.rock + Math.max(0.35, scale) * (bumps + 0.9 * Math.sin(y * 0.8 + z * 0.4));
            double r = Math.sqrt(dx * dx + dy * dy * 1.15 + dz * dz);
            if (r < radius) set(level, pos.set(x, y, z), rock(x, y, z, r));
        }
        deepOres.forEach((place, gem) -> {
            if (place.getX() != x || place.getZ() != z) return;
            Block block = gem == Gem.ALEXANDRITE ? GemVeins.oreFor(gem, level.getBlockState(place)) : ModGems.ore(gem);
            set(level, place, block != null ? block : place.getY() < 0 ? ModGems.deepslateOre(gem) : ModGems.ore(gem));
        });
    }

    private Block rock(int x, int y, int z, double r) {
        if (r < 3.5 * scale) return ModMeteorite.CRYSTAL;
        // veins run from the core to the surface
        double vein = Math.abs(Math.sin(x * 0.45 + y * 0.3) + Math.sin(z * 0.5 - y * 0.35 + seed % 13));
        if (vein < 0.13) return ModMeteorite.CRYSTAL;
        double roll = chance(x, y, z);
        return roll < 0.05 ? Blocks.CRYING_OBSIDIAN : roll < 0.12 ? Blocks.OBSIDIAN : roll < 0.16 ? Blocks.MAGMA_BLOCK : ModMeteorite.METEORITE;
    }

    private Block crust(int x, int y, int z) {
        double roll = chance(x, y, z);
        return roll < 0.45 ? Blocks.BLACKSTONE : roll < 0.75 ? Blocks.SMOOTH_BASALT : roll < 0.84 ? Blocks.MAGMA_BLOCK : roll < 0.9 ? ModMeteorite.METEORITE : Blocks.TUFF;
    }

    private void set(WorldGenLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        level.setBlock(pos, state, falling ? STAR_FLAGS : Block.UPDATE_CLIENTS);
        if (!state.getFluidState().isEmpty()) {
            level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
        }
    }

    /** Pseudo-random number in [0, 1) that belongs to a position. */
    private double chance(int x, int y, int z) {
        long hash = x * 341873128712L + y * 132897987541L + z * 42317861L + seed;
        hash = (hash ^ (hash >>> 30)) * 0xbf58476d1ce4e5b9L;
        hash = (hash ^ (hash >>> 27)) * 0x94d049bb133111ebL;
        return ((hash ^ (hash >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
