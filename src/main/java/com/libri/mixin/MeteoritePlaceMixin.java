package com.libri.mixin;

import com.libri.meteorite.MeteoritePlace;
import com.libri.meteorite.ModMeteorite;
import net.minecraft.core.Holder;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Mixin(ChunkGeneratorStructureState.class)
public class MeteoritePlaceMixin {
    @Shadow @Final private RandomState randomState;
    @Shadow @Final private BiomeSource biomeSource;
    @Shadow @Final private long levelSeed;

    @Inject(method = "generateRingPositions", at = @At("HEAD"), cancellable = true)
    private void libri$chooseLandForMeteorite(Holder<StructureSet> set, ConcentricRingsStructurePlacement placement,
                                              CallbackInfoReturnable<CompletableFuture<List<ChunkPos>>> cir) {
        if (set.is(ModMeteorite.STRUCTURE_SET)) {
            cir.setReturnValue(CompletableFuture.supplyAsync(() -> List.of(MeteoritePlace.choose(levelSeed, placement.preferredBiomes(),
                    biomeSource.createCachingResolver(randomState))), Util.backgroundExecutor()));
        } else if (set.is(ModMeteorite.CLUSTER_SET)) {
            cir.setReturnValue(CompletableFuture.supplyAsync(() -> MeteoritePlace.cluster(levelSeed, placement.preferredBiomes(),
                    biomeSource.createCachingResolver(randomState)), Util.backgroundExecutor()));
        }
    }
}
