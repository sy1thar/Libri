package com.libri.meteorite;

import com.libri.LibriMod;
import com.libri.config.ModConfig;
import com.libri.savage.InfectedSavage;
import com.libri.savage.SavageGroups;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Every few weeks a new meteorite falls at night, not far from a player but where nobody has lived. */
public final class StarFall {
    /** @param fell game time of the impact */
    public record Star(BlockPos pos, MeteoriteSize size, long fell, boolean guarded) {
        static final Codec<Star> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Star::pos),
                MeteoriteSize.CODEC.fieldOf("size").forGetter(Star::size), Codec.LONG.fieldOf("fell").forGetter(Star::fell),
                Codec.BOOL.fieldOf("guarded").forGetter(Star::guarded)).apply(i, Star::new));

        public Meteorites.Found found() {
            return new Meteorites.Found(size, pos);
        }

        boolean isHot(ServerLevel level) {
            return level.getGameTime() - fell < HOT_TIME;
        }
    }

    private static final class Data extends SavedData {
        static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "stars"), () -> new Data(-1, 0, List.of()),
                RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("next_day").forGetter(data -> data.nextDay), Codec.INT.fieldOf("count").forGetter(data -> data.count),
                        Star.CODEC.listOf().fieldOf("stars").forGetter(data -> data.stars)).apply(i, Data::new)), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        long nextDay;
        int count;
        final List<Star> stars;

        Data(long nextDay, int count, List<Star> stars) {
            this.nextDay = nextDay;
            this.count = count;
            this.stars = new ArrayList<>(stars);
        }
    }

    /** A star on its way: first its land loads, then it crosses the sky. */
    private static final class Flight {
        ServerLevel level;
        BlockPos pos;
        MeteoriteSize size;
        Vec3 from;
        boolean flying;
        int age;
    }

    public static final int HOT_TIME = 12000;
    private static final int DAY = 24000;
    private static final int MIN_DAYS = 15, MAX_DAYS = 25;
    private static final int NEAR = 300, FAR = 600;
    private static final int FLIGHT_TIME = 80;
    private static final int SEEN_AT = 44;
    private static final int LOAD_TIME = 1200;
    /** Ticks that players may have spent in a chunk of a place where a star falls: five minutes. */
    private static final int LIVED_IN = 6000;
    private static final int GUARD_DISTANCE = 70;

    /** Every try may generate new land, so they do not follow one another at once. */
    private static final int TRY_TIME = 200;

    private static @Nullable Flight flight;
    private static long nextTry;

    private StarFall() {}

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(StarFall::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            flight = null;
            nextTry = 0;
        });
    }

    private static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Data.TYPE);
    }

    public static List<Star> stars(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD ? data(level).stars : List.of();
    }

    /** Crystals of a star that has just fallen give twice as much. */
    public static boolean isHot(ServerLevel level, BlockPos pos) {
        for (Star star : stars(level)) {
            if (star.isHot(level) && star.found().distance(pos) <= star.size.crater + star.size.rim) return true;
        }
        return false;
    }

    private static void tick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return;
        if (flight != null) advance(flight);
        if (level.getGameTime() % 20 != 0 || level.players().isEmpty()) return;
        visit(level);
        if (ModConfig.get().starFall && flight == null) schedule(level);
    }

    private static void schedule(ServerLevel level) {
        Data data = data(level);
        long time = level.getOverworldClockTime(), day = Math.floorDiv(time, (long) DAY);
        if (data.nextDay < 0 || data.nextDay > day + MAX_DAYS) { // a new world, or the clock was set back
            data.nextDay = day + MIN_DAYS + level.getRandom().nextInt(MAX_DAYS - MIN_DAYS + 1);
            data.setDirty();
        }
        long hour = Math.floorMod(time, (long) DAY);
        // a star whose night was slept through falls as soon as it can
        if (day < data.nextDay || day == data.nextDay && (hour < 13500 || hour > 21500) || level.getGameTime() < nextTry) return;
        List<ServerPlayer> players = level.players().stream().filter(player -> !player.isSpectator()).toList();
        if (!players.isEmpty()) call(level, players.get(level.getRandom().nextInt(players.size())));
    }

    /** Every fifth star is an ordinary meteorite. */
    public static MeteoriteSize sizeAfter(int fallen) {
        return (fallen + 1) % 5 == 0 ? MeteoriteSize.ORDINARY : MeteoriteSize.SHARD;
    }

    /** Looks for a place around the player and sends a star there. False when this try has found none; the next one may. */
    public static boolean call(ServerLevel level, ServerPlayer player) {
        if (flight != null) return false;
        nextTry = level.getGameTime() + TRY_TIME;
        RandomSource random = level.getRandom();
        MeteoriteSize size = sizeAfter(data(level).count);
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = NEAR + random.nextDouble() * (FAR - NEAR);
            BlockPos pos = player.blockPosition().offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
            if (!MeteoriteStructure.isLand(level.getUncachedNoiseBiome(pos.getX() >> 2, MeteoriteStructure.BIOME_HEIGHT >> 2, pos.getZ() >> 2)) || !level.getWorldBorder().isWithinBounds(pos)) continue;
            Meteorites.Found other = Meteorites.nearest(level, pos, 120);
            if (other != null) continue;
            flight = new Flight();
            flight.level = level;
            flight.pos = pos;
            flight.size = size;
            return true;
        }
        return false;
    }

    private static void advance(Flight star) {
        if (star.age % 100 == 0) star.level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(star.pos), 3);
        star.age++;
        if (!star.flying) {
            if (star.age > LOAD_TIME) flight = null;
            List<LevelChunk> chunks = star.age % 10 == 0 ? chunks(star) : null;
            if (chunks == null) return;
            BlockPos ground = ground(star, chunks);
            if (ground == null) {
                flight = null;
                return;
            }
            star.pos = ground;
            RandomSource random = star.level.getRandom();
            star.from = Vec3.atCenterOf(ground).add(random.nextInt(361) - 180, 320, random.nextInt(361) - 180);
            star.flying = true;
            star.age = 1;
            return;
        }
        shine(star);
        if (star.age >= FLIGHT_TIME) {
            flight = null;
            land(star.level, star.pos, star.size);
            Data data = data(star.level);
            data.count++;
            data.nextDay = Math.floorDiv(star.level.getOverworldClockTime(), (long) DAY) + MIN_DAYS + star.level.getRandom().nextInt(MAX_DAYS - MIN_DAYS + 1);
            data.setDirty();
        }
    }

    /** The loaded chunks under the whole crater, or null while some are missing. */
    private static @Nullable List<LevelChunk> chunks(Flight star) {
        int reach = star.size.crater + star.size.rim;
        List<LevelChunk> chunks = new ArrayList<>();
        for (int x = star.pos.getX() - reach >> 4; x <= star.pos.getX() + reach >> 4; x++) {
            for (int z = star.pos.getZ() - reach >> 4; z <= star.pos.getZ() + reach >> 4; z++) {
                LevelChunk chunk = star.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) return null;
                chunks.add(chunk);
            }
        }
        return chunks;
    }

    /** Dry and rather level ground without buildings, chests and traces of players; otherwise null. */
    private static @Nullable BlockPos ground(Flight star, List<LevelChunk> chunks) {
        for (LevelChunk chunk : chunks) {
            if (chunk.getInhabitedTime() > LIVED_IN || !chunk.getBlockEntities().isEmpty()) return null;
        }
        int reach = star.size.crater + star.size.rim, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, sum = 0, count = 0;
        for (int dx = -reach; dx <= reach; dx += Math.max(2, reach / 5)) {
            for (int dz = -reach; dz <= reach; dz += Math.max(2, reach / 5)) {
                int y = Crater.top(star.level, star.pos.getX() + dx, star.pos.getZ() + dz);
                BlockPos pos = new BlockPos(star.pos.getX() + dx, y, star.pos.getZ() + dz);
                if (!star.level.getFluidState(pos).isEmpty() || star.level.structureManager().getAllStructuresAt(pos).keySet().stream()
                        .anyMatch(structure -> star.level.structureManager().getStructureAt(pos, structure).isValid())) return null;
                low = Math.min(low, y);
                high = Math.max(high, y);
                sum += y;
                count++;
            }
        }
        return high - low > star.size.crater ? null : star.pos.atY(Math.round((float) sum / count) + 1);
    }

    /** The light goes along its path; far away it is drawn closer to the eye on the same line, or the fog would hide it. */
    private static void shine(Flight star) {
        double part = (double) star.age / FLIGHT_TIME;
        Vec3 place = star.from.lerp(Vec3.atCenterOf(star.pos), part);
        for (ServerPlayer player : star.level.players()) {
            Vec3 way = place.subtract(player.getEyePosition());
            Vec3 seen = player.getEyePosition().add(way.length() < SEEN_AT ? way : way.normalize().scale(SEEN_AT));
            send(star.level, player, ColorParticleOption.create(ParticleTypes.FLASH, 0xFFE8D0FF), seen, 1, 0);
            send(star.level, player, ParticleTypes.END_ROD, seen, 6, 0.5);
            send(star.level, player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, seen, 1, 0.2);
        }
    }

    public static boolean isFalling() {
        return flight != null;
    }

    /** Yaw and pitch towards the star that is crossing the sky, or null. */
    public static float @Nullable [] direction(ServerPlayer player) {
        if (flight == null || !flight.flying) return null;
        Vec3 way = flight.from.lerp(Vec3.atCenterOf(flight.pos), (double) flight.age / FLIGHT_TIME).subtract(player.getEyePosition());
        return new float[] {(float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()))};
    }

    private static void send(ServerLevel level, ServerPlayer player, net.minecraft.core.particles.ParticleOptions particle, Vec3 pos, int count, double spread) {
        level.sendParticles(player, particle, true, true, pos.x, pos.y, pos.z, count, spread, spread, spread, 0);
    }

    /** Builds the crater and lets everyone within a thousand blocks hear it. */
    public static void land(ServerLevel level, BlockPos ground, MeteoriteSize size) {
        int reach = size.crater + size.rim;
        new Crater(ground, size, level.getRandom().nextInt(), true).fill(level, ground.getX() - reach, ground.getZ() - reach, ground.getX() + reach, ground.getZ() + reach);
        Data data = data(level);
        data.stars.add(new Star(ground, size, level.getGameTime(), false));
        data.setDirty();
        for (ServerPlayer player : level.players()) {
            Vec3 way = Vec3.atCenterOf(ground).subtract(player.position());
            double distance = way.length();
            if (distance > 1000) continue;
            Vec3 place = player.getEyePosition().add(distance < 12 ? way : way.normalize().scale(12));
            float volume = (float) (1.2 - distance / 1000);
            hear(level, player, SoundEvents.GENERIC_EXPLODE, place, volume, 0.5f);
            hear(level, player, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.LIGHTNING_BOLT_THUNDER), place, volume, 0.6f);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, 4, 3, 1, 3, 0);
    }

    private static void hear(ServerLevel level, ServerPlayer player, Holder<SoundEvent> sound, Vec3 place, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.AMBIENT, place.x, place.y, place.z, volume, pitch, level.getRandom().nextLong()));
    }

    /** Smoke over a hot star, savages that gather around it, and the advancement for everyone who came. */
    private static void visit(ServerLevel level) {
        Data data = data(level);
        for (int i = 0; i < data.stars.size(); i++) {
            Star star = data.stars.get(i);
            for (ServerPlayer player : List.copyOf(level.players())) {
                double distance = star.found().distance(player.blockPosition());
                if (distance <= star.size.crater && Math.abs(player.getY() - star.pos.getY()) < 20) {
                    var advancement = level.getServer().getAdvancements().get(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "meteorite"));
                    if (advancement != null) player.getAdvancements().award(advancement, "found");
                }
                if (!star.isHot(level) || distance > GUARD_DISTANCE * 2) continue;
                send(level, player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, Vec3.atCenterOf(star.pos), 4, 1.5);
                send(level, player, ParticleTypes.LAVA, Vec3.atCenterOf(star.pos), 6, 2);
                if (star.guarded || distance > GUARD_DISTANCE || player.isSpectator() || !SavageGroups.canCome(level)) continue;
                if (guard(level, star, player)) {
                    star = new Star(star.pos, star.size, star.fell, true);
                    data.stars.set(i, star);
                    data.setDirty();
                }
            }
        }
    }

    /** The guards stand on the far side of the crater. */
    private static boolean guard(ServerLevel level, Star star, ServerPlayer player) {
        double angle = Math.atan2(star.pos.getZ() - player.getZ(), star.pos.getX() - player.getX()) + (level.getRandom().nextDouble() - 0.5) * 3;
        int reach = star.size.crater + star.size.rim + 7;
        BlockPos place = star.pos.offset((int) (Math.cos(angle) * reach), 0, (int) (Math.sin(angle) * reach));
        if (!level.isLoaded(place)) return false;
        place = place.atY(Crater.top(level, place.getX(), place.getZ()) + 1);
        List<InfectedSavage> group = SavageGroups.spawn(level, place, SavageGroups.size(star.size, 0, level.getRandom()), 12);
        return !group.isEmpty();
    }
}
