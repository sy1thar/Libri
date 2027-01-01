package com.libri.gem;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.biome.Biome;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Every gemstone: how rare it is and where its ore lies. The look and the texts come from design-preview/gem_table.py. */
public enum Gem {
    RUBY(Rank.COMMON, Host.NETHER, 20, 110, 0xD81E3C, "basalt_deltas"),
    TOPAZ(Rank.COMMON, Host.OVERWORLD, 20, 75, 0xF2A51C, "badlands"),
    ONYX(Rank.COMMON, Host.OVERWORLD, -60, -36, 0x2C2A38, "jagged_peaks"),
    TOURMALINE(Rank.COMMON, Host.OVERWORLD, 20, 110, 0xE04A8C, "windswept_hills"),
    OPAL(Rank.COMMON, Host.OVERWORLD, -50, 50, 0xDFE9F2, "lush_caves"),
    GARNET(Rank.COMMON, Host.OVERWORLD, -24, 56, 0x9C1C2A, "savanna"),
    AMBER(Rank.COMMON, Host.OVERWORLD, -8, 60, 0xE88A10, "taiga"),
    JADE(Rank.COMMON, Host.OVERWORLD, -24, 56, 0x3FA566, "jungle"),
    MALACHITE(Rank.COMMON, Host.OVERWORLD, -24, 56, 0x149A62, "swamp"),
    HEMATITE(Rank.COMMON, Host.OVERWORLD, -50, 50, 0x6B6F7C, "dripstone_caves"),
    TURQUOISE(Rank.COMMON, Host.OVERWORLD, -8, 60, 0x2CC4BC, "sunflower_plains"),
    CARNELIAN(Rank.COMMON, Host.OVERWORLD, 0, 90, 0xD8521E, "windswept_savanna"),
    JASPER(Rank.COMMON, Host.OVERWORLD, 10, 75, 0xA8452C, "wooded_badlands"),
    CITRINE(Rank.COMMON, Host.OVERWORLD, 10, 75, 0xF4D43C, "eroded_badlands"),
    AGATE(Rank.COMMON, Host.OVERWORLD, -24, 56, 0xB87858, "birch_forest"),
    PERIDOT(Rank.COMMON, Host.OVERWORLD, -24, 50, 0x9CC42C, "mangrove_swamp"),
    SODALITE(Rank.COMMON, Host.OVERWORLD, -24, 50, 0x2C4CB0, "river"),
    GALENA(Rank.COMMON, Host.OVERWORLD, 0, 100, 0x8A90A4, "windswept_gravelly_hills"),
    AZURITE(Rank.COMMON, Host.OVERWORLD, -60, 0, 0x1C50D8, "deep_ocean"),
    RHODONITE(Rank.COMMON, Host.OVERWORLD, -24, 56, 0xE0607C, "forest"),
    AQUAMARINE(Rank.COMMON, Host.OVERWORLD, -40, 36, 0x6CD8EA, "lukewarm_ocean"),
    PYROPE(Rank.COMMON, Host.NETHER, 12, 115, 0xF0441C, "nether_wastes"),
    ZIRCON(Rank.RARE, Host.OVERWORLD, 30, 150, 0xB8E4F4, "frozen_peaks"),
    LABRADORITE(Rank.RARE, Host.OVERWORLD, -60, -12, 0x3C5470, "dark_forest"),
    HELIODOR(Rank.RARE, Host.OVERWORLD, -60, -12, 0xFAE868, "desert"),
    SPINEL(Rank.RARE, Host.NETHER, 12, 115, 0xE82C68, "crimson_forest"),
    AMETRINE(Rank.RARE, Host.OVERWORLD, -40, 50, 0x9A48D8, "flower_forest"),
    FLUORITE(Rank.RARE, Host.OVERWORLD, -40, 60, 0x6CD0A0, "ice_spikes"),
    CELESTINE(Rank.RARE, Host.OVERWORLD, 10, 120, 0x9CC8F8, "cherry_grove"),
    PYRITE(Rank.RARE, Host.OVERWORLD, -40, 50, 0xD8B848, "plains"),
    SERPENTINE(Rank.RARE, Host.OVERWORLD, -40, 50, 0x5C9C3C, "bamboo_jungle"),
    CHRYSOBERYL(Rank.RARE, Host.OVERWORLD, -40, 50, 0xD0D048, "sparse_jungle"),
    TANZANITE(Rank.RARE, Host.OVERWORLD, -40, 50, 0x5848D8, "old_growth_pine_taiga", "old_growth_spruce_taiga"),
    DIOPTASE(Rank.RARE, Host.OVERWORLD, 20, 130, 0x08B488, "stony_peaks"),
    MORION(Rank.RARE, Host.OVERWORLD, -40, 40, 0x40302C, "pale_garden"),
    KYANITE(Rank.RARE, Host.OVERWORLD, -40, 56, 0x4C84D0, "snowy_plains"),
    STAUROLITE(Rank.RARE, Host.OVERWORLD, 0, 110, 0x8C4C2C, "grove"),
    NACRE(Rank.RARE, Host.OVERWORLD, -40, 36, 0xF4E8EC, "warm_ocean"),
    LARIMAR(Rank.RARE, Host.OVERWORLD, -40, 36, 0x58B8E0, "cold_ocean"),
    VULCANITE(Rank.RARE, Host.NETHER, 12, 115, 0x48342C, "warped_forest"),
    CARBONADO(Rank.LEGENDARY, Host.NETHER, 6, 34, 0x24242C, "soul_sand_valley"),
    CINNABAR(Rank.LEGENDARY, Host.OVERWORLD, -50, 44, 0xE03418, "mushroom_fields"),
    SUGILITE(Rank.LEGENDARY, Host.OVERWORLD, -60, -8, 0x8828B0, "deep_dark"),
    IOLITE(Rank.LEGENDARY, Host.END, 20, 75, 0x5050B8, "end_highlands"),
    BENITOITE(Rank.LEGENDARY, Host.END, 20, 70, 0x2C58F0, "end_midlands"),
    VOID_QUARTZ(Rank.LEGENDARY, Host.END, 30, 75, 0x1C1030, "small_end_islands"),
    /** These three lie only in and under meteorites, so they have neither biomes nor heights. */
    ALEXANDRITE(Rank.LEGENDARY, Host.OVERWORLD, 0, 0, 0x1C8C6C),
    TEKTITE(Rank.LEGENDARY, Host.CRATER, 0, 0, 0x586C38),
    MOISSANITE(Rank.LEGENDARY, Host.METEORITE, 0, 0, 0xB8E8E0);

