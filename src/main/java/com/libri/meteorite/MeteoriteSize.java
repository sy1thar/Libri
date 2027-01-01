package com.libri.meteorite;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Three kinds of meteorites: how large they are, how far from the centre of the world they lie and how they call the savages. */
public enum MeteoriteSize implements StringRepresentable {
    GREAT(30, 5, 13, 13, 1700, 2000, 1000, 1, 13, 16, 14, 9, 4),
    ORDINARY(17, 4, 8, 6.5, 1700, 700, 300, 0.6, 5, 8, 5, 3, 0),
    SHARD(8, 3, 4, 2.8, 700, 250, 0, 0.25, 0, 1, 0, 0, 0);

    public static final Codec<MeteoriteSize> CODEC = StringRepresentable.fromEnum(MeteoriteSize::values);

    /** Radius of the crater, width of its rim, its depth and radius of the rock. */
    public final int crater, rim, depth;
    public final double rock;
    /** Nearest distance to the centre of the world. */
    public final int nearest;
    /** Distance at which savages feel it, and the distance at which they come by day. */
    public final int influence, dayDistance;
    /** How often groups come, and how many savages join the smallest and the largest usual group. */
    public final double call;
    public final int moreLow, moreHigh;
    /** Ores that are always there; the seed may add more. */
    final int tektite, alexandrite, moissanite;

    MeteoriteSize(int crater, int rim, int depth, double rock, int nearest, int influence, int dayDistance, double call, int moreLow, int moreHigh,
                  int tektite, int alexandrite, int moissanite) {
        this.crater = crater;
        this.rim = rim;
        this.depth = depth;
        this.rock = rock;
        this.nearest = nearest;
        this.influence = influence;
        this.dayDistance = dayDistance;
        this.call = call;
        this.moreLow = moreLow;
        this.moreHigh = moreHigh;
        this.tektite = tektite;
        this.alexandrite = alexandrite;
        this.moissanite = moissanite;
    }

    /** 0 where the meteorite is not felt, 1 beside it. */
    public double closeness(double distance) {
        return Math.max(0, 1 - distance / influence);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
