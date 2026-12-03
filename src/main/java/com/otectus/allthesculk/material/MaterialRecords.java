package com.otectus.allthesculk.material;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The reviewed equalization mapping as small versioned records ({@code data/<ns>/allthesculk/materials/*.json}).
 * One record per material family: the canonical ID (or none, when every member is a deliberately distinct
 * material), the duplicate sources, the production surfaces it governs, explicit exceptions and the reason.
 *
 * <p>Validated on every load: format version, every ID present in the item registry, no source that is also a
 * canonical output (no cycles or chains), no source claimed by two records with different canonicals. A reload
 * with any error is rejected as a whole and the previous records stay active; the errors name the file and ID.
 * The records drive {@code /allthesculk material} and the startup report; the generated worldgen, recipes, tags and
 * the {@code allthesculk:canonical_award} loot modifier implement them (tools/gen_data.py writes both).</p>
 */
public final class MaterialRecords extends SimpleJsonResourceReloadListener {
    public record Record(int version, String family, Optional<ResourceLocation> canonical, List<ResourceLocation> sources,
                         List<String> contexts, List<ResourceLocation> exceptions, String treatment) {
        public static final Codec<Record> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("version").forGetter(Record::version),
                Codec.STRING.fieldOf("family").forGetter(Record::family),
                ResourceLocation.CODEC.optionalFieldOf("canonical").forGetter(Record::canonical),
                ResourceLocation.CODEC.listOf().fieldOf("sources").forGetter(Record::sources),
                Codec.STRING.listOf().optionalFieldOf("contexts", List.of()).forGetter(Record::contexts),
                ResourceLocation.CODEC.listOf().optionalFieldOf("exceptions", List.of()).forGetter(Record::exceptions),
                Codec.STRING.fieldOf("treatment").forGetter(Record::treatment)
        ).apply(i, Record::new));
    }

    private static final Gson GSON = new GsonBuilder().create();
    private static final MaterialRecords INSTANCE = new MaterialRecords();
    private volatile Map<ResourceLocation, Record> records = Map.of();
    private volatile List<String> lastErrors = List.of();

    private MaterialRecords() {
        super(GSON, "allthesculk/materials");
    }

    public static MaterialRecords get() {
        return INSTANCE;
    }

    public Map<ResourceLocation, Record> records() {
        return records;
    }

    public List<String> lastErrors() {
        return lastErrors;
    }

    /** The record that mentions {@code id} as canonical, source or exception. */
    public Optional<Map.Entry<ResourceLocation, Record>> find(ResourceLocation id) {
        return records.entrySet().stream().filter(e -> e.getValue().canonical().filter(id::equals).isPresent()
                || e.getValue().sources().contains(id) || e.getValue().exceptions().contains(id)).findFirst();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Record> parsed = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        files.forEach((file, json) -> Record.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(msg -> errors.add(file + ": " + msg))
                .ifPresent(r -> parsed.put(file, r)));
        errors.addAll(validate(parsed));
        if (!errors.isEmpty()) {
            errors.forEach(e -> AllTheSculk.LOGGER.error("[allthesculk] material record rejected: {}", e));
            AllTheSculk.LOGGER.error("[allthesculk] {} material record error(s); keeping the previous {} record(s)", errors.size(), records.size());
            lastErrors = List.copyOf(errors);
            return;
        }
        records = Collections.unmodifiableMap(parsed);
        lastErrors = List.of();
        AllTheSculk.LOGGER.info("[allthesculk] loaded {} material records", parsed.size());
    }

    static List<String> validate(Map<ResourceLocation, Record> recs) {
        List<String> errors = new ArrayList<>();
        Map<ResourceLocation, ResourceLocation> sourceToCanonical = new HashMap<>();
        Map<ResourceLocation, ResourceLocation> sourceOwner = new HashMap<>();
        recs.forEach((file, r) -> {
            if (r.version() != 1) errors.add(file + ": unsupported version " + r.version() + " (expected 1)");
            r.canonical().ifPresent(c -> { if (!ForgeRegistries.ITEMS.containsKey(c)) errors.add(file + ": canonical " + c + " is not a registered item"); });
            for (ResourceLocation s : r.sources()) {
                if (!ForgeRegistries.ITEMS.containsKey(s)) errors.add(file + ": source " + s + " is not a registered item");
                if (r.canonical().filter(s::equals).isPresent()) errors.add(file + ": " + s + " is both source and canonical");
                ResourceLocation prev = sourceOwner.put(s, file);
                ResourceLocation prevCanonical = sourceToCanonical.put(s, r.canonical().orElse(null));
                if (prev != null && !java.util.Objects.equals(prevCanonical, r.canonical().orElse(null))) {
                    errors.add(file + ": " + s + " already maps to " + prevCanonical + " in " + prev);
                }
            }
            for (ResourceLocation e : r.exceptions()) {
                if (!ForgeRegistries.ITEMS.containsKey(e)) errors.add(file + ": exception " + e + " is not a registered item");
            }
        });
        // A canonical output that is itself a source elsewhere would chain or cycle.
        recs.forEach((file, r) -> r.canonical().ifPresent(c -> {
            if (sourceToCanonical.containsKey(c) && sourceToCanonical.get(c) != null) {
                errors.add(file + ": canonical " + c + " is mapped again by " + sourceOwner.get(c) + " (chain/cycle)");
            }
        }));
        return errors;
    }
}
