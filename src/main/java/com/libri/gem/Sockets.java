package com.libri.gem;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** The opened sockets of a piece of gear; air marks an empty one. */
public record Sockets(List<Item> stones) {
    public static final int MAX = 3;
    /** Acheronite for the first, the second and the third socket. */
    private static final int[] COSTS = {4, 12, 32};

    public static final Sockets NONE = new Sockets(List.of());
    public static final Codec<Sockets> CODEC = BuiltInRegistries.ITEM.byNameCodec().sizeLimitedListOf(MAX).xmap(Sockets::new, Sockets::stones);
    public static final StreamCodec<RegistryFriendlyByteBuf, Sockets> STREAM_CODEC =
            ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(MAX)).map(Sockets::new, Sockets::stones);

    public Sockets {
        stones = List.copyOf(stones);
    }

    public static Sockets of(ItemStack stack) {
        return stack.getOrDefault(ModGems.SOCKETS, NONE);
    }

    public int open() {
        return stones.size();
    }

    /** Price of the next socket, 0 when all of them are open. */
    public int nextCost() {
        return open() < MAX ? COSTS[open()] : 0;
    }

    public Sockets opened() {
        List<Item> next = new ArrayList<>(stones);
        next.add(Items.AIR);
        return new Sockets(next);
    }

    /** A piece of gear holds every stone once and only one legendary stone. */
    public boolean accepts(GemItem stone) {
        if (stone.strength() == 0) return false;
        for (Item item : stones) {
            if (item instanceof GemItem other && (other.gem == stone.gem
                    || other.gem.rank == Gem.Rank.LEGENDARY && stone.gem.rank == Gem.Rank.LEGENDARY)) return false;
        }
        return true;
    }

    public float strength(Gem gem) {
        for (Item item : stones) {
            if (item instanceof GemItem stone && stone.gem == gem) return stone.strength();
        }
        return 0;
    }
}
