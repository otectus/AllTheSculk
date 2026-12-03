package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.Upstream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Optional;

import static com.otectus.allthesculk.Upstream.rl;

/**
 * The seven encounters, their entities (all phases), home landmark, native trigger and how the integration renews
 * them. Every renewal is local to the boss's own landmark or region and needs no other boss.
 */
public enum Boss {
    STALKER("stalker", List.of(rl(Upstream.DD, "stalker")), rl(Upstream.DD, "ancient_temple"),
            rl(Upstream.DD, "ancient_vase"), null, null, Renewal.Method.LURE),
    AGONY_SOUL("agony_soul", List.of(rl(Upstream.CALL, "agonysoul")), rl(Upstream.CALL, "ancientsacrificialbastion"),
            rl(Upstream.CALL, "stone_of_sacrificial"), rl(Upstream.CALL, "agonykey"), null, Renewal.Method.KILLS),
    MARBLE_GUARDIAN("marble_guardian", List.of(rl(Upstream.CALL, "injured_ancient_guard")), rl(Upstream.CALL, "marbleforge"),
            rl(Upstream.CALL, "corruptedstone"), rl(Upstream.CALL, "sorrowkey"), null, Renewal.Method.TEMPERING),
    DEEP_DARKEST_SPAWN("deep_darkest_spawn", List.of(rl(Upstream.CALL, "deepdarkestspawn"), rl(Upstream.CALL, "deepdarkestspwansecondphase")),
            rl(Upstream.CALL, "depthstemple"), rl(Upstream.CALL, "darkstone"), rl(Upstream.CALL, "abysskey"), null, Renewal.Method.DARKNESS),
    SCULK_GOLEM("sculk_golem", List.of(rl(Upstream.ARDA, "sculk_boss_1_t")), rl(Upstream.ARDA, "sculk_golem_boss_structure"),
            rl(Upstream.ARDA, "sculk_golem_spawner"), null, CoreKind.GOLEM, Renewal.Method.EXPERIENCE),
    SHADOW_HUNTER("shadow_hunter", List.of(rl(Upstream.ARDA, "shadow_hunter")), rl(Upstream.ARDA, "shadow_hunter_structure"),
            rl(Upstream.ARDA, "shadow_hunter_spawner"), null, CoreKind.SHADOW, Renewal.Method.VIGIL),
    RADIOACTIVE_WARDEN("radioactive_warden", List.of(rl(Upstream.ARDA, "radioactive_warden")), rl(Upstream.ARDA, "radioactive_warden_structure"),
            rl(Upstream.ARDA, "radioactive_warden_spawner"), null, CoreKind.RADIOACTIVE, Renewal.Method.IRRADIATION);

    public final String key;
    public final List<ResourceLocation> entities;
    public final ResourceKey<Structure> structure;
    /** Altar or spawner block that starts the fight (the vase for the Stalker). */
    public final ResourceLocation activator;
    /** Call's consumed key, or null. */
    public final ResourceLocation summonItem;
    public final CoreKind core;
    public final Renewal.Method method;

    Boss(String key, List<ResourceLocation> entities, ResourceLocation structure, ResourceLocation activator,
         ResourceLocation summonItem, CoreKind core, Renewal.Method method) {
        this.key = key;
        this.entities = entities;
        this.structure = ResourceKey.create(Registries.STRUCTURE, structure);
        this.activator = activator;
        this.summonItem = summonItem;
        this.core = core;
        this.method = method;
    }

    public boolean matches(Entity entity) {
        return entities.contains(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()));
    }

    public static Optional<Boss> of(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        for (Boss b : values()) if (b.entities.contains(id)) return Optional.of(b);
        return Optional.empty();
    }

    public static Optional<Boss> byActivator(ResourceLocation block) {
        for (Boss b : values()) if (b.activator.equals(block)) return Optional.of(b);
        return Optional.empty();
    }

    public static Optional<Boss> byCore(CoreKind kind) {
        for (Boss b : values()) if (b.core == kind) return Optional.of(b);
        return Optional.empty();
    }
}
