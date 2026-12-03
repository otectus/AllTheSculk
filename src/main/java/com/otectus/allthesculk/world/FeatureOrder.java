package com.otectus.allthesculk.world;

import com.otectus.allthesculk.AllTheSculk;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Feature order for the Otherside generator that never stops world generation.
 *
 * <p>Vanilla sorts every placed feature of a dimension into one order per decoration step that agrees with the order
 * of every biome the dimension can place ({@link FeatureSorter#buildFeaturesPerStep}). When two biomes list two
 * features in opposite orders, no such order exists and the first chunk decorated in that dimension crashes with
 * "Feature order cycle found". The Otherside places the biomes of three mods that were never meant to share a
 * dimension, so one biome modifier from another mod or data pack that adds a feature some Otherside biomes already
 * have (in a different position) is enough to cause it.
 *
 * <p>{@link Guard} wraps the generator's memoized vanilla order. Vanilla's result is used whenever it exists, so
 * worlds without a cycle generate exactly as before (the order also seeds each feature's random). Only when vanilla
 * reports a cycle on the Otherside generator is the order rebuilt with {@link #build}: the same graph and the same
 * depth-first traversal as vanilla, except that an edge that would close a cycle is skipped and recorded. The
 * relaxed features are still placed, in an order that respects every other biome's order; the conflicts are logged
 * once and shown by {@code /allthesculk status}. Every other dimension keeps vanilla's behaviour, crash included.
 */
public final class FeatureOrder {
    private FeatureOrder() {}

    /** Mixed into {@link ChunkGenerator} by {@code ChunkGeneratorMixin}. */
    public interface Access {
        /** Computes the feature order if needed and returns the constraints relaxed on this generator. */
        List<Relaxed> allthesculk$relaxedFeatureOrder();
    }

    /**
     * One skipped ordering constraint: some biomes place {@code from} before {@code to} in {@code step}, while a
     * chain of other biomes' orders ({@code chain}, starting at {@code to} and ending at {@code from}) requires the
     * opposite. The final order follows the chain.
     */
    public record Relaxed(String step, String from, String to, List<String> fromBiomes, List<String> chain,
                          List<String> chainBiomes) {
        public String describe() {
            return step + ": " + from + " before " + to + " in " + names(fromBiomes) + " conflicts with "
                    + String.join(" -> ", chain) + " in " + names(chainBiomes) + "; kept the second order";
        }

        private static String names(List<String> biomes) {
            List<String> shown = biomes.size() <= 6 ? biomes : biomes.subList(0, 6);
            return "[" + String.join(", ", shown) + (biomes.size() > shown.size() ? ", +" + (biomes.size() - shown.size()) + " more" : "") + "]";
        }
    }

    public record Result(List<FeatureSorter.StepFeatureData> steps, List<Relaxed> relaxed) {}

    /** The generator's {@code featuresPerStep}: vanilla first, the tolerant order on the Otherside if vanilla fails. */
    public static final class Guard implements Supplier<List<FeatureSorter.StepFeatureData>> {
        private final ChunkGenerator generator;
        private final Supplier<List<FeatureSorter.StepFeatureData>> vanilla;
        private final BiomeSource biomeSource;
        private final Function<Holder<Biome>, List<HolderSet<PlacedFeature>>> features;
        private volatile List<FeatureSorter.StepFeatureData> value;
        private volatile List<Relaxed> relaxed = List.of();

        public Guard(ChunkGenerator generator, Supplier<List<FeatureSorter.StepFeatureData>> vanilla,
                     BiomeSource biomeSource, Function<Holder<Biome>, List<HolderSet<PlacedFeature>>> features) {
            this.generator = generator;
            this.vanilla = vanilla;
            this.biomeSource = biomeSource;
            this.features = features;
        }

        @Override
        public List<FeatureSorter.StepFeatureData> get() {
            List<FeatureSorter.StepFeatureData> v = value;
            if (v == null) {
                synchronized (this) {
                    v = value;
                    if (v == null) value = v = compute();
                }
            }
            return v;
        }

        public List<Relaxed> relaxed() {
            return relaxed;
        }

        private List<FeatureSorter.StepFeatureData> compute() {
            try {
                return vanilla.get();
            } catch (IllegalStateException e) {
                // The generator is fully constructed by now, so its noise settings can be checked here.
                if (!isCycle(e) || !OthersideGen.isOtherside(generator)) throw e;
                Result result = build(List.copyOf(biomeSource.possibleBiomes()), features, FeatureOrder::biomeName);
                relaxed = result.relaxed();
                AllTheSculk.LOGGER.warn("[allthesculk] The Otherside's biomes list {} pair(s) of placed features in opposite orders, which"
                        + " would stop world generation with \"Feature order cycle found\". Usually another mod or data pack adds a feature"
                        + " that some Otherside biomes already have. All the Sculk keeps every feature and only relaxes these constraints:",
                        result.relaxed().size());
                result.relaxed().forEach(r -> AllTheSculk.LOGGER.warn("[allthesculk]   {}", r.describe()));
                return result.steps();
            }
        }
    }

    public static boolean isCycle(IllegalStateException e) {
        return e.getMessage() != null && e.getMessage().startsWith("Feature order cycle found");
    }

    public static String biomeName(Holder<Biome> biome) {
        return biome.unwrapKey().map(k -> k.location().toString()).orElse("<inline biome>");
    }

    private static String featureName(Holder<PlacedFeature> feature) {
        return feature.unwrapKey().map(k -> k.location().toString()).orElse("<inline feature>");
    }

    private static String stepName(int step) {
        GenerationStep.Decoration[] steps = GenerationStep.Decoration.values();
        return step < steps.length ? steps[step].getSerializedName() : "step " + step;
    }

    /** Equal nodes have equal (index, step); the index comes from an equal {@link PlacedFeature}, as in vanilla. */
    private record Node(int index, int step, PlacedFeature feature) {}

    private record Edge(Node from, Node to) {}

    /**
     * {@link FeatureSorter#buildFeaturesPerStep} without the failure: identical nodes (step, first-seen index of an
     * equal {@link PlacedFeature}), edges, traversal and output, except that an edge leading back into the current
     * depth-first path is skipped and recorded. Without a cycle the result equals vanilla's.
     */
    public static <T> Result build(List<T> sources, Function<T, List<HolderSet<PlacedFeature>>> toFeatures, Function<T, String> sourceName) {
        Object2IntMap<PlacedFeature> indices = new Object2IntOpenHashMap<>();
        Map<PlacedFeature, String> names = new HashMap<>();
        Comparator<Node> order = Comparator.comparingInt(Node::step).thenComparingInt(Node::index);
        Map<Node, Set<Node>> graph = new TreeMap<>(order);
        Map<Edge, Set<String>> edgeSources = new HashMap<>();
        int steps = 0;

        for (T source : sources) {
            List<Node> flat = new ArrayList<>();
            List<HolderSet<PlacedFeature>> features = toFeatures.apply(source);
            steps = Math.max(steps, features.size());
            for (int step = 0; step < features.size(); step++) {
                for (Holder<PlacedFeature> holder : features.get(step)) {
                    PlacedFeature feature = holder.value();
                    int index = indices.computeIfAbsent(feature, f -> indices.size());
                    names.putIfAbsent(feature, featureName(holder));
                    flat.add(new Node(index, step, feature));
                }
            }
            for (int i = 0; i < flat.size(); i++) {
                Set<Node> next = graph.computeIfAbsent(flat.get(i), n -> new TreeSet<>(order));
                if (i < flat.size() - 1) {
                    next.add(flat.get(i + 1));
                    edgeSources.computeIfAbsent(new Edge(flat.get(i), flat.get(i + 1)), e -> new LinkedHashSet<>()).add(sourceName.apply(source));
                }
            }
        }

        Set<Node> done = new TreeSet<>(order);
        List<Node> path = new ArrayList<>();
        Set<Node> onPath = new TreeSet<>(order);
        List<Node> sorted = new ArrayList<>();
        List<Relaxed> relaxed = new ArrayList<>();
        for (Node start : graph.keySet()) {
            if (!done.contains(start)) visit(start, graph, done, path, onPath, sorted, relaxed, edgeSources, names);
        }

        Collections.reverse(sorted);
        List<FeatureSorter.StepFeatureData> result = new ArrayList<>(steps);
        for (int step = 0; step < steps; step++) {
            int s = step;
            List<PlacedFeature> list = sorted.stream().filter(n -> n.step() == s).map(Node::feature).toList();
            result.add(new FeatureSorter.StepFeatureData(list,
                    Util.createIndexLookup(list, size -> new Object2IntOpenCustomHashMap<>(size, Util.identityStrategy()))));
        }
        return new Result(List.copyOf(result), List.copyOf(relaxed));
    }

    /** {@code net.minecraft.util.Graph#depthFirstSearch}, recording and skipping back edges instead of failing. */
    private static void visit(Node node, Map<Node, Set<Node>> graph, Set<Node> done, List<Node> path, Set<Node> onPath,
                              List<Node> sorted, List<Relaxed> relaxed, Map<Edge, Set<String>> edgeSources,
                              Map<PlacedFeature, String> names) {
        path.add(node);
        onPath.add(node);
        for (Node next : graph.getOrDefault(node, Set.of())) {
            if (done.contains(next)) continue;
            if (onPath.contains(next)) {
                relaxed.add(relax(node, next, path, edgeSources, names));
                continue;
            }
            visit(next, graph, done, path, onPath, sorted, relaxed, edgeSources, names);
        }
        path.remove(path.size() - 1);
        onPath.remove(node);
        done.add(node);
        sorted.add(node);
    }

    private static Relaxed relax(Node from, Node to, List<Node> path, Map<Edge, Set<String>> edgeSources, Map<PlacedFeature, String> names) {
        int start = 0;
        while (start < path.size() && !path.get(start).equals(to)) start++;
        List<Node> chain = path.subList(start, path.size());
        Set<String> chainBiomes = new LinkedHashSet<>();
        for (int i = 0; i + 1 < chain.size(); i++) {
            chainBiomes.addAll(edgeSources.getOrDefault(new Edge(chain.get(i), chain.get(i + 1)), Set.of()));
        }
        return new Relaxed(stepName(from.step()), names.get(from.feature()), names.get(to.feature()),
                List.copyOf(edgeSources.getOrDefault(new Edge(from, to), Set.of())),
                chain.stream().map(n -> names.get(n.feature())).toList(), List.copyOf(chainBiomes));
    }
}
