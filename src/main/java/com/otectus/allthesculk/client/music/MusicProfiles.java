package com.otectus.allthesculk.client.music;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Loads every {@code assets/<ns>/allthesculk_music/*.json} on resource reload; a bad file is skipped with an error. */
public final class MusicProfiles extends SimpleJsonResourceReloadListener {
    public static final MusicProfiles INSTANCE = new MusicProfiles();
    private volatile List<MusicProfile> profiles = List.of();

    private MusicProfiles() {
        super(new Gson(), "allthesculk_music");
    }

    MusicProfile forDimension(ResourceKey<Level> dim) {
        for (MusicProfile p : profiles) if (p.dimensions().contains(dim)) return p;
        return null;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<MusicProfile> out = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                MusicProfile p = MusicProfile.parse(json.getAsJsonObject());
                out.add(p);
                AllTheSculk.LOGGER.info("[allthesculk] music profile {}: {}", id, p.summary());
            } catch (RuntimeException e) {
                AllTheSculk.LOGGER.error("[allthesculk] music profile {} rejected: {}", id, e.getMessage());
            }
        });
        profiles = List.copyOf(out);
    }
}
