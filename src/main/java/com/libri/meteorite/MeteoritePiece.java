package com.libri.meteorite;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A meteorite that fell before the world began; {@link Crater} builds it. */
public class MeteoritePiece extends StructurePiece {
    private final BlockPos ground;
    private final MeteoriteSize size;
    private final int seed;
    private final Crater crater;

    public MeteoritePiece(BlockPos ground, MeteoriteSize size, int seed) {
        super(ModMeteorite.PIECE, 0, new BoundingBox(ground.getX() - size.crater - size.rim, ground.getY() - Crater.bottom(size), ground.getZ() - size.crater - size.rim,
                ground.getX() + size.crater + size.rim, ground.getY() + size.crater + 10, ground.getZ() + size.crater + size.rim));
        this.ground = ground;
        this.size = size;
        this.seed = seed;
        this.crater = new Crater(ground, size, seed, false);
    }

    public MeteoritePiece(CompoundTag tag) {
        super(ModMeteorite.PIECE, tag);
        this.ground = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 64), tag.getIntOr("Z", 0));
        // worlds made before 1.17.0 know only the great one
        this.size = tag.read("Size", MeteoriteSize.CODEC).orElse(MeteoriteSize.GREAT);
        this.seed = tag.getIntOr("Seed", 0);
        this.crater = new Crater(ground, size, seed, false);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", ground.getX());
        tag.putInt("Y", ground.getY());
        tag.putInt("Z", ground.getZ());
        tag.store("Size", MeteoriteSize.CODEC, size);
        tag.putInt("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        crater.fill(level, box.minX(), box.minZ(), box.maxX(), box.maxZ());
    }
}
