package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Reflection-safe ProjectE adapter for progression-guard verification and diagnostics.
 * Never links against ProjectE at compile time.
 */
public final class ProjectECompat {
    private ProjectECompat() {}

    private static final String IEMC_PROXY_CLASS = "moze_intel.projecte.api.proxy.IEMCProxy";

    /** Items that must stay free of EMC under PROTECTED policy so players cannot transmute away progression steps. */
    public static final List<ResourceLocation> PROTECTED_PROGRESSION_ITEMS = List.of(
            Upstream.HEART_OF_THE_DEEP,
            Upstream.DEPTHS_KEY,
            Upstream.ARDA_IGNITER,
            Upstream.SCULK_PIECE,
            Upstream.ECHO_FRAGMENT,
            Upstream.rl(Upstream.DD, "warden_upgrade_smithing_template"),
            Upstream.rl(Upstream.DD, "ancient_vase"),
            Upstream.rl(Upstream.CALL, "agonykey"),
            Upstream.rl(Upstream.CALL, "sorrowkey"),
            Upstream.rl(Upstream.CALL, "abysskey"),
            Upstream.rl(AllTheSculk.MOD_ID, "hollow_agony_key"),
            Upstream.rl(AllTheSculk.MOD_ID, "unforged_sorrow_key"),
            Upstream.rl(AllTheSculk.MOD_ID, "dim_abyss_key"),
            Upstream.rl(AllTheSculk.MOD_ID, "echoing_lure"),
            Upstream.rl(AllTheSculk.MOD_ID, "golem_core"),
            Upstream.rl(AllTheSculk.MOD_ID, "shadow_core"),
            Upstream.rl(AllTheSculk.MOD_ID, "radioactive_core"),
            Upstream.rl(Upstream.ARDA, "sculk_golem_spawner"),
            Upstream.rl(Upstream.ARDA, "shadow_hunter_spawner"),
            Upstream.rl(Upstream.ARDA, "radioactive_warden_spawner"),
            new ResourceLocation("minecraft", "spawner")
    );

    private static volatile boolean lookupDone = false;
    private static volatile @Nullable Object proxyInstance;
    private static volatile @Nullable Method getValueItemMethod;

    private static void initReflection() {
        if (lookupDone) return;
        try {
            Class<?> cls = Class.forName(IEMC_PROXY_CLASS, false, ProjectECompat.class.getClassLoader());
            Object inst = cls.getField("INSTANCE").get(null);
            Method m = cls.getMethod("getValue", Item.class);
            proxyInstance = inst;
            getValueItemMethod = m;
        } catch (Throwable ignored) {
            proxyInstance = null;
            getValueItemMethod = null;
        }
        lookupDone = true;
    }

    public static boolean isProxyAvailable() {
        initReflection();
        return proxyInstance != null && getValueItemMethod != null;
    }

    public static long getEmcValue(ResourceLocation itemId) {
        initReflection();
        if (proxyInstance == null || getValueItemMethod == null) return -1L;
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) return -1L;
        try {
            Object val = getValueItemMethod.invoke(proxyInstance, item);
            return val instanceof Long l ? l : 0L;
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    public static List<String> findProtectedBypasses() {
        List<String> bypasses = new ArrayList<>();
        if (!isProxyAvailable()) return bypasses;
        for (ResourceLocation id : PROTECTED_PROGRESSION_ITEMS) {
            long emc = getEmcValue(id);
            if (emc > 0L) {
                bypasses.add(id + "=" + emc);
            }
        }
        return bypasses;
    }
}
