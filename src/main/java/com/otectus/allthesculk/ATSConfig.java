package com.otectus.allthesculk;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Three specs. COMMON is read while data packs and worlds load (recipe conditions, which dimensions exist), before a
 * world's server config exists. SERVER holds live, server-authoritative gameplay policy (portals, boss renewal) and is
 * per world. CLIENT holds the music director's switches.
 */
public final class ATSConfig {
    private ATSConfig() {}

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    // COMMON: optional recipes (evaluated by the allthesculk:config recipe condition at data pack load)
    public static final ForgeConfigSpec.BooleanValue ECHO_SHARD_SPLIT;
    public static final ForgeConfigSpec.BooleanValue ALTERNATIVE_SOUL_LAMP;
    public static final ForgeConfigSpec.BooleanValue MIXED_MASONRY;
    public static final ForgeConfigSpec.BooleanValue ECHO_RELIQUARY;
    public static final ForgeConfigSpec.BooleanValue BONUS_LOOT;
    // COMMON: world loading
    public static final ForgeConfigSpec.BooleanValue REMOVE_DONOR_DIMENSIONS;

    // COMMON: optional mod integrations
    public static final ForgeConfigSpec.BooleanValue ENABLE_DUNGEONS_AND_VILLAGES;
    public static final ForgeConfigSpec.DoubleValue DUNGEONS_REGIONAL_SUPPLY_CHANCE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_RESONANT_SYNTHESIS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SPELLBOOKS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CATACLYSM_PROGRESSION;
    public static final ForgeConfigSpec.BooleanValue CATACLYSM_DETERMINISTIC_NETHERITE_REMOVAL;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DELIGHT;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SOUL_ELYTRA_FUSION;
    public static final ForgeConfigSpec.BooleanValue ENABLE_EMC_GUARD;
    public static final ForgeConfigSpec.ConfigValue<String> EMC_POLICY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_REGROWTH;
    public static final ForgeConfigSpec.BooleanValue REGROWTH_ECOLOGICAL_BRIDGE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CREATE_DEEP_DARK;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DEEP_DARK_TRADER;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SCULK_HORDE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_WARDEN_COMPAT;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BEYOND_DEEPEST_DARK_MERGE;
    public static final ForgeConfigSpec.BooleanValue BEYOND_DEEPEST_DARK_ALLOW_PROFILE_UPGRADE;

    // SERVER: portal and travel policy
    public static final ForgeConfigSpec.BooleanValue KEY_CONSUMES_DURABILITY;
    public static final ForgeConfigSpec.BooleanValue HEART_IGNITES;
    public static final ForgeConfigSpec.BooleanValue SEAL_DONOR_PORTALS;
    public static final ForgeConfigSpec.BooleanValue CONVERT_LEGACY_PORTALS;
    public static final ForgeConfigSpec.BooleanValue LINKED_RETURNS;
    public static final ForgeConfigSpec.BooleanValue LOG_DIAGNOSTICS;

    // SERVER: boss renewal
    public static final ForgeConfigSpec.IntValue AGONY_KILLS;
    public static final ForgeConfigSpec.IntValue ABYSS_DARKNESS_SECONDS;
    public static final ForgeConfigSpec.IntValue GOLEM_CATALYSTS;
    public static final ForgeConfigSpec.IntValue GOLEM_EXPERIENCE;
    public static final ForgeConfigSpec.IntValue GOLEM_ABSORB_RADIUS;
    public static final ForgeConfigSpec.IntValue HUNTER_TROPHIES;
    public static final ForgeConfigSpec.IntValue HUNTER_DISTINCT_TROPHIES;
    public static final ForgeConfigSpec.IntValue HUNTER_VIGIL_SECONDS;
    public static final ForgeConfigSpec.IntValue HUNTER_MAX_LIGHT;
    public static final ForgeConfigSpec.IntValue RADIOACTIVE_FUEL;
    public static final ForgeConfigSpec.IntValue RADIOACTIVE_MIN_BLOCKS;
    public static final ForgeConfigSpec.IntValue RADIOACTIVE_SECONDS;
    public static final ForgeConfigSpec.IntValue LURE_RIPEN_SECONDS;
    public static final ForgeConfigSpec.IntValue SUMMON_GUARD_RADIUS;

