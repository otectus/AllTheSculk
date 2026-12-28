package com.otectus.allthesculk.diag;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import com.otectus.allthesculk.compat.ConditionalPacks;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.compat.ProjectECompat;
import com.otectus.allthesculk.compat.SculkHordeCompat;
import com.otectus.allthesculk.compat.WardenCompat;
import com.otectus.allthesculk.compat.WorldProfileData;
import com.otectus.allthesculk.material.MaterialRecords;
import com.otectus.allthesculk.portal.DonorDimensions;
import com.otectus.allthesculk.portal.PortalLinks;
import com.otectus.allthesculk.world.CavernJigsawStructure;
import com.otectus.allthesculk.world.FeatureOrder;
import com.otectus.allthesculk.world.OthersideGen;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The integration status report behind {@code /allthesculk status} and the startup log line: resolved versions,
 * data pack order, the active Otherside biome source and how many intended habitats it can place, the default key
 * recipe, portal policy, structure handling and material record validity. Cheap: no sampling, no chunk access.
 */
public final class Status {
    private Status() {}

    public static final TagKey<Biome> OTHERSIDE_BIOMES = TagKey.create(Registries.BIOME, AllTheSculk.id("otherside"));

    public record Report(List<String> lines, List<String> problems) {}

    public static Report build(MinecraftServer server) {
        return build(server, false);
    }

