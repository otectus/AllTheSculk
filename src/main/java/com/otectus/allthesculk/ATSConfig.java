package com.otectus.allthesculk;

import net.minecraftforge.common.ForgeConfigSpec;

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
}
