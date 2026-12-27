package com.libri.client.savage;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.libri.savage.SavageKind;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Model and animations of one savage, read from {@code assets/libri/savage/<kind>.json}.
 * The file uses y up; the game's models use y down, which is why x and y change their sign here.
 */
final class SavageAnimations {
    /** Values are added to the rest pose; scales multiply it. */
    static final int ROTATION = 0, POSITION = 3, SCALE = 6, VALUES = 9;
    private static final String[] CHANNELS = {"rot", "pos", "scale"};

    record Track(float[] times, float[][] values) {
        /** Dense tracks were recorded from a formula and are linear, the others ease between their keys. */
        void sample(float time, float[] out, int offset) {
            int last = times.length - 1;
            int i = 0;
            while (i < last && times[i + 1] <= time) i++;
            float part = i == last ? 0 : Math.clamp((time - times[i]) / (times[i + 1] - times[i]), 0, 1);
            if (times.length <= 8) part = part * part * (3 - 2 * part);
            float[] a = values[i], b = values[Math.min(i + 1, last)];
            for (int k = 0; k < 3; k++) out[offset + k] = a[k] + (b[k] - a[k]) * part;
        }
    }

    record Animation(float length, Map<String, Track[]> bones) {
        void sample(String bone, float time, float[] out) {
            for (int k = 0; k < VALUES; k++) out[k] = k < SCALE ? 0 : 1;
            Track[] tracks = bones.get(bone);
            if (tracks == null) return;
            for (int c = 0; c < 3; c++) {
                if (tracks[c] != null) tracks[c].sample(time, out, c * 3);
            }
        }
    }

    final Map<String, Animation> animations = new HashMap<>();
    /** Bone name to parent name, parents first. */
    final Map<String, String> parents = new LinkedHashMap<>();
    private final List<JsonObject> bones = new ArrayList<>();

    SavageAnimations(SavageKind kind) {
        String path = "/assets/libri/savage/" + kind.id + ".json";
        try (var reader = new InputStreamReader(Objects.requireNonNull(SavageAnimations.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            for (JsonElement element : json.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                bones.add(bone);
                parents.put(bone.get("name").getAsString(), bone.get("parent").isJsonNull() ? null : bone.get("parent").getAsString());
            }
            json.getAsJsonObject("animations").entrySet().forEach(entry -> animations.put(entry.getKey(), animation(entry.getValue().getAsJsonObject())));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Animation animation(JsonObject json) {
        Map<String, Track[]> tracks = new HashMap<>();
        json.getAsJsonObject("bones").entrySet().forEach(entry -> {
            JsonObject channels = entry.getValue().getAsJsonObject();
            Track[] list = new Track[3];
            for (int c = 0; c < 3; c++) {
                if (channels.has(CHANNELS[c])) list[c] = track(channels.getAsJsonArray(CHANNELS[c]), c);
            }
            tracks.put(entry.getKey(), list);
        });
        return new Animation(json.get("length").getAsFloat(), tracks);
    }

    private static Track track(JsonArray keys, int channel) {
        float[] times = new float[keys.size()];
        float[][] values = new float[keys.size()][];
        for (int i = 0; i < times.length; i++) {
            JsonArray key = keys.get(i).getAsJsonArray();
            times[i] = key.get(0).getAsFloat();
            float x = key.get(1).getAsFloat(), y = key.get(2).getAsFloat(), z = key.get(3).getAsFloat();
            values[i] = switch (channel) {
                case 0 -> new float[]{(float) Math.toRadians(x), (float) Math.toRadians(-y), (float) Math.toRadians(z)};
                case 1 -> new float[]{-x, -y, z};
                default -> new float[]{x, y, z};
            };
        }
        return new Track(times, values);
    }

    LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> parts = new HashMap<>();
        for (JsonObject bone : bones) {
            String name = bone.get("name").getAsString();
            String parent = parents.get(name);
            CubeListBuilder cubes = CubeListBuilder.create();
            for (JsonElement element : bone.getAsJsonArray("cubes")) {
                JsonObject cube = element.getAsJsonObject();
                float[] from = floats(cube, "frm"), size = floats(cube, "size"), uv = floats(cube, "uv");
                cubes.texOffs((int) uv[0], (int) uv[1]).addBox(-from[0] - size[0], -from[1] - size[1], from[2], size[0], size[1], size[2],
                        new CubeDeformation(cube.get("inflate").getAsFloat()));
            }
            float[] pivot = floats(bone, "pivot"), rot = floats(bone, "rot");
            PartPose pose = PartPose.offsetAndRotation(-pivot[0], (parent == null ? 24 : 0) - pivot[1], pivot[2],
                    (float) Math.toRadians(rot[0]), (float) Math.toRadians(-rot[1]), (float) Math.toRadians(rot[2]))
                    .withScale(bone.get("scale").getAsFloat());
            parts.put(name, (parent == null ? mesh.getRoot() : parts.get(parent)).addOrReplaceChild(name, cubes, pose));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static float[] floats(JsonObject json, String key) {
        JsonArray array = json.getAsJsonArray(key);
        float[] result = new float[array.size()];
        for (int i = 0; i < result.length; i++) result[i] = array.get(i).getAsFloat();
        return result;
    }
}
