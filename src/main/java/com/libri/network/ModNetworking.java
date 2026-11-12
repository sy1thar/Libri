package com.libri.network;

import com.libri.LibriMod;
import com.libri.artifact.ArtifactHolder;
import com.libri.artifact.ArtifactMenu;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleMenuProvider;

public final class ModNetworking {
    private ModNetworking() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(OpenArtifactsPayload.TYPE, OpenArtifactsPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(OpenArtifactsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    var player = context.player();
                    player.openMenu(new SimpleMenuProvider(
                            (syncId, playerInventory, ignored) ->
                                    new ArtifactMenu(syncId, playerInventory, ((ArtifactHolder) player).libri$getArtifacts()),
                            Component.translatable("container.libri.artifacts")
                    ));
                })
        );
    }

    public record OpenArtifactsPayload() implements CustomPacketPayload {
        public static final OpenArtifactsPayload INSTANCE = new OpenArtifactsPayload();
        public static final CustomPacketPayload.Type<OpenArtifactsPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "open_artifacts"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenArtifactsPayload> CODEC =
                StreamCodec.unit(INSTANCE);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