    // CLIENT
    public static final ForgeConfigSpec.BooleanValue MUSIC_DIRECTOR;
    public static final ForgeConfigSpec.DoubleValue MUSIC_GAP_SCALE;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        common.comment("Optional content read when data packs load. Changing these requires /reload or a restart;",
                "a data pack can also override or remove the recipes and loot modifiers directly (docs/PACK_AUTHORS.md).")
              .push("content");
        ECHO_SHARD_SPLIT = common.comment("Shapeless recipe: 1 echo shard -> 9 Echo Shard Fragments (handle of the Depths key).")
                .define("echoShardSplit", true);
        ALTERNATIVE_SOUL_LAMP = common.comment("Alternative Soul Lamp: Full Soul + 4 iron nuggets + 2 Soul Dust + 2 Sculk Pieces.")
                .define("alternativeSoulLamp", true);
        MIXED_MASONRY = common.comment("Mixed masonry: 2 marble blocks + 2 grime bricks -> 1 marble bricks.")
                .define("mixedMasonry", true);
        ECHO_RELIQUARY = common.comment("Echo Reliquary display item: Sculk Crystal + Soul Dust + Echo Shard Fragment.")
                .define("echoReliquary", true);
        BONUS_LOOT = common.comment("Cross-mod bonus rolls in selected supply chests (additive; native loot is untouched).")
                .define("bonusLoot", true);
        common.pop();
        common.push("world");
        REMOVE_DONOR_DIMENSIONS = common.comment("Remove Call from the Depths' and Arda's Sculks' own dimensions from every world when it loads.",
                        "Their region files stay on disk; players saved there are moved to their respawn point or the world spawn.",
                        "Set false to keep them registered (sealed, operator access only). Takes effect on the next world load.")
                .define("removeDonorDimensions", true);
        common.pop();
        common.comment("Optional mod integrations (0.3.0). Auto-activate only when their external mods are installed,",
                "except merged Beyond Deepest Dark expansion which is opt-in (false by default).")
              .push("integrations");
        ENABLE_DUNGEONS_AND_VILLAGES = common.comment("Adapt Dungeons and Villages: Deeper and Darker dungeon placement to the integrated Otherside and add one optional regional supply roll.")
                .define("enableDungeonsAndVillages", true);
        DUNGEONS_REGIONAL_SUPPLY_CHANCE = common.comment("Chance (0.0 to 1.0) per qualifying dungeon supply chest for All the Sculk's small regional supply roll.")
                .defineInRange("dungeonsRegionalSupplyChance", 0.35, 0.0, 1.0);
        ENABLE_RESONANT_SYNTHESIS = common.comment("Extend Resonant Synthesis Otherside ores to compatible Call/Arda sculk stone habitats while keeping gloomslate and crystal deposits local.")
                .define("enableResonantSynthesis", true);
        ENABLE_SPELLBOOKS = common.comment("Adapt Deeper and Darker: Spellbooks Otherside ruin placement, summon/owner combat credit guards, and library hints.")
                .define("enableSpellbooks", true);
        ENABLE_CATACLYSM_PROGRESSION = common.comment("Integrate Deeper and Darker to Cataclysm Progression alongside All the Sculk without cross-wiring Resonant gear.")
                .define("enableCataclysmProgression", true);
        CATACLYSM_DETERMINISTIC_NETHERITE_REMOVAL = common.comment("Repair and enforce deterministic removal of verified direct Netherite -> Ignitium/Cursium bypass recipes when Cataclysm Progression is active. Set false to defer completely to upstream.")
                .define("cataclysmDeterministicNetheriteRemoval", true);
        ENABLE_DELIGHT = common.comment("Integrate Deeper and Darker Delight regional kitchen supply rolls, shard-to-stew hints, and stealth coordination.")
                .define("enableDelight", true);
        ENABLE_SOUL_ELYTRA_FUSION = common.comment("Integrate Deeper and Darker Soul Elytra with Cataclysm Ignitium Chestplate Fusion discovery hints and checks.")
                .define("enableSoulElytraFusion", true);
        ENABLE_EMC_GUARD = common.comment("Enable progression protection when EMC for Deeper and Darker and ProjectE are present.")
                .define("enableEmcGuard", true);
        EMC_POLICY = common.comment("EMC policy when EMC for Deeper and Darker is present: PROTECTED strips/blocks Heart, key, retired igniter, cores, spawners, templates, and boss keys; PASSTHROUGH defers cleanly to upstream values.")
                .defineInList("emcPolicy", "PROTECTED", List.of("PROTECTED", "PASSTHROUGH"));
        ENABLE_REGROWTH = common.comment("Enable Deep Dark: Regrowth compatibility (Stalker isolation, Deep Dark/Overworld safety, optional non-spreading flora loot).")
                .define("enableRegrowth", true);
        REGROWTH_ECOLOGICAL_BRIDGE = common.comment("When Deep Dark: Regrowth is active, include a conservative non-spreading ecological collectible in selected wet-decay or fungal supply loot.")
                .define("regrowthEcologicalBridge", true);
        ENABLE_CREATE_DEEP_DARK = common.comment("Enable Create: Deep Dark compatibility (conditional 9 Echo Shard Fragments <-> 1 Echo Shard lossless reassembly, yield verification).")
                .define("enableCreateDeepDark", true);
        ENABLE_DEEP_DARK_TRADER = common.comment("Enable Deep Dark Trader compatibility (weighted safe local trades added to Deep Dark Trader).")
                .define("enableDeepDarkTrader", true);
        ENABLE_SCULK_HORDE = common.comment("Enable Sculk Horde compatibility (explicit Call/Arda faction mapping and non-aggressive portal/altar protection).")
                .define("enableSculkHorde", true);
        ENABLE_WARDEN_COMPAT = common.comment("Enable Warden compatibility guards for Super Warden, One Warden For Each Ancient City, and Warden Reborn.")
                .define("enableWardenCompat", true);
        ENABLE_BEYOND_DEEPEST_DARK_MERGE = common.comment("Separately switchable world expansion: merge Beyond Deepest Dark into All the Sculk's Otherside climate grid. Default OFF; keep false on existing unmerged saves unless explicitly backed up and upgrading.")
                .define("enableBeyondDeepestDarkMerge", false);
        BEYOND_DEEPEST_DARK_ALLOW_PROFILE_UPGRADE = common.comment("Explicit opt-in allowing an existing unmerged save to upgrade when enableBeyondDeepestDarkMerge is true.")
                .define("beyondDeepestDarkAllowProfileUpgrade", false);
        common.pop();
        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder server = new ForgeConfigSpec.Builder();
        server.push("portal");
        KEY_CONSUMES_DURABILITY = server.comment("If false (default) the Depths key is reusable, so a return portal can always be relit.")
                .define("keyConsumesDurability", false);
        HEART_IGNITES = server.comment("Allow the Heart of the Deep to light Otherside frames itself (consumed). Default false: it is the heart of the Depths key.")
                .define("heartIgnites", false);
        SEAL_DONOR_PORTALS = server.comment("Only when removeDonorDimensions is false: refuse portal travel into Call's and Arda's dimensions.")
                .define("sealDonorPortals", true);
        CONVERT_LEGACY_PORTALS = server.comment("Relight old Depths/Sculk World portals as Otherside portals when touched or clicked with the key.")
                .define("convertLegacyPortals", true);
        LINKED_RETURNS = server.comment("Remember which portal each player entered through, so returning lands at the same Ancient City even when another city's portal is closer.")
                .define("linkedReturns", true);
        LOG_DIAGNOSTICS = server.comment("Log the integration status report once when the server starts.")
                .define("logDiagnosticsOnStart", true);
        server.pop();