    /** Costs are experience levels. A vein appears once in {@code chunks} chunks of the right biome. */
    public enum Rank {
        COMMON(Rarity.UNCOMMON, 0xFFB8C4D0, 2, 2, 3, 2, 6, 2),
        RARE(Rarity.RARE, 0xFF58C8F0, 6, 1, 2, 5, 12, 4),
        LEGENDARY(Rarity.EPIC, 0xFFF0A030, 20, 1, 1, 10, 20, 8);

        public final Rarity rarity;
        public final int color;
        public final int chunks;
        public final int minVein;
        public final int maxVein;
        public final int cutCost;
        public final int flawlessCost;
        public final int removeCost;

        Rank(Rarity rarity, int color, int chunks, int minVein, int maxVein, int cutCost, int flawlessCost, int removeCost) {
            this.rarity = rarity;
            this.color = color;
            this.chunks = chunks;
            this.minVein = minVein;
            this.maxVein = maxVein;
            this.cutCost = cutCost;
            this.flawlessCost = flawlessCost;
            this.removeCost = removeCost;
        }

        public MutableComponent title() {
            return Component.translatable("gem.libri.rank." + name().toLowerCase(Locale.ROOT)).withColor(color);
        }
    }

    public enum Host { OVERWORLD, NETHER, END, CRATER, METEORITE }

    public final String id = name().toLowerCase(Locale.ROOT);
    public final Rank rank;
    public final Host host;
    public final int minY;
    public final int maxY;
    public final int color;
    public final List<ResourceKey<Biome>> biomes;

    Gem(Rank rank, Host host, int minY, int maxY, int color, String... biomes) {
        this.rank = rank;
        this.host = host;
        this.minY = minY;
        this.maxY = maxY;
        this.color = color;
        this.biomes = Arrays.stream(biomes).map(name -> ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(name))).toList();
    }

    public MutableComponent title() {
        return Component.translatable("item.libri." + id);
    }

    public MutableComponent power(GemKind kind) {
        return Component.translatable("gem.libri." + id + "." + kind.id, Component.keybind(GemKind.KEY));
    }

    public boolean fromSky() {
        return biomes.isEmpty();
    }

    /** Names of the biomes where the ore lies, or the part of a meteorite. */
    public MutableComponent place() {
        if (fromSky()) return Component.translatable("gem.libri.place." + id);
        MutableComponent names = Component.empty();
        for (ResourceKey<Biome> biome : biomes) {
            if (biome != biomes.getFirst()) names.append(", ");
            names.append(Component.translatable(biome.identifier().toLanguageKey("biome")));
        }
        return names;
    }
}
