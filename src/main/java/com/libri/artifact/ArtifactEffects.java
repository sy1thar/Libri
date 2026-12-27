package com.libri.artifact;

import com.libri.LibriMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class ArtifactEffects {
    private ArtifactEffects() {}

    public static boolean hasAngelRing(Player player) {
        return ((ArtifactHolder) player).libri$getArtifacts().hasItem(LibriMod.ANGEL_RING);
    }

    public static void syncFlight(ServerPlayer player) {
        ArtifactHolder holder = (ArtifactHolder) player;
        if (player.isCreative() || player.isSpectator()) {
            holder.libri$setFlightGrantedByRing(false);
            return;
        }

        boolean hasRing = hasAngelRing(player);
        boolean granted = holder.libri$isFlightGrantedByRing();

        if (hasRing) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                holder.libri$setFlightGrantedByRing(true);
                player.onUpdateAbilities();
            }
        } else if (granted) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            holder.libri$setFlightGrantedByRing(false);
            player.onUpdateAbilities();
        }
    }
}
