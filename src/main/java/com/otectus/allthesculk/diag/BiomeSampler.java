package com.otectus.allthesculk.diag;

import com.otectus.allthesculk.Upstream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Engine-backed sampling of the Otherside biome source for any seed, without creating a world: builds a
 * {@link RandomState} for {@code deeperdarker:otherside} noise settings and the requested seed and queries the
 * live dimension's biome source (the integrated one when the integration is active). Bounded by the caller.
 */
public final class BiomeSampler {
    private BiomeSampler() {}

    public static final int[] Y_LEVELS = {24, 56, 88};

    public record Report(long seed, int radius, int step, Map<Integer, Map<String, Integer>> countsByY,
                         Map<String, Integer> nearest, int samples) {}

    public static BiomeSource source(MinecraftServer server) {
        ServerLevel level = server.getLevel(Upstream.OTHERSIDE);
        if (level == null) throw new IllegalStateException("deeperdarker:otherside is not loaded");
        return level.getChunkSource().getGenerator().getBiomeSource();
    }

    public static RandomState randomState(MinecraftServer server, long seed) {
        return RandomState.create(server.registryAccess().asGetterLookup(), Upstream.OTHERSIDE_NOISE, seed);
    }

    public static Report sample(MinecraftServer server, long seed, int centerX, int centerZ, int radius, int step) {
        BiomeSource source = source(server);
        Climate.Sampler sampler = randomState(server, seed).sampler();
        Map<Integer, Map<String, Integer>> counts = new LinkedHashMap<>();
        Map<String, Integer> nearest = new TreeMap<>();
        int samples = 0;
        for (int y : Y_LEVELS) counts.put(y, new TreeMap<>());
        for (int dx = -radius; dx <= radius; dx += step) {
            for (int dz = -radius; dz <= radius; dz += step) {
                int x = centerX + dx, z = centerZ + dz;
                int dist = (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
                for (int y : Y_LEVELS) {
                    Holder<Biome> biome = source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), sampler);
                    String id = biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
                    counts.get(y).merge(id, 1, Integer::sum);
                    nearest.merge(id, dist, Math::min);
                    samples++;
                }
            }
        }
        return new Report(seed, radius, step, counts, nearest, samples);
    }

    /** Marginal quantiles of the two climate axes that vary in the Otherside router (temperature, vegetation). */
    public static Map<String, float[]> climateQuantiles(MinecraftServer server, long seed, int radius, int step, float[] qs) {
        Climate.Sampler sampler = randomState(server, seed).sampler();
        int n = (2 * radius / step + 1) * (2 * radius / step + 1);
        float[] t = new float[n], h = new float[n];
        int i = 0;
        for (int x = -radius; x <= radius; x += step) {
            for (int z = -radius; z <= radius; z += step) {
                Climate.TargetPoint p = sampler.sample(QuartPos.fromBlock(x), QuartPos.fromBlock(56), QuartPos.fromBlock(z));
                t[i] = Climate.unquantizeCoord(p.temperature());
                h[i] = Climate.unquantizeCoord(p.humidity());
                i++;
            }
        }
        Arrays.sort(t, 0, i);
        Arrays.sort(h, 0, i);
        float[] tq = new float[qs.length], hq = new float[qs.length];
        for (int k = 0; k < qs.length; k++) {
            int idx = Math.min(i - 1, Math.max(0, Math.round(qs[k] * (i - 1))));
            tq[k] = t[idx];
            hq[k] = h[idx];
        }
        Map<String, float[]> out = new LinkedHashMap<>();
        out.put("temperature", tq);
        out.put("humidity", hq);
        return out;
    }

    public static ResourceLocation id(Holder<Biome> holder) {
        return holder.unwrapKey().map(k -> k.location()).orElse(new ResourceLocation("unknown"));
    }

    static boolean isBiomeRegistryReady(MinecraftServer server) {
        return server.registryAccess().registry(Registries.BIOME).isPresent();
    }
}
