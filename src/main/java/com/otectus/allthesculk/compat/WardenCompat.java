package com.otectus.allthesculk.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Warden compatibility guards for Super Warden, One Warden For Each Ancient City, and Warden Reborn:
 * prevents player summons / custom Wardens from being replaced by Abyssal Warden or locking Overworld Ancient Cities,
 * and reports operator-recoverable loot blockers (such as disabled vanilla Warden loot on replacement Wardens).
 */
public final class WardenCompat {
    private WardenCompat() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !Integrations.Entry.WARDEN_REBORN.isActive()) return;
        if (!(event.getEntity() instanceof Warden warden) || event.loadedFromDisk()) return;
        if (SpellbooksCompat.isPlayerSummon(warden) || warden.getType() != EntityType.WARDEN) {
            warden.getPersistentData().putBoolean("wardenreborn_keep", true);
        }
    }

    static boolean isExemptFromBlockWardens(Warden warden) {
        return SpellbooksCompat.isPlayerSummon(warden)
                || !warden.level().dimension().equals(Level.OVERWORLD)
                || warden.getTags().contains("runecraft.daily_boss_arena")
                || warden.getPersistentData().getBoolean("PlaDailyBossDisableMobLoot");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !Integrations.Entry.ONE_WARDEN_PER_CITY.isActive()) return;
        if (!(event.getEntity() instanceof Warden warden)) return;
        if (!(event.getSource().getEntity() instanceof Player)) return;
        if (!isExemptFromBlockWardens(warden)) return;

        // BlockWardens keys its global kill list solely by X/Z across all dimensions; never let a player summon,
        // a non-Overworld Warden (e.g. Dungeons & Villages boss room), or an Overworld daily boss arena Warden
        // lock out an Overworld Ancient City shrieker.
        try {
            Class<?> bw = Class.forName("fr.shoqapik.blockwardens.BlockWardens", false, WardenCompat.class.getClassLoader());
            Field field = bw.getField("killedWardens");
            if (field.get(null) instanceof List<?> raw) {
                BlockPos target = new BlockPos(warden.getBlockX(), warden.getBlockY(), warden.getBlockZ());
                int idx = raw.lastIndexOf(target);
                if (idx >= 0) {
                    raw.remove(idx);
                    ModList.get().getModObjectById("blockwardens").ifPresent(modObj -> {
                        try {
                            Method save = bw.getDeclaredMethod("saveWardens");
                            save.setAccessible(true);
                            save.invoke(modObj);
                        } catch (Throwable ignored) {}
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    public static List<String> checkKeyRouteBlockers() {
        List<String> out = new ArrayList<>();
        if (!ModList.get().isLoaded("wardenreborn")) return out;
        try {
            Class<?> cfg = Class.forName("com.jastkub.wardenreborn.WRConfig", false, WardenCompat.class.getClassLoader());
            boolean replace = readBoolSpec(cfg, "replaceVanillaWarden", true);
            boolean rollLoot = readBoolSpec(cfg, "rollVanillaWardenLoot", true);
            if (replace && !rollLoot) {
                out.add("wardenreborn replaces vanilla Wardens while rollVanillaWardenLoot=false, blocking Heart of the Deep drops; set general.rollVanillaWardenLoot = true or general.replaceVanillaWarden = false in config/wardenreborn-common.toml");
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static List<String> verboseNotes() {
        List<String> notes = new ArrayList<>();
        ModList mods = ModList.get();
        if (mods.isLoaded("super_warden") && mods.isLoaded("resonant_synthesis")) {
            notes.add("warden compat: super_warden overrides vanilla SonicBoom AI; Resonant Synthesis amethyst-catalyst sonic conversion may not fire on Super Warden");
        }
        if (mods.isLoaded("wardenreborn") && mods.isLoaded("deeperdelight")) {
            notes.add("warden compat: AbyssalWarden is a separate entity class; Hushed I/II vibration suppression still applies while Warden-specific sight/sniff mixins target vanilla Warden only");
        }
        if (mods.isLoaded("blockwardens")) {
            notes.add("warden compat: blockwardens tracks killed Wardens across a 400-block Manhattan X/Z radius in Overworld; ATS guards non-Overworld Wardens and player summons");
        }
        return notes;
    }

    private static boolean readBoolSpec(Class<?> cls, String fieldName, boolean fallback) {
        try {
            Object v = cls.getField(fieldName).get(null);
            if (v instanceof ForgeConfigSpec.BooleanValue bv) return bv.get();
        } catch (Throwable ignored) {}
        return fallback;
    }
}
