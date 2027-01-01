package com.libri.savage;

import com.libri.meteorite.MeteoriteSize;
import com.libri.meteorite.Meteorites;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.libri.savage.SavageKind.*;

/**
 * Sends groups of savages to players. The closer a meteorite, the larger the groups and the more often they come;
 * far away they appear only at night. A group never has fewer than seven members.
 */
public final class SavageGroups {
    public static final int MINIMUM = 7;

    private static final int CHECK_TICKS = 20;
    private static final int FAR_SECONDS = 400;
    private static final int NEAR_SECONDS = 60;
    /** Whom a group consists of, in the order of joining; repeated for larger groups. */
    private static final SavageKind[] ORDER = {CLUB, SWORD, SMALL, SHIELD, SMALL, CLUB, SWORD, CLUB, SMALL, SWORD, SHIELD, SMALL};

    private SavageGroups() {}

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(SavageGroups::tick);
    }

    /** The meteorite that decides about a place. Several meteorites do not add up: the one that calls louder counts. */
    public record Call(MeteoriteSize size, double distance) {
        /** Nothing is near. */
        public static final Call NONE = new Call(MeteoriteSize.SHARD, Double.MAX_VALUE);

        public double strength() {
            return size.call * size.closeness(distance);
        }
    }

    public static Call call(ServerLevel level, BlockPos pos) {
        Call loudest = Call.NONE;
        for (Meteorites.Found found : Meteorites.calling(level, pos)) {
            Call call = new Call(found.size(), found.distance(pos));
            if (call.strength() > loudest.strength()) loudest = call;
        }
        return loudest;
    }

    public static int size(MeteoriteSize meteorite, double distance, RandomSource random) {
        double power = Math.pow(meteorite.closeness(distance), 1.5);
        int low = (int) Math.round(MINIMUM + meteorite.moreLow * power);
        int high = (int) Math.round(MINIMUM + 1 + meteorite.moreHigh * power);
        return low + random.nextInt(high - low + 1);
    }

    public static boolean canCome(ServerLevel level) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().get(GameRules.SPAWN_MOBS) && level.getGameRules().get(GameRules.SPAWN_MONSTERS);
    }

    private static void tick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || level.getGameTime() % CHECK_TICKS != 0 || level.players().isEmpty() || !canCome(level)) return;
        RandomSource random = level.getRandom();
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.isSpectator()) continue;
            Call call = call(level, player.blockPosition());
            double seconds = FAR_SECONDS - (FAR_SECONDS - NEAR_SECONDS) * call.strength();
            if (random.nextDouble() * seconds >= CHECK_TICKS / 20.0) continue;
            if (call.distance > call.size.dayDistance && !level.isDarkOutside()) continue;
            int near = level.getEntitiesOfClass(InfectedSavage.class, player.getBoundingBox().inflate(96), InfectedSavage::isAlive).size();
            if (near > 4 + 12 * call.strength()) continue;
            send(level, player);
        }
    }

    /** Gathers a group out of the player's sight; empty when there is no suitable place. */
    public static List<InfectedSavage> send(ServerLevel level, ServerPlayer player) {
        BlockPos centre = place(level, player, level.getRandom());
        if (centre == null) return List.of();
        Call call = call(level, centre);
        return spawn(level, centre, size(call.size, call.distance, level.getRandom()), 24);
    }

    private static @Nullable BlockPos place(ServerLevel level, ServerPlayer player, RandomSource random) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, radius = 34 + random.nextInt(15);
            BlockPos pos = player.blockPosition().offset((int) (Math.cos(angle) * radius), 0, (int) (Math.sin(angle) * radius));
            if (!level.hasChunksAt(pos.offset(-12, 0, -12), pos.offset(12, 0, 12))) continue;
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
            // a player deep in a cave must not hear a crowd gathering above
            if (Math.abs(surface.getY() - player.getBlockY()) < 32) return surface;
        }
        return null;
    }

    /** Spawns the whole group, or nobody when there is no room for at least seven. */
    public static List<InfectedSavage> spawn(ServerLevel level, BlockPos centre, int size, int distanceToPlayers) {
        RandomSource random = level.getRandom();
        List<BlockPos> places = new ArrayList<>();
        for (int attempt = 0; attempt < size * 8 && places.size() < size; attempt++) {
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    centre.offset(random.nextInt(17) - 8, 0, random.nextInt(17) - 8));
            EntityType<InfectedSavage> type = ModSavages.TYPES.get(ORDER[places.size() % ORDER.length]);
            if (Math.abs(pos.getY() - centre.getY()) <= 7 && !places.contains(pos)
                    && SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type)
                    && level.getBrightness(LightLayer.BLOCK, pos) < 8
                    && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))
                    && level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), distanceToPlayers, false) == null) {
                places.add(pos);
            }
        }
        List<InfectedSavage> group = new ArrayList<>();
        if (places.size() < MINIMUM) return group;
        for (int i = 0; i < places.size(); i++) {
            InfectedSavage savage = ModSavages.TYPES.get(ORDER[i % ORDER.length]).spawn(level, places.get(i), EntitySpawnReason.EVENT);
            if (savage != null) group.add(savage);
        }
        return group;
    }
}