        server.comment("Boss renewal: every boss can be fought again for a price. Defaults are tuned so each renewal takes",
                "roughly 15-25 minutes of play plus local materials (docs/BOSSES.md).").push("renewal");
        AGONY_KILLS = server.comment("Hostile kills in the Otherside that fill a Hollow Agony Key.").defineInRange("agonyKeyKills", 40, 1, 10000);
        ABYSS_DARKNESS_SECONDS = server.comment("Seconds a Dim Abyss Key must be carried in total darkness (block light 0) in the Otherside.")
                .defineInRange("abyssKeyDarknessSeconds", 900, 1, 86400);
        GOLEM_CATALYSTS = server.comment("Sculk catalysts that wake a Dormant Golem Core.").defineInRange("golemCatalysts", 4, 0, 64);
        GOLEM_EXPERIENCE = server.comment("Experience points a woken Golem Core must absorb (mob deaths nearby, or players sneak-using it).")
                .defineInRange("golemExperience", 550, 1, 100000);
        GOLEM_ABSORB_RADIUS = server.comment("Radius in blocks within which mob deaths feed a Golem Core.").defineInRange("golemAbsorbRadius", 10, 1, 32);
        HUNTER_TROPHIES = server.comment("Trophies (#allthesculk:hunter_trophies) offered to a Dormant Shadow Core.").defineInRange("hunterTrophies", 16, 1, 640);
        HUNTER_DISTINCT_TROPHIES = server.comment("Different trophy kinds among them.").defineInRange("hunterDistinctTrophies", 4, 1, 12);
        HUNTER_VIGIL_SECONDS = server.comment("Seconds the offered core must stay dark before the Shadow Hunter returns (1200 = one Minecraft day).")
                .defineInRange("hunterVigilSeconds", 1200, 1, 86400);
        HUNTER_MAX_LIGHT = server.comment("Highest block light at the core that still counts as dark.").defineInRange("hunterMaxLight", 3, 0, 15);
        RADIOACTIVE_FUEL = server.comment("Radioactive fuel items (#allthesculk:radioactive_fuel) fed to a Dormant Radioactive Core.")
                .defineInRange("radioactiveFuel", 8, 0, 640);
        RADIOACTIVE_MIN_BLOCKS = server.comment("Irradiating blocks (#allthesculk:irradiating) needed within 4 blocks of the core.")
                .defineInRange("radioactiveMinBlocks", 8, 1, 200);
        RADIOACTIVE_SECONDS = server.comment("Seconds of irradiation at the minimum block count (more blocks charge faster, up to 3x).")
                .defineInRange("radioactiveSeconds", 600, 1, 86400);
        LURE_RIPEN_SECONDS = server.comment("Seconds an Echoing Lure takes to awaken an Ancient Temple vase.").defineInRange("lureRipenSeconds", 300, 0, 86400);
        SUMMON_GUARD_RADIUS = server.comment("A summon is refused while the same boss is alive within this many blocks.").defineInRange("summonGuardRadius", 96, 0, 512);
        server.pop();
        SERVER_SPEC = server.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.push("music");
        MUSIC_DIRECTOR = client.comment("Play the Otherside's music through All the Sculk's director: habitat playlists mixing all three mods,",
                        "level-matched volumes, fades, boss themes for every boss. False restores each biome's own music.")
                .define("director", true);
        MUSIC_GAP_SCALE = client.comment("Multiplier for the silence between ambient tracks (0.5 = half as long, 2 = twice as long).")
                .defineInRange("gapScale", 1.0, 0.0, 10.0);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    /** True when the donor dimensions are removed; defaults to true if read before the COMMON config is loaded. */
    public static boolean donorDimensionsRemoved() {
        try {
            return REMOVE_DONOR_DIMENSIONS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** Safe server-config accessor for dual-sided events; falls back to false if server config is not loaded. */
    public static boolean heartIgnites() {
        try {
            return HEART_IGNITES.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    /** Safe server-config accessor for dual-sided events; falls back to 96 if server config is not loaded. */
    public static int summonGuardRadius() {
        try {
            return SUMMON_GUARD_RADIUS.get();
        } catch (IllegalStateException notLoaded) {
            return 96;
        }
    }

    /** Reads a COMMON boolean safely even during early AddPackFindersEvent before Forge finishes loading specs. */
    public static boolean safeCommonBool(ForgeConfigSpec.BooleanValue value, String... tomlPath) {
        try {
            if (COMMON_SPEC.isLoaded()) return value.get();
        } catch (IllegalStateException ignored) {}
        Object early = readEarlyCommonValue(tomlPath);
        return early instanceof Boolean b ? b : value.getDefault();
    }

    /** Reads a COMMON string safely even during early pack setup. */
    public static String safeCommonString(ForgeConfigSpec.ConfigValue<String> value, String... tomlPath) {
        try {
            if (COMMON_SPEC.isLoaded()) return value.get();
        } catch (IllegalStateException ignored) {}
        Object early = readEarlyCommonValue(tomlPath);
        return early instanceof String s ? s : value.getDefault();
    }

    public static String emcPolicy() {
        String raw = safeCommonString(EMC_POLICY, "integrations", "emcPolicy");
        return "PASSTHROUGH".equalsIgnoreCase(raw) ? "PASSTHROUGH" : "PROTECTED";
    }

    public static boolean isProtectedEmcPolicy() {
        return safeCommonBool(ENABLE_EMC_GUARD, "integrations", "enableEmcGuard")
                && "PROTECTED".equalsIgnoreCase(emcPolicy());
    }

    private static volatile Double dungeonsRegionalSupplyChanceOverride;
    private static volatile Boolean regrowthEcologicalBridgeOverride;

    /** GameTest-only runtime override for {@link #dungeonsRegionalSupplyChance()} avoiding disk TOML autosave races. */
    public static void setDungeonsRegionalSupplyChanceOverride(Double value) {
        dungeonsRegionalSupplyChanceOverride = value;
    }

    /** GameTest-only runtime override for {@link #regrowthEcologicalBridge()} avoiding disk TOML autosave races. */
    public static void setRegrowthEcologicalBridgeOverride(Boolean value) {
        regrowthEcologicalBridgeOverride = value;
    }

    public static double dungeonsRegionalSupplyChance() {
        Double override = dungeonsRegionalSupplyChanceOverride;
        if (override != null) return override;
        try {
            return DUNGEONS_REGIONAL_SUPPLY_CHANCE.get();
        } catch (IllegalStateException notLoaded) {
            return DUNGEONS_REGIONAL_SUPPLY_CHANCE.getDefault();
        }
    }

    public static boolean regrowthEcologicalBridge() {
        Boolean override = regrowthEcologicalBridgeOverride;
        if (override != null) return override;
        return safeCommonBool(REGROWTH_ECOLOGICAL_BRIDGE, "integrations", "regrowthEcologicalBridge");
    }

    private static Object readEarlyCommonValue(String... path) {
        if (path == null || path.length == 0) return null;
        try {
            Path file = FMLPaths.CONFIGDIR.get().resolve(AllTheSculk.MOD_ID + "-common.toml");
            if (!Files.isRegularFile(file)) return null;
            try (CommentedFileConfig cfg = CommentedFileConfig.of(file)) {
                cfg.load();
                return cfg.get(List.of(path));
            }
        } catch (Exception ignored) {
            return null;
        }
    }
}
