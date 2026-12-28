package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.ATSConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Metadata, enablement rules, dependency checks, and diagnostic snapshots for optional 0.3.0 integrations.
 * Never references optional mod classes directly.
 */
public final class Integrations {
    private Integrations() {}

    public enum Group {
        DIRECT_ADDON("Direct D&D Add-ons"),
        INDEPENDENT_SYSTEM("Independent Systems"),
        WARDEN_COMPAT("Warden Compatibility"),
        EXPANSION("Optional Merged Expansion");

        public final String label;

        Group(String label) {
            this.label = label;
        }
    }

    public enum State {
        ACTIVE,
        MOD_ABSENT,
        MISSING_DEPENDENCY,
        DISABLED_BY_CONFIG,
        OPT_IN_OFF,
        UNSUPPORTED_VERSION,
        CONFLICT
    }

    public enum Entry {
        DUNGEONS_AND_VILLAGES("dungeons_and_villages", Group.DIRECT_ADDON, "Dungeons And Villages: D&D",
                "pv_dav_darker_structures", List.of(), ATSConfig.ENABLE_DUNGEONS_AND_VILLAGES,
                new String[]{"integrations", "enableDungeonsAndVillages"}, false, List.of("compat_dungeons_dd")),
        RESONANT_SYNTHESIS("resonant_synthesis", Group.DIRECT_ADDON, "Resonant Synthesis",
                "resonant_synthesis", List.of(), ATSConfig.ENABLE_RESONANT_SYNTHESIS,
                new String[]{"integrations", "enableResonantSynthesis"}, false, List.of("compat_resonant_synthesis")),
        SPELLBOOKS("spellbooks", Group.DIRECT_ADDON, "D&D: Spellbooks",
                "darkermagic", List.of("irons_spellbooks"), ATSConfig.ENABLE_SPELLBOOKS,
                new String[]{"integrations", "enableSpellbooks"}, false, List.of("compat_spellbooks")),
        CATACLYSM_PROGRESSION("cataclysm_progression", Group.DIRECT_ADDON, "D&D to Cataclysm Progression",
                "deeper_and_darker_to_cataclysm", List.of("cataclysm"), ATSConfig.ENABLE_CATACLYSM_PROGRESSION,
                new String[]{"integrations", "enableCataclysmProgression"}, false,
                List.of("compat_cataclysm_progression", "compat_cataclysm_netherite_removal")),
        DELIGHT("delight", Group.DIRECT_ADDON, "D&D Delight",
                "deeperdelight", List.of("farmersdelight"), ATSConfig.ENABLE_DELIGHT,
                new String[]{"integrations", "enableDelight"}, false, List.of("compat_delight")),
        SOUL_ELYTRA_FUSION("soul_elytra_fusion", Group.DIRECT_ADDON, "Soul Elytra & Ignitium Fusion",
                "deeperenderelytra", List.of("cataclysm"), ATSConfig.ENABLE_SOUL_ELYTRA_FUSION,
                new String[]{"integrations", "enableSoulElytraFusion"}, false, List.of()),
        EMC_GUARD("emc_guard", Group.DIRECT_ADDON, "EMC for D&D",
                "deeperdarker_emc", List.of("projecte"), ATSConfig.ENABLE_EMC_GUARD,
                new String[]{"integrations", "enableEmcGuard"}, false, List.of("compat_emc_guard")),

        REGROWTH("regrowth", Group.INDEPENDENT_SYSTEM, "Deep Dark: Regrowth",
                "deep_dark_regrowth", List.of(), ATSConfig.ENABLE_REGROWTH,
                new String[]{"integrations", "enableRegrowth"}, false, List.of("compat_regrowth_ecology")),
        CREATE_DEEP_DARK("create_deep_dark", Group.INDEPENDENT_SYSTEM, "Create: Deep Dark",
                "create_deep_dark", List.of("create"), ATSConfig.ENABLE_CREATE_DEEP_DARK,
                new String[]{"integrations", "enableCreateDeepDark"}, false, List.of("compat_create_deep_dark")),
        DEEP_DARK_TRADER("deep_dark_trader", Group.INDEPENDENT_SYSTEM, "Deep Dark Trader",
                "deep_dark_trader", List.of(), ATSConfig.ENABLE_DEEP_DARK_TRADER,
                new String[]{"integrations", "enableDeepDarkTrader"}, false, List.of()),
        SCULK_HORDE("sculk_horde", Group.INDEPENDENT_SYSTEM, "Sculk Horde",
                "sculkhorde", List.of(), ATSConfig.ENABLE_SCULK_HORDE,
                new String[]{"integrations", "enableSculkHorde"}, false, List.of("compat_sculk_horde")),

