package com.libri.meteorite;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public class MeteoriteStructure extends Structure {
    public static final MapCodec<MeteoriteStructure> CODEC = simpleCodec(MeteoriteStructure::new);
    /** Heights are measured every STEP blocks; the place moves by up to SEARCH steps and the crater covers SPAN steps to each side. */
    private static final int STEP = 14, SEARCH = 5, SPAN = 2;

    public MeteoriteStructure(StructureSettings settings) {
        super(settings);
    }

    /** Looks around for dry and level land, so that the crater does not end up in the sea or on a cliff. */
    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int side = 2 * (SEARCH + SPAN) + 1;
        int startX = context.chunkPos().getMiddleBlockX() - (SEARCH + SPAN) * STEP;
        int startZ = context.chunkPos().getMiddleBlockZ() - (SEARCH + SPAN) * STEP;
        int[][] heights = new int[side][side];
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                heights[i][j] = context.chunkGenerator().getFirstOccupiedHeight(startX + i * STEP, startZ + j * STEP,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            }
        }
        double best = Double.MAX_VALUE;
        BlockPos ground = BlockPos.ZERO;
        for (int i = SPAN; i < side - SPAN; i++) {
            for (int j = SPAN; j < side - SPAN; j++) {
                int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, sum = 0, flooded = 0;
                for (int di = -SPAN; di <= SPAN; di++) {
                    for (int dj = -SPAN; dj <= SPAN; dj++) {
                        int height = heights[i + di][j + dj];
                        low = Math.min(low, height);
                        high = Math.max(high, height);
                        sum += height;
                        if (height < context.chunkGenerator().getSeaLevel() - 1) flooded++;
                    }
                }
                double score = high - low + flooded * 20 + 0.5 * Math.hypot(i - SEARCH - SPAN, j - SEARCH - SPAN);
                if (score < best) {
                    best = score;
                    int count = (2 * SPAN + 1) * (2 * SPAN + 1);
                    ground = new BlockPos(startX + i * STEP, Math.round((float) sum / count), startZ + j * STEP);
                }
            }
        }
        BlockPos place = ground;
        int seed = context.random().nextInt();
        return Optional.of(new GenerationStub(place, builder -> builder.addPiece(new MeteoritePiece(place, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModMeteorite.STRUCTURE;
    }
}
