package com.libri.client.savage;

import com.libri.LibriMod;
import com.libri.savage.InfectedSavage;
import com.libri.savage.ModSavages;
import com.libri.savage.SavageKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class SavageRenderer extends MobRenderer<InfectedSavage, SavageRenderState, SavageModel> {
    /** The infection goes out while the body falls. */
    private static final int GLOW_ENDS = 24;

    private final Identifier texture;

    private SavageRenderer(EntityRendererProvider.Context context, SavageKind kind, ModelLayerLocation layer, SavageAnimations animations) {
        super(context, new SavageModel(context.bakeLayer(layer), animations), kind.width * 0.6f);
        this.texture = texture(kind.id);
        RenderType glow = RenderTypes.eyes(texture(kind.id + "_glow"));
        addLayer(new EyesLayer<>(this) {
            @Override
            public void submit(PoseStack poses, SubmitNodeCollector collector, int light, SavageRenderState state, float yRot, float xRot) {
                if (state.deathTime < GLOW_ENDS) {
                    super.submit(poses, collector, light, state, yRot, xRot);
                }
            }

            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    public static void register() {
        for (SavageKind kind : SavageKind.values()) {
            SavageAnimations animations = new SavageAnimations(kind);
            ModelLayerLocation layer = new ModelLayerLocation(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, kind.entityName()), "main");
            ModelLayerRegistry.registerModelLayer(layer, animations::layer);
            EntityRendererRegistry.register(ModSavages.TYPES.get(kind), context -> new SavageRenderer(context, kind, layer, animations));
        }
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/entity/savage/" + name + ".png");
    }

    @Override
    public SavageRenderState createRenderState() {
        return new SavageRenderState();
    }

    @Override
    public void extractRenderState(InfectedSavage savage, SavageRenderState state, float partialTick) {
        super.extractRenderState(savage, state, partialTick);
        state.attack = (savage.attackAge() + partialTick) / 20;
        state.roar = (savage.roarAge() + partialTick) / 20;
        state.hurt = (savage.hurtAge() + partialTick) / 20;
        state.hasRedOverlay = savage.hurtTime > 0;
    }

    @Override
    public Identifier getTextureLocation(SavageRenderState state) {
        return texture;
    }

    /** The death animation does the falling. */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }
}
