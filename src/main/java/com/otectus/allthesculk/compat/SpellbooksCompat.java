package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.Upstream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Set;

/**
 * Reflection-safe compatibility bridge for Deeper and Darker: Spellbooks & Iron's Spells 'n Spellbooks.
 * Distinguishes friendly player summons from wild enemies, attributes summon kills to their owning player, and
 * ensures summoned Wardens/creatures cannot drop a Heart of the Deep or progression items.
 */
public final class SpellbooksCompat {
    private SpellbooksCompat() {}

    private static final String IMagicSummon_CLASS = "io.redspace.ironsspellbooks.entity.mobs.IMagicSummon";
    private static final Set<ResourceLocation> SUMMON_TYPES = Set.of(
            Upstream.rl("darkermagic", "summoned_warden"),
            Upstream.rl("darkermagic", "summoned_shattered"),
            Upstream.rl("darkermagic", "summoned_sculk_snapper"),
            Upstream.rl("darkermagic", "summoned_sculk_centipede")
    );
    private static final Set<ResourceLocation> FORBIDDEN_SUMMON_DROPS = Set.of(
            Upstream.HEART_OF_THE_DEEP,
            Upstream.DEPTHS_KEY,
            Upstream.SCULK_PIECE,
            Upstream.ECHO_FRAGMENT
    );

    private static volatile boolean lookupDone = false;
    private static volatile @Nullable Class<?> magicSummonClass;
    private static volatile @Nullable Method getSummonerMethod;

    private static void initReflection() {
        if (lookupDone) return;
        try {
            Class<?> cls = Class.forName(IMagicSummon_CLASS, false, SpellbooksCompat.class.getClassLoader());
            Method m = cls.getMethod("getSummoner");
            magicSummonClass = cls;
            getSummonerMethod = m;
        } catch (Throwable ignored) {
            magicSummonClass = null;
            getSummonerMethod = null;
        }
        lookupDone = true;
    }

    /** True if the entity is a Spellbooks magic summon (or darker magic's summoned entity types, even offline-owner). */
    public static boolean isPlayerSummon(@Nullable Entity entity) {
        if (entity == null) return false;
        initReflection();
        if (magicSummonClass != null && magicSummonClass.isInstance(entity)) {
            return true;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (id != null && SUMMON_TYPES.contains(id)) {
            return true;
        }
        return entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null
                && id != null && ("darkermagic".equals(id.getNamespace()) || "irons_spellbooks".equals(id.getNamespace()));
    }

    /** Resolves direct player attacker or owning player of a summon / ownable entity. */
    public static @Nullable ServerPlayer resolveKillCreditPlayer(@Nullable DamageSource source) {
        if (source == null) return null;
        Entity direct = source.getEntity();
        if (direct instanceof ServerPlayer sp) return sp;
        Entity instant = source.getDirectEntity();
        if (instant instanceof ServerPlayer sp) return sp;
        LivingEntity owner = resolveSummoner(direct);
        if (owner instanceof ServerPlayer sp) return sp;
        if (direct instanceof OwnableEntity ownable && ownable.getOwner() instanceof ServerPlayer sp) return sp;
        return null;
    }

    public static @Nullable LivingEntity resolveSummoner(@Nullable Entity summon) {
        if (summon == null) return null;
        initReflection();
        if (magicSummonClass != null && getSummonerMethod != null && magicSummonClass.isInstance(summon)) {
            try {
                Object res = getSummonerMethod.invoke(summon);
                return res instanceof LivingEntity le ? le : null;
            } catch (Throwable ignored) {
                return null;
            }
        }
        return summon instanceof OwnableEntity ownable ? ownable.getOwner() : null;
    }

    /** Defense in depth: friendly summons must never drop a Heart of the Deep or key progression items. */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !isPlayerSummon(victim)) return;
        event.getDrops().removeIf(itemEntity -> {
            ItemStack stack = itemEntity.getItem();
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
            return itemId != null && FORBIDDEN_SUMMON_DROPS.contains(itemId);
        });
    }
}