    public static Report build(MinecraftServer server, boolean verbose) {
        List<String> lines = new ArrayList<>();
        List<String> problems = new ArrayList<>();

        lines.add("versions: " + String.join(", ", List.of("forge", "deeperdarker", "callfromthedepth_", "sculks_of_arda", "geckolib", AllTheSculk.MOD_ID)
                .stream().map(id -> id + "=" + ModList.get().getModContainerById(id).map(c -> c.getModInfo().getVersion().toString()).orElse("MISSING"))
                .toList()));

        List<String> packs = List.copyOf(server.getPackRepository().getSelectedIds());
        int self = packs.indexOf("mod:" + AllTheSculk.MOD_ID);
        boolean above = self >= 0 && List.of("mod:deeperdarker", "mod:callfromthedepth_", "mod:sculks_of_arda").stream().allMatch(p -> packs.indexOf(p) < self);
        lines.add("data pack order: mod:allthesculk at " + self + " of " + packs.size() + (above ? " (above all three content mods)" : " (NOT above the content mods)"));
        if (!above) problems.add("mod:allthesculk is not above the three content mods in the selected data packs; integrated overrides are inactive");

        for (ResourceLocation id : List.of(Upstream.DEPTHS_KEY, Upstream.SCULK_PIECE, Upstream.WARDEN_CARAPACE, Upstream.ECHO_FRAGMENT,
                Upstream.HEART_OF_THE_DEEP, Upstream.ARDA_IGNITER)) {
            if (!Upstream.present(id, false)) problems.add("missing item " + id);
        }
        for (ResourceLocation id : List.of(Upstream.OTHERSIDE_PORTAL, Upstream.DEPTH_PORTAL, Upstream.SCULK_WORLD_PORTAL)) {
            if (!Upstream.present(id, true)) problems.add("missing block " + id);
        }

        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        Set<ResourceLocation> intended = biomes.getTag(OTHERSIDE_BIOMES).map(set -> set.stream()
                .map(h -> h.unwrapKey().orElseThrow().location()).collect(Collectors.toCollection(java.util.TreeSet::new)))
                .orElse(new java.util.TreeSet<>());
        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        if (otherside == null) {
            problems.add("deeperdarker:otherside is not loaded");
        } else {
            ChunkGenerator gen = otherside.getChunkSource().getGenerator();
            Set<ResourceLocation> placeable = gen.getBiomeSource().possibleBiomes().stream()
                    .map(h -> h.unwrapKey().map(k -> k.location()).orElse(null)).collect(Collectors.toCollection(java.util.TreeSet::new));
            long enabled = intended.stream().filter(placeable::contains).count();
            lines.add("otherside: generator=" + gen.getClass().getSimpleName() + " settings="
                    + (OthersideGen.isOtherside(gen) ? Upstream.OTHERSIDE_NOISE.location() : "OTHER")
                    + " biome_source=" + gen.getBiomeSource().getClass().getSimpleName()
                    + " placeable=" + placeable.size() + " intended_habitats_enabled=" + enabled + "/" + intended.size());
            int expectedBiomes = Integrations.Entry.BEYOND_DEEPEST_DARK.isActive() ? 27 : 21;
            if (intended.size() != expectedBiomes) problems.add("#allthesculk:otherside has " + intended.size() + " biomes (expected " + expectedBiomes + ")");
            List<ResourceLocation> missing = intended.stream().filter(b -> !placeable.contains(b)).toList();
            if (!missing.isEmpty()) problems.add("integrated biome source is not active; not placeable: " + missing
                    + " (a data pack or older save overrides deeperdarker:otherside; see docs/UPGRADING.md)");
            // Builds the feature order now (it is otherwise built on the first decorated chunk), so a conflict between
            // the biomes' feature lists is reported at startup rather than on the first visit.
            try {
                List<FeatureOrder.Relaxed> relaxed = ((FeatureOrder.Access) gen).allthesculk$relaxedFeatureOrder();
                lines.add("otherside feature order: " + (relaxed.isEmpty() ? "consistent"
                        : relaxed.size() + " conflicting pair(s) relaxed (added by another mod or data pack; generation continues)"));
                relaxed.forEach(r -> lines.add("  " + r.describe()));
            } catch (IllegalStateException e) {
                // Only reachable when a pack replaces the Otherside with a generator on other noise settings.
                problems.add("otherside feature order: " + e.getMessage() + " (the dimension does not use deeperdarker:otherside"
                        + " noise settings, so All the Sculk cannot repair it)");
            }
        }

        Optional<? extends Recipe<?>> key = server.getRecipeManager().byKey(Upstream.KEY_RECIPE);
        if (key.isEmpty()) {
            problems.add("key recipe " + Upstream.KEY_RECIPE + " is missing or disabled");
        } else {
            ItemStack out = key.get().getResultItem(server.registryAccess());
            List<String> inputs = key.get().getIngredients().stream().filter(i -> !i.isEmpty())
                    .map(Status::describe).toList();
            lines.add("key recipe: " + Upstream.KEY_RECIPE + " -> " + out.getCount() + "x " + ForgeRegistries.ITEMS.getKey(out.getItem()) + " from " + inputs);
            if (!Upstream.is(out, Upstream.DEPTHS_KEY)) problems.add("key recipe does not output " + Upstream.DEPTHS_KEY);
        }
        lines.add("optional recipes: " + List.of("echo_shard_split", "alternative_soul_lamp", "mixed_marble_bricks", "echo_reliquary").stream()
                .map(r -> r + "=" + (server.getRecipeManager().byKey(AllTheSculk.id(r)).isPresent() ? "on" : "off")).toList()
                + ", legacy igniter recipe=" + (server.getRecipeManager().byKey(new ResourceLocation(Upstream.ARDA, "ancient_world_portal_igniter_craft")).isPresent() ? "on" : "off"));

        lines.add("portal policy: single igniter=" + Upstream.DEPTHS_KEY + ", reusable=" + !ATSConfig.KEY_CONSUMES_DURABILITY.get()
                + ", heart ignites=" + ATSConfig.HEART_IGNITES.get() + ", donor dimensions " + (DonorDimensions.absent(server) ? "removed" : "registered (sealed=" + ATSConfig.SEAL_DONOR_PORTALS.get() + ")")
                + ", legacy portals relit=" + ATSConfig.CONVERT_LEGACY_PORTALS.get() + ", linked returns=" + ATSConfig.LINKED_RETURNS.get()
                + ", links=" + PortalLinks.get(server).linkCount() + ", anchors=" + PortalLinks.get(server).anchorCount());

        Registry<Structure> structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        long cavern = structures.stream().filter(s -> s instanceof CavernJigsawStructure).count();
        int excluded = structures.getTag(OthersideGen.EXCLUDED).map(t -> t.size()).orElse(0);
        lines.add("structures: cavern-placed=" + cavern + " excluded_from_otherside=" + excluded);

        MaterialRecords mats = MaterialRecords.get();
        lines.add("materials: records=" + mats.records().size() + " canonical families="
                + mats.records().values().stream().filter(r -> r.canonical().isPresent()).count()
                + " invalid=" + mats.lastErrors().size());
        mats.lastErrors().forEach(e -> problems.add("material: " + e));

        WorldProfileData profile = WorldProfileData.get(server);
        String profileWarning = profile.reconcileAndCheckMismatch();
        if (profileWarning != null) problems.add(profileWarning);
        List<Integrations.Entry> activeIntegrations = Integrations.activeEntries();
        lines.add("world profile: " + profile.profile()
                + " | active integrations (" + activeIntegrations.size() + "): "
                + (activeIntegrations.isEmpty() ? "none" : activeIntegrations.stream().map(e -> e.id).collect(Collectors.joining(", "))));
        if (ModList.get().isLoaded("deeperdarker_emc")) {
            lines.add("emc policy: " + ATSConfig.emcPolicy()
                    + (ATSConfig.isProtectedEmcPolicy() ? " (progression items guarded)" : " (PASSTHROUGH - upstream EMC active)"));
            if (ATSConfig.isProtectedEmcPolicy()) {
                List<String> bypasses = ProjectECompat.findProtectedBypasses();
                if (!bypasses.isEmpty()) {
                    problems.add("EMC progression bypasses detected (override or pregenerated cache): " + String.join(", ", bypasses));
                }
            }
        }
        List<String> expectedPacks = ConditionalPacks.expectedActivePackIds();
        if (!expectedPacks.isEmpty()) {
            List<String> missingPacks = expectedPacks.stream().filter(id -> !packs.contains(id)).toList();
            lines.add("compat packs (" + expectedPacks.size() + "): " + String.join(", ", expectedPacks));
            if (!missingPacks.isEmpty()) {
                problems.add("expected built-in compat packs not selected: " + missingPacks);
            }
            for (String cid : expectedPacks) {
                int cidx = packs.indexOf(cid);
                if (self >= 0 && cidx >= 0 && cidx < self) {
                    problems.add("compat pack " + cid + " sits below mod:allthesculk (" + cidx + " < " + self + ")");
                }
            }
        }
        if (ModList.get().isLoaded(BeyondDeepestDarkCompat.MOD_ID)) {
            if (WorldProfileData.isMergedBddActive(server)) {
                lines.add("beyond deepest dark: merged into Otherside (27 biomes; legacy dimension kept for recovery; Ancient Fallen defeated=" + profile.isAncientFallenDefeated() + ")");
            } else if (Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
                lines.add("beyond deepest dark: merge requested but saved profile is '" + profile.profile() + "' (legacy dimension intact)");
            } else {
                lines.add("beyond deepest dark: unmerged (independent dimension beyond_deepest_dark:darkbeyond intact; opt-in merge OFF)");
            }
        }
        if (ModList.get().isLoaded("sculkhorde")) {
            lines.add("sculk horde: state=" + SculkHordeCompat.describeHordeState());
        }
        problems.addAll(WardenCompat.checkKeyRouteBlockers());
        Integrations.detectConflicts().forEach(c -> problems.add("integration conflict: " + c));
        if (verbose) {
            WardenCompat.verboseNotes().forEach(lines::add);
            lines.add("selected packs (" + packs.size() + "): " + String.join(" -> ", packs));
            for (Integrations.Entry entry : Integrations.Entry.values()) {
                lines.add("  [" + entry.group.label + "] " + entry.id + ": state=" + entry.state()
                        + " (" + Integrations.describeMod(entry.primaryMod) + "; " + entry.inactiveReason() + ")");
            }
        }
        return new Report(lines, problems);
    }

    private static String describe(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? "<empty>" : String.valueOf(ForgeRegistries.ITEMS.getKey(items[0].getItem())) + (items.length > 1 ? "|+" + (items.length - 1) : "");
    }

    public static String biomeId(Holder<Biome> h) {
        return h.unwrapKey().map(k -> k.location().toString()).orElse("?");
    }
}
