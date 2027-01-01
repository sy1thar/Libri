package com.libri.meteorite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Knows where all meteorites of a world lie, without generating the land around them. */
public final class Meteorites {
    /** The height means nothing until the chunk is loaded. */
    public record Found(MeteoriteSize size, BlockPos pos) {
        public double distance(BlockPos from) {
            return Math.hypot(pos.getX() - from.getX(), pos.getZ() - from.getZ());
        }
    }

    private record Candidate(MeteoriteSize size, ChunkPos chunk, Structure structure, @Nullable RandomSpreadStructurePlacement spread) {
        double distance(BlockPos from) {
            return Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
        }
    }

    private static final class Known {
        final List<Candidate> fixed = new ArrayList<>();
        final List<StructureSet> spread = new ArrayList<>();
        final Map<Long, Boolean> exists = new HashMap<>();
    }

    private static final Map<ServerLevel, Known> WORLDS = new WeakHashMap<>();

    private Meteorites() {}

    /** The great meteorite, or null when this world has none. */
    public static @Nullable BlockPos great(ServerLevel level) {
        for (Candidate candidate : known(level).fixed) {
            if (candidate.size == MeteoriteSize.GREAT) return candidate.chunk.getMiddleBlockPosition(0);
        }
        return null;
    }

    /** The cluster of ordinary meteorites around the great one. */
    public static List<ChunkPos> cluster(ServerLevel level) {
        return known(level).fixed.stream().filter(candidate -> candidate.size == MeteoriteSize.ORDINARY).map(Candidate::chunk).toList();
    }

    public static @Nullable Found nearest(ServerLevel level, BlockPos from, int range) {
        Found star = StarFall.stars(level).stream().map(StarFall.Star::found).filter(found -> found.distance(from) <= range)
                .min(Comparator.comparingDouble(found -> found.distance(from))).orElse(null);
        // whether a place really holds a meteorite is slow to find out, so the nearest ones go first
        for (Candidate candidate : candidates(level, from, null, range)) {
            if (star != null && star.distance(from) < candidate.distance(from)) return star;
            if (exists(level, candidate)) return found(level, candidate);
        }
        return star;
    }

    /** The meteorites that savages feel at this place. */
    public static List<Found> calling(ServerLevel level, BlockPos from) {
        List<Found> list = new ArrayList<>();
        for (StarFall.Star star : StarFall.stars(level)) {
            if (star.found().distance(from) < star.size().influence) list.add(star.found());
        }
        for (MeteoriteSize size : MeteoriteSize.values()) {
            for (Candidate candidate : candidates(level, from, size, size.influence)) {
                if (exists(level, candidate)) list.add(new Found(size, candidate.chunk.getMiddleBlockPosition(0)));
            }
        }
        return list;
    }

    private static List<Candidate> candidates(ServerLevel level, BlockPos from, @Nullable MeteoriteSize only, int range) {
        List<Candidate> list = new ArrayList<>();
        Known known = known(level);
        for (Candidate candidate : known.fixed) {
            if ((only == null || candidate.size == only) && candidate.distance(from) < range) list.add(candidate);
        }
        ChunkPos centre = ChunkPos.containing(from);
        for (StructureSet set : known.spread) {
            Structure structure = set.structures().getFirst().structure().value();
            MeteoriteSize size = ((MeteoriteStructure) structure).size;
            if (only != null && size != only) continue;
            var placement = (RandomSpreadStructurePlacement) set.placement();
            int cells = range / 16 / placement.spacing() + 1;
            for (int i = -cells; i <= cells; i++) {
                for (int j = -cells; j <= cells; j++) {
                    ChunkPos chunk = placement.getPotentialStructureChunk(level.getChunkSource().getGeneratorState().getLevelSeed(),
                            centre.x() + i * placement.spacing(), centre.z() + j * placement.spacing());
                    Candidate candidate = new Candidate(size, chunk, structure, placement);
                    if (candidate.distance(from) < range && MeteoriteStructure.isFarEnough(size, chunk)) list.add(candidate);
                }
            }
        }
        list.sort(Comparator.comparingDouble(candidate -> candidate.distance(from)));
        return list;
    }

    /** Sea and steep slopes stay empty, and so does the land that was generated before these meteorites came to the mod. */
    private static boolean exists(ServerLevel level, Candidate candidate) {
        if (candidate.size == MeteoriteSize.GREAT) return true;
        long key = candidate.chunk.pack() * 31 + candidate.size.ordinal();
        return known(level).exists.computeIfAbsent(key, k -> {
            var placement = candidate.spread != null ? candidate.spread : clusterPlacement(level);
            return placement != null && level.structureManager().checkStructurePresence(candidate.chunk, candidate.structure, placement, false) != StructureCheckResult.START_NOT_PRESENT;
        });
    }

    private static net.minecraft.world.level.levelgen.structure.placement.@Nullable StructurePlacement clusterPlacement(ServerLevel level) {
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (set.is(ModMeteorite.CLUSTER_SET)) return set.value().placement();
        }
        return null;
    }

    /** A meteorite looks for level ground near its chunk; where exactly it stands is known once the chunk is loaded. */
    private static Found found(ServerLevel level, Candidate candidate) {
        var chunk = level.getChunkSource().getChunkNow(candidate.chunk.x(), candidate.chunk.z());
        var start = chunk == null ? null : chunk.getStartForStructure(candidate.structure);
        return new Found(candidate.size, start != null && start.isValid() ? start.getBoundingBox().getCenter() : candidate.chunk.getMiddleBlockPosition(0));
    }

    private static Known known(ServerLevel level) {
        return WORLDS.computeIfAbsent(level, Meteorites::read);
    }

    private static Known read(ServerLevel level) {
        Known known = new Known();
        if (level.dimension() != Level.OVERWORLD || !level.structureManager().shouldGenerateStructures()) return known;
        var state = level.getChunkSource().getGeneratorState();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (set.value().structures().isEmpty() || !(set.value().structures().getFirst().structure().value() instanceof MeteoriteStructure structure)) continue;
            if (set.value().placement() instanceof ConcentricRingsStructurePlacement rings) {
                List<ChunkPos> places = state.getRingPositionsFor(rings);
                if (places != null) places.forEach(chunk -> known.fixed.add(new Candidate(structure.size, chunk, structure, null)));
            } else if (set.value().placement() instanceof RandomSpreadStructurePlacement) {
                known.spread.add(set.value());
            }
        }
        return known;
    }
}
