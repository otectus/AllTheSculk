package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.ATSConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Persists the world's integration profile in the Overworld so existing saves detect accidental profile
 * switches (such as turning the optional Beyond Deepest Dark merge on/off without backing up).
 */
public final class WorldProfileData extends SavedData {
    private static final String NAME = "allthesculk_profile";
    public static final String PROFILE_CORE = "core";
    public static final String PROFILE_MERGED_BDD = "merged_bdd";

    private String profile;
    private String firstLoadedVersion = "0.3.0";
    private String lastLoadedVersion = "0.3.0";
    private boolean ancientFallenDefeated;
    private final Set<String> seenIntegrations = new LinkedHashSet<>();

    public WorldProfileData() {
        this.profile = defaultConfiguredProfile();
        setDirty();
    }

    private WorldProfileData(String profile, String firstVer, String lastVer, boolean ancientFallenDefeated, Set<String> seen) {
        this.profile = profile;
        this.firstLoadedVersion = firstVer;
        this.lastLoadedVersion = lastVer;
        this.ancientFallenDefeated = ancientFallenDefeated;
        this.seenIntegrations.addAll(seen);
    }

    public static String defaultConfiguredProfile() {
        return Integrations.Entry.BEYOND_DEEPEST_DARK.isActive() ? PROFILE_MERGED_BDD : PROFILE_CORE;
    }

    public static boolean isMergedBddActive(MinecraftServer server) {
        return server != null
                && Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()
                && PROFILE_MERGED_BDD.equals(get(server).profile());
    }

    public static WorldProfileData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(WorldProfileData::load, WorldProfileData::new, NAME);
    }

    public static WorldProfileData load(CompoundTag tag) {
        String profile = tag.getString("profile");
        if (profile.isEmpty()) profile = PROFILE_CORE;
        String firstVer = tag.getString("firstVersion");
        if (firstVer.isEmpty()) firstVer = "0.3.0";
        String lastVer = tag.getString("lastVersion");
        if (lastVer.isEmpty()) lastVer = "0.3.0";
        boolean fallenDefeated = tag.getBoolean("ancientFallenDefeated");
        Set<String> seen = new LinkedHashSet<>();
        for (Tag entry : tag.getList("integrations", Tag.TAG_STRING)) {
            seen.add(entry.getAsString());
        }
        return new WorldProfileData(profile, firstVer, lastVer, fallenDefeated, seen);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("profile", profile);
        tag.putString("firstVersion", firstLoadedVersion);
        tag.putString("lastVersion", lastLoadedVersion);
        tag.putBoolean("ancientFallenDefeated", ancientFallenDefeated);
        ListTag list = new ListTag();
        for (String id : seenIntegrations) {
            list.add(StringTag.valueOf(id));
        }
        tag.put("integrations", list);
        return tag;
    }

    public String profile() {
        return profile;
    }

    public boolean isAncientFallenDefeated() {
        return ancientFallenDefeated;
    }

    public void markAncientFallenDefeated() {
        if (!ancientFallenDefeated) {
            ancientFallenDefeated = true;
            setDirty();
        }
    }

    public Set<String> seenIntegrations() {
        return Set.copyOf(seenIntegrations);
    }

    /** Records current active integrations and checks for unpermitted profile transitions. */
    public String reconcileAndCheckMismatch() {
        boolean allowUpgrade = ATSConfig.safeCommonBool(
                ATSConfig.BEYOND_DEEPEST_DARK_ALLOW_PROFILE_UPGRADE,
                "integrations", "beyondDeepestDarkAllowProfileUpgrade");
        return reconcile(defaultConfiguredProfile(), allowUpgrade);
    }

    public String reconcile(String configured, boolean allowUpgrade) {
        boolean changed = false;
        String warning = null;
        if (!profile.equals(configured)) {
            if (PROFILE_CORE.equals(profile) && PROFILE_MERGED_BDD.equals(configured) && allowUpgrade) {
                profile = PROFILE_MERGED_BDD;
                changed = true;
            } else {
                warning = "saved world profile is '" + profile + "', but config requests '" + configured
                        + "'; refusing silent profile rewrite";
            }
        }
        List<String> activeIds = Integrations.activeEntries().stream().map(e -> e.id).toList();
        if (seenIntegrations.addAll(activeIds)) changed = true;
        if (!"0.3.0".equals(lastLoadedVersion)) {
            lastLoadedVersion = "0.3.0";
            changed = true;
        }
        if (changed) setDirty();
        return warning;
    }
}
