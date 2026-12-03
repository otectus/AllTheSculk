package com.otectus.allthesculk.test;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.world.FeatureOrder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** The Otherside's feature order: identical to vanilla without a cycle, never a crash with one. */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorldgenGameTests {

    private static ChunkGenerator generator(MinecraftServer server, ResourceKey<Level> dimension) {
        return server.getLevel(dimension).getChunkSource().getGenerator();
    }

    private static List<Holder<Biome>> biomes(ChunkGenerator gen) {
        return List.copyOf(gen.getBiomeSource().possibleBiomes());
    }

    /**
     * The real Otherside feature lists plus one feature a pack might add: vanilla's upper fossil appended to the
     * black birch forest's underground structures. Other Otherside biomes place that fossil before Arda's diamond
     * geode, while the black birch forest places the geode first, so vanilla reports a cycle.
     */
    private static Function<Holder<Biome>, List<HolderSet<PlacedFeature>>> withCycle(MinecraftServer server) {
        Holder<PlacedFeature> fossil = server.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getHolderOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation("minecraft", "fossil_upper")));
        int step = GenerationStep.Decoration.UNDERGROUND_STRUCTURES.ordinal();
        return biome -> {
            List<HolderSet<PlacedFeature>> features = biome.value().getGenerationSettings().features();
            if (!biome.is(ResourceKey.create(Registries.BIOME, new ResourceLocation(Upstream.ARDA, "black_birch_forest")))) return features;
            List<HolderSet<PlacedFeature>> copy = new ArrayList<>(features);
            List<Holder<PlacedFeature>> structures = new ArrayList<>(features.get(step).stream().toList());
            structures.add(fossil);
            copy.set(step, HolderSet.direct(structures));
            return copy;
        };
    }

    @GameTest(template = "platform")
    public static void othersideFeatureOrderMatchesVanillaWithoutCycle(GameTestHelper h) {
        ChunkGenerator gen = generator(h.getLevel().getServer(), Upstream.OTHERSIDE);
        List<Holder<Biome>> biomes = biomes(gen);
        Function<Holder<Biome>, List<HolderSet<PlacedFeature>>> features = b -> b.value().getGenerationSettings().features();
        List<FeatureSorter.StepFeatureData> vanilla = FeatureSorter.buildFeaturesPerStep(biomes, features, true);
        FeatureOrder.Result ours = FeatureOrder.build(biomes, features, FeatureOrder::biomeName);
        h.assertTrue(ours.relaxed().isEmpty(), "nothing relaxed without a cycle: " + ours.relaxed());
        h.assertTrue(vanilla.size() == ours.steps().size(), "same step count");
        for (int step = 0; step < vanilla.size(); step++) {
            List<PlacedFeature> a = vanilla.get(step).features(), b = ours.steps().get(step).features();
            h.assertTrue(a.size() == b.size(), "step " + step + " size");
            for (int i = 0; i < a.size(); i++) {
                h.assertTrue(a.get(i) == b.get(i), "step " + step + " position " + i + " differs from vanilla");
                h.assertTrue(ours.steps().get(step).indexMapping().applyAsInt(b.get(i)) == i, "index mapping");
            }
        }
        h.assertTrue(((FeatureOrder.Access) gen).allthesculk$relaxedFeatureOrder().isEmpty(), "live Otherside order is vanilla's");
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void othersideFeatureOrderSurvivesACycle(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ChunkGenerator otherside = generator(server, Upstream.OTHERSIDE);
        List<Holder<Biome>> biomes = biomes(otherside);
        Function<Holder<Biome>, List<HolderSet<PlacedFeature>>> cyclic = withCycle(server);

        boolean vanillaFails;
        try {
            FeatureSorter.buildFeaturesPerStep(biomes, cyclic, false);
            vanillaFails = false;
        } catch (IllegalStateException e) {
            vanillaFails = FeatureOrder.isCycle(e);
        }
        h.assertTrue(vanillaFails, "the test lists really contain a cycle");

        // The guard on the Otherside generator falls back to the tolerant order.
        FeatureOrder.Guard guard = new FeatureOrder.Guard(otherside, () -> FeatureSorter.buildFeaturesPerStep(biomes, cyclic, true),
                otherside.getBiomeSource(), cyclic);
        List<FeatureSorter.StepFeatureData> steps = guard.get();
        h.assertTrue(guard.relaxed().size() == 1, "one constraint relaxed: " + guard.relaxed());
        FeatureOrder.Relaxed r = guard.relaxed().get(0);
        h.assertTrue(r.to().equals("minecraft:fossil_upper") && r.fromBiomes().equals(List.of("sculks_of_arda:black_birch_forest")),
                "the relaxed pair is the added fossil: " + r.describe());

        // Every feature of every biome is placed, and every biome's order holds except for the relaxed pair.
        int violations = 0;
        for (Holder<Biome> biome : biomes) {
            List<HolderSet<PlacedFeature>> lists = cyclic.apply(biome);
            for (int step = 0; step < lists.size(); step++) {
                FeatureSorter.StepFeatureData data = steps.get(step);
                int previous = -1;
                for (Holder<PlacedFeature> f : lists.get(step)) {
                    int at = data.features().indexOf(f.value());
                    h.assertTrue(at >= 0, FeatureOrder.biomeName(biome) + " lost a feature in step " + step);
                    if (at < previous) violations++;
                    previous = at;
                }
            }
        }
        h.assertTrue(violations == 1, "only the relaxed pair is out of order (" + violations + ")");

        // Any other generator keeps vanilla's failure.
        ChunkGenerator overworld = generator(server, Level.OVERWORLD);
        FeatureOrder.Guard other = new FeatureOrder.Guard(overworld, () -> { throw new IllegalStateException("Feature order cycle found"); },
                overworld.getBiomeSource(), b -> b.value().getGenerationSettings().features());
        boolean rethrown;
        try {
            other.get();
            rethrown = false;
        } catch (IllegalStateException e) {
            rethrown = true;
        }
        h.assertTrue(rethrown, "other dimensions keep vanilla's behaviour");
        h.succeed();
    }
}
