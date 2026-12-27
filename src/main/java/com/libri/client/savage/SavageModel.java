package com.libri.client.savage;

import com.libri.client.savage.SavageAnimations.Animation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.HashMap;
import java.util.Map;

/** Mixes standing, walking and one action, so that a savage can swing its weapon while it runs. */
public class SavageModel extends EntityModel<SavageRenderState> {
    /** walkAnimationPos of one full vanilla step cycle. */
    private static final float STEP_CYCLE = 9.43f;
    private static final float HEAD_TURN = (float) Math.toRadians(1) * 0.85f;

    private record Bone(String name, ModelPart part, boolean leg) {}

    private final SavageAnimations data;
    private final Bone[] bones;
    private final ModelPart head;
    private final float[] value = new float[SavageAnimations.VALUES];
    private final float[] other = new float[SavageAnimations.VALUES];

    SavageModel(ModelPart root, SavageAnimations data) {
        super(root);
        this.data = data;
        Map<String, ModelPart> parts = new HashMap<>();
        data.parents.forEach((name, parent) -> parts.put(name, (parent == null ? root : parts.get(parent)).getChild(name)));
        this.bones = data.parents.keySet().stream()
                .map(name -> new Bone(name, parts.get(name), name.startsWith("leg_") || name.startsWith("shin_") || name.startsWith("foot_")))
                .toArray(Bone[]::new);
        this.head = parts.get("head");
    }

    @Override
    public void setupAnim(SavageRenderState state) {
        super.setupAnim(state);
        Animation idle = data.animations.get("idle"), walk = data.animations.get("walk"), hurt = data.animations.get("hurt");
        float walking = Math.min(1, state.walkAnimationSpeed * 2.5f);
        float idleTime = state.ageInTicks / 20 % idle.length();
        float phase = state.walkAnimationPos / STEP_CYCLE;
        float walkTime = (phase - (float) Math.floor(phase)) * walk.length();

        Animation action = null;
        float time = 0, weight = 0;
        boolean dying = state.deathTime > 0;
        if (dying) {
            action = data.animations.get("death");
            time = state.deathTime / 20;
            weight = Math.min(1, time / 0.12f);
        } else if (state.attack < data.animations.get("attack").length()) {
            action = data.animations.get("attack");
            time = state.attack;
        } else if (state.roar < data.animations.get("roar").length()) {
            action = data.animations.get("roar");
            time = state.roar;
        }
        if (action != null && !dying) {
            weight = Math.clamp(Math.min(time / 0.1f, (action.length() - time) / 0.15f), 0, 1);
        }

        for (Bone bone : bones) {
            idle.sample(bone.name, idleTime, value);
            if (walking > 0) {
                walk.sample(bone.name, walkTime, other);
                mix(walking);
            }
            if (action != null) {
                action.sample(bone.name, Math.min(time, action.length()), other);
                mix(bone.leg && !dying ? weight * (1 - walking) : weight);
            }
            apply(bone.part);
            if (!dying && state.hurt < hurt.length()) {
                hurt.sample(bone.name, state.hurt, value);
                apply(bone.part);
            }
        }
        if (!dying) {
            head.xRot += state.xRot * HEAD_TURN;
            head.yRot += state.yRot * HEAD_TURN;
        }
    }

    private void mix(float weight) {
        for (int i = 0; i < value.length; i++) value[i] += (other[i] - value[i]) * weight;
    }

    private void apply(ModelPart part) {
        part.xRot += value[SavageAnimations.ROTATION];
        part.yRot += value[SavageAnimations.ROTATION + 1];
        part.zRot += value[SavageAnimations.ROTATION + 2];
        part.x += value[SavageAnimations.POSITION];
        part.y += value[SavageAnimations.POSITION + 1];
        part.z += value[SavageAnimations.POSITION + 2];
        part.xScale *= value[SavageAnimations.SCALE];
        part.yScale *= value[SavageAnimations.SCALE + 1];
        part.zScale *= value[SavageAnimations.SCALE + 2];
    }
}
