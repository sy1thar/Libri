package com.libri.meteorite;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A scorched crater with a huge meteorite whose top stands above the rim. The piece covers several chunks that are filled one by one,
 * so every choice depends only on the block position and the seed.
 */
public class MeteoritePiece extends StructurePiece {
    private static final int CRATER = 30;
    private static final int RIM = 5;
    private static final int DEPTH = 13;
    private static final double ROCK = 13;
    private static final int CLEAR_ABOVE = 40;

    private final BlockPos ground;
    private final int seed;

    public MeteoritePiece(BlockPos ground, int seed) {
        super(ModMeteorite.PIECE, 0, new BoundingBox(ground.getX() - CRATER - RIM, ground.getY() - DEPTH - 12, ground.getZ() - CRATER - RIM,
                ground.getX() + CRATER + RIM, ground.getY() + CLEAR_ABOVE, ground.getZ() + CRATER + RIM));
        this.ground = ground;
        this.seed = seed;
    }

    public MeteoritePiece(CompoundTag tag) {
        super(ModMeteorite.PIECE, tag);
        this.ground = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 64), tag.getIntOr("Z", 0));
        this.seed = tag.getIntOr("Seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", ground.getX());
        tag.putInt("Y", ground.getY());
        tag.putInt("Z", ground.getZ());
        tag.putInt("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                column(level, x, z);
            }
        }
    }

    private void column(WorldGenLevel level, int x, int z) {
        double dx = x - ground.getX(), dz = z - ground.getZ();
        double angle = Math.atan2(dz, dx);
        double distance = Math.sqrt(dx * dx + dz * dz) + 1.4 * Math.sin(angle * 3 + seed % 7) + 0.9 * Math.sin(angle * 7 + seed % 5);
        if (distance > CRATER + RIM) return;

        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        boolean flooded = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1 > top;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        if (distance > CRATER) { // the thrown-out earth
            int raise = (int) Math.round(3 * (1 - (distance - CRATER) / RIM) * (0.6 + 0.6 * chance(x, 1, z)));
            for (int y = 1; y <= raise; y++) {
                set(level, pos.set(x, top + y, z), chance(x, top + y, z) < 0.6 ? Blocks.COARSE_DIRT : crust(x, top + y, z));
            }
            if (chance(x, 2, z) < 0.35) {
                set(level, pos.set(x, top, z), Blocks.COARSE_DIRT);
            }
            return;
        }

        double part = distance / CRATER;
        int floor = ground.getY() - (int) Math.round(DEPTH * (1 - part * part));
        if (part > 0.8) { // follow uneven ground at the edge
            double blend = (part - 0.8) / 0.2;
            floor = (int) Math.round(floor * (1 - blend) + top * blend);
        }
        for (int y = floor + 1; y <= Math.max(top, ground.getY()) + CLEAR_ABOVE / 2; y++) {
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

        // splinters that broke off
        double splinter = chance(x, 4, z);
        if (distance > ROCK + 2 && part < 0.85 && splinter < 0.022) {
            int height = 1 + (int) (splinter / 0.022 * 4);
            for (int y = 1; y <= height; y++) set(level, pos.set(x, floor + y, z), ModMeteorite.CRYSTAL);
        }

        int centre = ground.getY() - DEPTH + 9;
        for (int y = centre - 15; y <= centre + 15; y++) {
            double dy = y - centre;
            double radius = ROCK + 0.9 * Math.sin(x * 0.7 + seed % 11) + 0.9 * Math.sin(y * 0.8 + z * 0.4) + 0.7 * Math.sin(z * 0.9 - x * 0.3);
            double r = Math.sqrt(dx * dx + dy * dy * 1.15 + dz * dz);
            if (r < radius) set(level, pos.set(x, y, z), rock(x, y, z, r));
        }
    }

    private Block rock(int x, int y, int z, double r) {
        if (r < 3.5) return ModMeteorite.CRYSTAL;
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

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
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
