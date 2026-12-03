package com.otectus.allthesculk.client.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A music profile ({@code assets/<ns>/allthesculk_music/<name>.json}, resource-pack overridable). Fields:
 * {@code dimensions}; {@code timing} (seconds); {@code tracks}: per-sound gain for level matching (volume can only
 * go down in Minecraft); {@code pools}: weighted tracks per biome tag, first matching tag wins; {@code fallback};
 * {@code bosses}: entity -> looping theme, or an empty sound for silence.
 */
record MusicProfile(Set<ResourceKey<Level>> dimensions, Timing timing, Map<ResourceLocation, Float> gains,
                    List<Pool> pools, ResourceLocation fallback, Map<ResourceLocation, BossTheme> bosses) {

    record Timing(float firstMin, float firstMax, float gapMin, float gapMax, float fadeIn, float fadeOut, float habitatSwitch,
                  float bossFadeIn, float bossFadeOut, float bossLinger, float resumeMin, float resumeMax) {}

    record Entry(ResourceLocation sound, int weight) {}

    record Pool(ResourceLocation habitat, TagKey<Biome> tag, List<Entry> tracks) {
        boolean contains(ResourceLocation sound) {
            return tracks.stream().anyMatch(e -> e.sound().equals(sound));
        }
    }

    /** {@code sound} null means silence (the music fades out while this entity is near). */
    record BossTheme(ResourceLocation entity, ResourceLocation sound, double range, int priority) {}

    float gain(ResourceLocation sound) {
        return gains.getOrDefault(sound, 1.0F);
    }

    Pool pool(ResourceLocation habitat) {
        for (Pool p : pools) if (p.habitat().equals(habitat)) return p;
        return pools.isEmpty() ? null : pools.get(0);
    }

    static MusicProfile parse(JsonObject json) {
        Set<ResourceKey<Level>> dims = new java.util.LinkedHashSet<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "dimensions")) {
            dims.add(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(e.getAsString())));
        }
        JsonObject t = GsonHelper.getAsJsonObject(json, "timing", new JsonObject());
        Timing timing = new Timing(range(t, "first_delay", 8, 20)[0], range(t, "first_delay", 8, 20)[1],
                range(t, "gap", 30, 90)[0], range(t, "gap", 30, 90)[1], GsonHelper.getAsFloat(t, "fade_in", 4),
                GsonHelper.getAsFloat(t, "fade_out", 8), GsonHelper.getAsFloat(t, "habitat_switch", 20),
                GsonHelper.getAsFloat(t, "boss_fade_in", 2), GsonHelper.getAsFloat(t, "boss_fade_out", 6),
                GsonHelper.getAsFloat(t, "boss_linger", 8), range(t, "boss_resume", 10, 20)[0], range(t, "boss_resume", 10, 20)[1]);
        Map<ResourceLocation, Float> gains = new HashMap<>();
        JsonObject tracks = GsonHelper.getAsJsonObject(json, "tracks", new JsonObject());
        for (Map.Entry<String, JsonElement> e : tracks.entrySet()) {
            gains.put(new ResourceLocation(e.getKey()), GsonHelper.getAsFloat(e.getValue().getAsJsonObject(), "gain", 1.0F));
        }
        List<Pool> pools = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "pools", new JsonArray())) {
            JsonObject p = e.getAsJsonObject();
            ResourceLocation habitat = new ResourceLocation(GsonHelper.getAsString(p, "habitat"));
            List<Entry> entries = new ArrayList<>();
            for (JsonElement te : GsonHelper.getAsJsonArray(p, "tracks")) {
                JsonObject o = te.getAsJsonObject();
                entries.add(new Entry(new ResourceLocation(GsonHelper.getAsString(o, "sound")), Math.max(1, GsonHelper.getAsInt(o, "weight", 1))));
            }
            pools.add(new Pool(habitat, TagKey.create(Registries.BIOME, habitat), List.copyOf(entries)));
        }
        Map<ResourceLocation, BossTheme> bosses = new LinkedHashMap<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "bosses", new JsonArray())) {
            JsonObject b = e.getAsJsonObject();
            ResourceLocation entity = new ResourceLocation(GsonHelper.getAsString(b, "entity"));
            String sound = GsonHelper.getAsString(b, "sound", "");
            bosses.put(entity, new BossTheme(entity, sound.isEmpty() ? null : new ResourceLocation(sound),
                    GsonHelper.getAsDouble(b, "range", 64), GsonHelper.getAsInt(b, "priority", 0)));
        }
        String fb = GsonHelper.getAsString(json, "fallback", pools.isEmpty() ? "minecraft:empty" : pools.get(0).habitat().toString());
        return new MusicProfile(Set.copyOf(dims), timing, Map.copyOf(gains), List.copyOf(pools), new ResourceLocation(fb), bosses);
    }

    private static float[] range(JsonObject o, String key, float a, float b) {
        if (!o.has(key)) return new float[]{a, b};
        JsonArray arr = o.getAsJsonArray(key);
        return new float[]{arr.get(0).getAsFloat(), arr.get(1).getAsFloat()};
    }

    String summary() {
        return dimensions.stream().map(k -> k.location().toString()).collect(Collectors.joining(",")) + ": " + pools.size()
                + " pools, " + gains.size() + " tracks, " + bosses.size() + " boss themes";
    }
}
