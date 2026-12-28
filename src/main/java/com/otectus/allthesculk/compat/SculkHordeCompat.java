package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

/**
 * Reflection-safe compatibility bridge for Sculk Horde 0.12.7. Never awakens, scans, or alters Horde state.
 */
public final class SculkHordeCompat {
    private SculkHordeCompat() {}

    public static final TagKey<EntityType<?>> ALLY_ENTITIES =
            TagKey.create(Registries.ENTITY_TYPE, AllTheSculk.id("sculk_horde_allies"));

    private static final String SAVED_DATA_CLASS = "com.github.sculkhorde.core.ModSavedData";

    /**
     * Explicit data-driven faction affinity for Deeper and Darker, Call, and Arda sculk creatures under Sculk Horde's
     * {@code target_deeper_and_darker_entities} setting. Friendly player summons never become Horde allies.
     */
    public static boolean isHordeAllied(LivingEntity entity) {
        return Integrations.Entry.SCULK_HORDE.isActive()
                && entity != null
                && !SpellbooksCompat.isPlayerSummon(entity)
                && entity.getType().is(ALLY_ENTITIES);
    }

    public static boolean isHordeAwakened() {
        if (!ModList.get().isLoaded("sculkhorde")) return false;
        try {
            Class<?> cls = Class.forName(SAVED_DATA_CLASS, false, SculkHordeCompat.class.getClassLoader());
            Object saveData = cls.getMethod("getSaveData").invoke(null);
            if (saveData == null) return false;
            Method active = cls.getMethod("isHordeActive");
            return Boolean.TRUE.equals(active.invoke(saveData));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String describeHordeState() {
        if (!ModList.get().isLoaded("sculkhorde")) return "absent";
        try {
            Class<?> cls = Class.forName(SAVED_DATA_CLASS, false, SculkHordeCompat.class.getClassLoader());
            Object saveData = cls.getMethod("getSaveData").invoke(null);
            if (saveData == null) return "uninitialized";
            boolean unactivated = Boolean.TRUE.equals(cls.getMethod("isHordeUnactivated").invoke(saveData));
            boolean active = Boolean.TRUE.equals(cls.getMethod("isHordeActive").invoke(saveData));
            boolean defeated = Boolean.TRUE.equals(cls.getMethod("isHordeDefeated").invoke(saveData));
            if (defeated) return "defeated";
            if (active) return "active";
            if (unactivated) return "dormant (unactivated)";
            return "unknown";
        } catch (Throwable ignored) {
            return "unavailable";
        }
    }
}
