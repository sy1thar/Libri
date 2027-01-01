package com.libri.meteorite;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public class MeteoriteStructure extends Structure {
    public static final MapCodec<MeteoriteStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(settingsCodec(instance),
            MeteoriteSize.CODEC.optionalFieldOf("size", MeteoriteSize.GREAT).forGetter(structure -> structure.size)).apply(instance, MeteoriteStructure::new));
    static final int BIOME_HEIGHT = 72;
    /** Heights are measured every few blocks; the place moves by up to SEARCH steps and the crater covers SPAN steps to each side. */
    private static final int SEARCH = 5, SPAN = 2;

    public final MeteoriteSize size;

    public MeteoriteStructure(StructureSettings settings, MeteoriteSize size) {
        super(settings);
        this.size = size;
    }

    public static boolean isFarEnough(MeteoriteSize size, ChunkPos chunk) {
        return size == MeteoriteSize.GREAT || Math.hypot(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()) >= size.nearest;
    }

    public static boolean isLand(Holder<Biome> biome) {
        return !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_BEACH);
    }

    /** Looks around for dry and level land, so that the crater does not end up in the sea or on a cliff. */
    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        if (!isFarEnough(size, chunk) || size != MeteoriteSize.GREAT && !isLand(context.biomeResolver().getNoiseBiome(
                QuartPos.fromBlock(chunk.getMiddleBlockX()), QuartPos.fromBlock(BIOME_HEIGHT), QuartPos.fromBlock(chunk.getMiddleBlockZ())))) return Optional.empty();
        int step = size == MeteoriteSize.GREAT ? 14 : (size.crater + SPAN - 1) / SPAN;
        int side = 2 * (SEARCH + SPAN) + 1;
        int startX = context.chunkPos().getMiddleBlockX() - (SEARCH + SPAN) * step;
        int startZ = context.chunkPos().getMiddleBlockZ() - (SEARCH + SPAN) * step;
        int[][] heights = new int[side][side];
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                heights[i][j] = context.chunkGenerator().getFirstOccupiedHeight(startX + i * step, startZ + j * step,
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
                    ground = new BlockPos(startX + i * step, Math.round((float) sum / count), startZ + j * step);
                }
            }
        }
        // small ones leave the place empty rather than hang on a cliff or drown
        if (size != MeteoriteSize.GREAT && best > size.crater + 4) return Optional.empty();
        BlockPos place = ground;
        int seed = context.random().nextInt();
        return Optional.of(new GenerationStub(place, builder -> builder.addPiece(new MeteoritePiece(place, size, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModMeteorite.STRUCTURE;
    }
}