        SUPER_WARDEN("super_warden", Group.WARDEN_COMPAT, "Epic Fight: Super Warden",
                "super_warden", List.of("epicfight"), ATSConfig.ENABLE_WARDEN_COMPAT,
                new String[]{"integrations", "enableWardenCompat"}, false, List.of()),
        ONE_WARDEN_PER_CITY("one_warden_per_city", Group.WARDEN_COMPAT, "One Warden For Each Ancient City",
                "blockwardens", List.of(), ATSConfig.ENABLE_WARDEN_COMPAT,
                new String[]{"integrations", "enableWardenCompat"}, false, List.of()),
        WARDEN_REBORN("warden_reborn", Group.WARDEN_COMPAT, "Warden Reborn",
                "wardenreborn", List.of(), ATSConfig.ENABLE_WARDEN_COMPAT,
                new String[]{"integrations", "enableWardenCompat"}, false, List.of()),

        BEYOND_DEEPEST_DARK("beyond_deepest_dark", Group.EXPANSION, "Beyond Deepest Dark (Merged)",
                "beyond_deepest_dark", List.of(), ATSConfig.ENABLE_BEYOND_DEEPEST_DARK_MERGE,
                new String[]{"integrations", "enableBeyondDeepestDarkMerge"}, true,
                List.of("compat_beyond_deepest_dark_merged"));

        public final String id;
        public final Group group;
        public final String displayName;
        public final String primaryMod;
        public final List<String> requiredDeps;
        public final ForgeConfigSpec.BooleanValue toggle;
        public final String[] configPath;
        public final boolean optIn;
        public final List<String> packIds;

        Entry(String id, Group group, String displayName, String primaryMod, List<String> requiredDeps,
              ForgeConfigSpec.BooleanValue toggle, String[] configPath, boolean optIn, List<String> packIds) {
            this.id = id;
            this.group = group;
            this.displayName = displayName;
            this.primaryMod = primaryMod;
            this.requiredDeps = requiredDeps;
            this.toggle = toggle;
            this.configPath = configPath;
            this.optIn = optIn;
            this.packIds = packIds;
        }

        public State state() {
            ModList mods = ModList.get();
            if (!mods.isLoaded(primaryMod)) return State.MOD_ABSENT;
            for (String dep : requiredDeps) {
                if (!mods.isLoaded(dep)) return State.MISSING_DEPENDENCY;
            }
            if (!ATSConfig.safeCommonBool(toggle, configPath)) {
                return optIn ? State.OPT_IN_OFF : State.DISABLED_BY_CONFIG;
            }
            return State.ACTIVE;
        }

        public boolean isActive() {
            return state() == State.ACTIVE;
        }

        public String inactiveReason() {
            return switch (state()) {
                case ACTIVE -> "active";
                case MOD_ABSENT -> primaryMod + " not loaded";
                case MISSING_DEPENDENCY -> "missing required dependency: " + missingDeps();
                case DISABLED_BY_CONFIG -> "disabled by config";
                case OPT_IN_OFF -> "opt-in profile OFF (unmerged upstream dimension intact)";
                case UNSUPPORTED_VERSION -> "unsupported mod version";
                case CONFLICT -> "conflicting mod combination";
            };
        }

        private List<String> missingDeps() {
            ModList mods = ModList.get();
            return requiredDeps.stream().filter(d -> !mods.isLoaded(d)).toList();
        }
    }

    public static Optional<String> versionOf(String modId) {
        return ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getVersion().toString());
    }

    public static String describeMod(String modId) {
        Optional<? extends ModContainer> c = ModList.get().getModContainerById(modId);
        return c.map(mc -> modId + "@" + mc.getModInfo().getVersion()).orElse(modId + "@absent");
    }

    public static List<Entry> activeEntries() {
        return Arrays.stream(Entry.values()).filter(Entry::isActive).toList();
    }

    public static List<String> detectConflicts() {
        List<String> notes = new ArrayList<>();
        ModList mods = ModList.get();
        if (mods.isLoaded("create")) {
            String createVer = versionOf("create").orElse("?");
            if (mods.isLoaded("resonant_synthesis") && createVer.startsWith("0.5.")) {
                notes.add("resonant_synthesis Create compat targets Create 6.0.x, but Create " + createVer + " is loaded");
            }
        }
        if (mods.isLoaded("super_warden") && mods.isLoaded("wardenreborn")) {
            notes.add("both super_warden and wardenreborn are loaded; Warden replacements may compete");
        }
        if (mods.isLoaded("blockwardens") && mods.isLoaded("wardenreborn")) {
            notes.add("both blockwardens and wardenreborn are loaded; wardenreborn already provides per-city limits natively");
        }
        if (mods.isLoaded("deeper_and_darker_to_cataclysm") && !ATSConfig.isProtectedEmcPolicy()
                && mods.isLoaded("deeperdarker_emc")) {
            notes.add("EMC policy is PASSTHROUGH while Cataclysm progression is loaded");
        }
        return notes;
    }
}
