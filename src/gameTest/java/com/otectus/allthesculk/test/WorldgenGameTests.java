package com.otectus.allthesculk.test;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.diag.Status;
import com.otectus.allthesculk.world.CavernJigsawStructure;
import com.otectus.allthesculk.world.FeatureOrder;
import com.otectus.allthesculk.world.OthersideGen;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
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

    private static NoiseColumn column(int airFrom, int airTo) {
        BlockState[] states = new BlockState[128];
        for (int y = 0; y < 128; y++) {
            states[y] = (y >= airFrom && y < airTo) ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        return new NoiseColumn(0, states);
    }

    @GameTest(template = "platform")
    public static void cavernJigsawRejectsSolidRockAndSelectsOpenCavern(GameTestHelper h) {
        var placement = new CavernJigsawStructure.CavernPlacement(18, 80, 8, -1, 6, 114, 3, true);

        // All-solid columns must be rejected rather than falling back to Y=49 inside stone.
        NoiseColumn[] solid = new NoiseColumn[9];
        for (int i = 0; i < 9; i++) solid[i] = column(-1, -1);
        h.assertTrue(CavernJigsawStructure.chooseBottom(placement, solid, 0, 128, 20, 6, 114).isEmpty(),
                "solid rock chunk must be rejected");

        // Open center/interior with all 4 perimeter columns solid must be rejected when requirePerimeterOpen=true.
        NoiseColumn[] sealed = new NoiseColumn[9];
        sealed[0] = column(30, 50);
        for (int i = 1; i <= 4; i++) sealed[i] = column(-1, -1);
        for (int i = 5; i < 9; i++) sealed[i] = column(30, 50);
        h.assertTrue(CavernJigsawStructure.chooseBottom(placement, sealed, 0, 128, 20, 6, 114).isEmpty(),
                "sealed pocket without open perimeter must be rejected");

        // Center + 1 perimeter + 2 interior columns open at Y=28..52 selects bottom 27 (floor 28 + offset -1).
        NoiseColumn[] open = new NoiseColumn[9];
        for (int i = 0; i < 9; i++) open[i] = column(-1, -1);
        open[0] = column(28, 52);
        open[1] = column(28, 52);
        open[5] = column(28, 52);
        open[6] = column(28, 52);
        OptionalInt chosen = CavernJigsawStructure.chooseBottom(placement, open, 0, 128, 20, 6, 114);
        h.assertTrue(chosen.isPresent() && chosen.getAsInt() == 27, "expected bottom 27, got " + chosen);

        // Tall structure on a high floor (Y=70) clamps below max_y=114 (114 - 60 + 1 = 55) so bedrock roof is untouched.
        NoiseColumn[] high = new NoiseColumn[9];
        for (int i = 0; i < 9; i++) high[i] = column(-1, -1);
        high[0] = column(70, 100);
        high[2] = column(70, 100);
        high[5] = column(70, 100);
        high[6] = column(70, 100);
        OptionalInt clamped = CavernJigsawStructure.chooseBottom(placement, high, 0, 128, 60, 6, 114);
        h.assertTrue(clamped.isPresent() && clamped.getAsInt() == 55, "expected clamped bottom 55, got " + clamped);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void othersideStructuresUseBeardBoxAndClearAir(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        var structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        int checked = 0;
        for (Map.Entry<ResourceKey<Structure>, Structure> e : structures.entrySet()) {
            ResourceLocation id = e.getKey().location();
            if (!id.getNamespace().equals(Upstream.CALL) && !id.getNamespace().equals(Upstream.ARDA)) continue;
            var holder = structures.getHolderOrThrow(e.getKey());
            if (holder.is(OthersideGen.EXCLUDED)) continue;
            h.assertTrue(e.getValue() instanceof CavernJigsawStructure, id + " must be CavernJigsawStructure");
            CavernJigsawStructure cavern = (CavernJigsawStructure) e.getValue();
            h.assertTrue(cavern.terrainAdaptation() == TerrainAdjustment.BEARD_BOX,
                    id + " must use beard_box, got " + cavern.terrainAdaptation());
            h.assertTrue(cavern.cavern().maxY() <= 114 && cavern.cavern().minY() >= 6,
                    id + " y bounds unsafe: " + cavern.cavern());
            h.assertTrue(cavern.cavern().minOpenColumns() >= 1, id + " must require open cavern columns");
            for (StructurePoolElement el : cavern.startPool().value().getShuffledTemplates(h.getLevel().random)) {
                JsonElement encoded = StructurePoolElement.CODEC.encodeStart(JsonOps.INSTANCE, el)
                        .result().orElseThrow(() -> new AssertionError("failed to encode pool element for " + id));
                h.assertTrue(!encoded.toString().contains("\"minecraft:air\""),
                        id + " start pool still ignores minecraft:air: " + encoded);
            }
            checked++;
        }
        h.assertTrue(checked == 23, "expected 23 integrated structures, checked " + checked);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void othersideBiomesHaveOthersideCaveCarver(GameTestHelper h) {
        var biomes = h.getLevel().getServer().registryAccess().registryOrThrow(Registries.BIOME);
        var tag = biomes.getTag(Status.OTHERSIDE_BIOMES).orElseThrow();
        ResourceLocation expectedCarver = new ResourceLocation(Upstream.DD, "cave");
        int count = 0;
        for (Holder<Biome> holder : tag) {
            boolean hasCave = false;
            for (var carver : holder.value().getGenerationSettings().getCarvers(GenerationStep.Carving.AIR)) {
                if (carver.unwrapKey().map(k -> k.location().equals(expectedCarver)).orElse(false)) {
                    hasCave = true;
                    break;
                }
            }
            h.assertTrue(hasCave, holder.unwrapKey().map(k -> k.location().toString()).orElse("?") + " missing deeperdarker:cave carver");
            count++;
        }
        int expectedBiomes = Integrations.Entry.BEYOND_DEEPEST_DARK.isActive() ? 27 : 21;
        h.assertTrue(count == expectedBiomes, "expected " + expectedBiomes + " Otherside biomes, checked " + count);
        h.succeed();
    }
}
