package com.otectus.allthesculk.diag;

import com.otectus.allthesculk.Upstream;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Resolved-registry inventory for the three content mods: every registered ID per registry, plus each Otherside
 * biome's final (post Forge biome modifier) feature list per generation step and spawn lists per category. This is
 * the runtime half of the content manifest (docs/MANIFEST.md); the static half comes from the pinned archives.
 */
public final class InventoryDump {
    private InventoryDump() {}

    private static final Set<String> NAMESPACES = Set.of(Upstream.DD, Upstream.CALL, Upstream.ARDA, "allthesculk");

    public static Map<String, Object> build(MinecraftServer server) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", forge(ForgeRegistries.ITEMS));
        out.put("blocks", forge(ForgeRegistries.BLOCKS));
        out.put("entity_types", forge(ForgeRegistries.ENTITY_TYPES));
        out.put("fluids", forge(ForgeRegistries.FLUIDS));
        out.put("block_entity_types", forge(ForgeRegistries.BLOCK_ENTITY_TYPES));
        out.put("sound_events", forge(ForgeRegistries.SOUND_EVENTS));
        out.put("particle_types", forge(ForgeRegistries.PARTICLE_TYPES));
        out.put("feature_types", forge(ForgeRegistries.FEATURES));
        out.put("mob_effects", forge(ForgeRegistries.MOB_EFFECTS));
        out.put("tree_decorator_types", forge(ForgeRegistries.TREE_DECORATOR_TYPES));
        out.put("foliage_placer_types", forge(ForgeRegistries.FOLIAGE_PLACER_TYPES));
        out.put("biomes", dynamic(server, Registries.BIOME));
        out.put("placed_features", dynamic(server, Registries.PLACED_FEATURE));
        out.put("configured_features", dynamic(server, Registries.CONFIGURED_FEATURE));
        out.put("structures", dynamic(server, Registries.STRUCTURE));
        out.put("structure_sets", dynamic(server, Registries.STRUCTURE_SET));
        out.put("template_pools", dynamic(server, Registries.TEMPLATE_POOL));
        out.put("dimensions", server.levelKeys().stream().map(k -> k.location().toString()).sorted().toList());
        out.put("recipes", server.getRecipeManager().getRecipeIds().map(ResourceLocation::toString)
                .filter(InventoryDump::ours).sorted().toList());
        out.put("advancements", server.getAdvancements().getAllAdvancements().stream().map(a -> a.getId().toString())
                .filter(InventoryDump::ours).sorted().toList());
        out.put("loot_tables", server.getLootData().getKeys(net.minecraft.world.level.storage.loot.LootDataType.TABLE).stream()
                .map(ResourceLocation::toString).filter(InventoryDump::ours).sorted().toList());

        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        Registry<PlacedFeature> placed = server.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        Map<String, Object> resolved = new TreeMap<>();
        biomes.getTag(Status.OTHERSIDE_BIOMES).ifPresent(tag -> tag.forEach(holder -> {
            Biome biome = holder.value();
            Map<String, Object> b = new LinkedHashMap<>();
            List<List<String>> steps = new ArrayList<>();
            for (var set : biome.getGenerationSettings().features()) {
                steps.add(set.stream().map(h -> h.unwrapKey().map(k -> k.location().toString())
                        .orElseGet(() -> String.valueOf(placed.getKey(h.value())))).toList());
            }
            b.put("features", steps);
            Map<String, Object> spawns = new LinkedHashMap<>();
            for (MobCategory cat : MobCategory.values()) {
                List<String> list = biome.getMobSettings().getMobs(cat).unwrap().stream()
                        .map(InventoryDump::spawn).toList();
                if (!list.isEmpty()) spawns.put(cat.getName(), list);
            }
            b.put("spawns", spawns);
            resolved.put(holder.unwrapKey().map(k -> k.location().toString()).orElse("?"), b);
        }));
        out.put("otherside_biomes_resolved", resolved);
        return out;
    }

    private static String spawn(MobSpawnSettings.SpawnerData d) {
        return ForgeRegistries.ENTITY_TYPES.getKey(d.type) + " w" + d.getWeight().asInt() + " " + d.minCount + "-" + d.maxCount;
    }

    private static boolean ours(String id) {
        int i = id.indexOf(':');
        return i > 0 && NAMESPACES.contains(id.substring(0, i)) || id.startsWith("minecraft:chests/");
    }

    private static <T> Map<String, List<String>> forge(IForgeRegistry<T> registry) {
        return group(registry.getKeys().stream());
    }

    private static <T> Map<String, List<String>> dynamic(MinecraftServer server, ResourceKey<? extends Registry<T>> key) {
        return group(server.registryAccess().registryOrThrow(key).keySet().stream());
    }

    private static Map<String, List<String>> group(java.util.stream.Stream<ResourceLocation> ids) {
        return ids.filter(id -> NAMESPACES.contains(id.getNamespace()))
                .collect(Collectors.groupingBy(ResourceLocation::getNamespace, TreeMap::new,
                        Collectors.mapping(ResourceLocation::getPath, Collectors.collectingAndThen(Collectors.toList(), l -> l.stream().sorted().toList()))));
    }

    static String id(Holder<?> h) {
        return h.unwrapKey().map(k -> k.location().toString()).orElse("?");
    }
}
