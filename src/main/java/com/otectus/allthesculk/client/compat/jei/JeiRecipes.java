package com.otectus.allthesculk.client.compat.jei;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.boss.Boss;
import com.otectus.allthesculk.material.MaterialRecords;
import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.otectus.allthesculk.Upstream.rl;

/** The recipe objects shown by the four All the Sculk categories, built from registries and current config. */
final class JeiRecipes {
    private JeiRecipes() {}

    record Portal(ItemStack key, ItemStack frame) {}

    record Encounter(Boss boss, ItemStack trigger, ItemStack activator, ItemStack bossIcon, List<ItemStack> rewards, Component how) {}

    record Renewal(Boss boss, List<List<ItemStack>> inputs, ItemStack station, ItemStack output, Component how) {}

    record Material(ResourceLocation id, MaterialRecords.Record record, List<ItemStack> sources, ItemStack canonical, List<ItemStack> exceptions) {}

    static ItemStack stack(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    static ItemStack stack(ResourceLocation id, int count) {
        ItemStack s = stack(id);
        s.setCount(Math.max(1, Math.min(count, s.getMaxStackSize())));
        return s;
    }

    static Component place(Boss boss) {
        return Component.translatable("jei.allthesculk.place." + boss.key);
    }

    static List<ItemStack> rewards(Boss boss) {
        List<String> ids = switch (boss) {
            case STALKER -> List.of("deeperdarker:soul_crystal");
            case AGONY_SOUL -> List.of("callfromthedepth_:soulofagony", "callfromthedepth_:greatsoulessence");
            case MARBLE_GUARDIAN -> List.of("callfromthedepth_:soulofsorrow", "callfromthedepth_:greatsoulessence", "callfromthedepth_:energyinfernopowder");
            case DEEP_DARKEST_SPAWN -> List.of("callfromthedepth_:soulofabyss", "callfromthedepth_:greatsoulessence", "callfromthedepth_:lost_harmony");
            case SCULK_GOLEM -> List.of("sculks_of_arda:deep_dark_upgrade_template");
            case SHADOW_HUNTER -> List.of("sculks_of_arda:sculkerite_long_sword", "sculks_of_arda:deep_dark_upgrade_template");
            case RADIOACTIVE_WARDEN -> List.of("sculks_of_arda:radioactive_sculk_piece", "sculks_of_arda:radioactive_sculk_sensor_part",
                    "sculks_of_arda:radioactive_warden_claws", "sculks_of_arda:radioactive_sculk_arm");
        };
        return ids.stream().map(s -> stack(new ResourceLocation(s))).filter(s -> !s.isEmpty()).toList();
    }

    static ItemStack egg(Boss boss) {
        String id = switch (boss) {
            case STALKER -> "deeperdarker:stalker_spawn_egg";
            case AGONY_SOUL -> "callfromthedepth_:agonysoul_spawn_egg";
            case MARBLE_GUARDIAN -> "callfromthedepth_:injured_ancient_guard_spawn_egg";
            case DEEP_DARKEST_SPAWN -> "callfromthedepth_:deepdarkestspawn_spawn_egg";
            case SCULK_GOLEM -> "sculks_of_arda:sculk_golem_spawn_egg";
            case SHADOW_HUNTER -> "sculks_of_arda:shadow_hunter_spawn_egg";
            case RADIOACTIVE_WARDEN -> "sculks_of_arda:radioactive_warden_spawn_egg";
        };
        ItemStack s = stack(new ResourceLocation(id));
        s.setHoverName(Component.translatable("boss.allthesculk." + boss.key));
        return s;
    }

    static List<Portal> portals() {
        return List.of(new Portal(stack(Upstream.DEPTHS_KEY), new ItemStack(Items.REINFORCED_DEEPSLATE, 10)));
    }

    static List<Encounter> encounters() {
        List<Encounter> out = new ArrayList<>();
        for (Boss b : Boss.values()) {
            ItemStack trigger = b.summonItem != null ? stack(b.summonItem) : ItemStack.EMPTY;
            Component how = b == Boss.STALKER ? Component.translatable("jei.allthesculk.summon.stalker")
                    : b.summonItem != null ? Component.translatable("jei.allthesculk.summon.altar")
                    : Component.translatable("jei.allthesculk.summon.spawner");
            out.add(new Encounter(b, trigger, stack(b.activator), egg(b), rewards(b), how));
        }
        return out;
    }

    private static int cfg(java.util.function.Supplier<Integer> v, int fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    static List<Renewal> renewals() {
        List<Renewal> out = new ArrayList<>();
        out.add(new Renewal(Boss.STALKER, List.of(List.of(new ItemStack(ATSRegistries.ECHOING_LURE.get())), List.of(stack(Boss.STALKER.activator))),
                stack(Boss.STALKER.activator), egg(Boss.STALKER),
                Component.translatable("jei.allthesculk.renewal.lure", cfg(ATSConfig.LURE_RIPEN_SECONDS::get, 300) / 60)));
        out.add(new Renewal(Boss.AGONY_SOUL, List.of(List.of(new ItemStack(ATSRegistries.HOLLOW_AGONY_KEY.get()))), stack(Boss.AGONY_SOUL.activator),
                stack(Boss.AGONY_SOUL.summonItem), Component.translatable("jei.allthesculk.renewal.kills", cfg(ATSConfig.AGONY_KILLS::get, 40))));
        out.add(new Renewal(Boss.MARBLE_GUARDIAN, List.of(List.of(new ItemStack(ATSRegistries.UNFORGED_SORROW_KEY.get())), List.of(new ItemStack(Items.COAL, 15))),
                new ItemStack(Items.BLAST_FURNACE), stack(Boss.MARBLE_GUARDIAN.summonItem), Component.translatable("jei.allthesculk.renewal.tempering", 10)));
        out.add(new Renewal(Boss.DEEP_DARKEST_SPAWN, List.of(List.of(new ItemStack(ATSRegistries.DIM_ABYSS_KEY.get()))), stack(Boss.DEEP_DARKEST_SPAWN.activator),
                stack(Boss.DEEP_DARKEST_SPAWN.summonItem),
                Component.translatable("jei.allthesculk.renewal.darkness", cfg(ATSConfig.ABYSS_DARKNESS_SECONDS::get, 900) / 60)));
        int cat = cfg(ATSConfig.GOLEM_CATALYSTS::get, 4);
        out.add(new Renewal(Boss.SCULK_GOLEM, List.of(List.of(new ItemStack(Items.SCULK_CATALYST, Math.max(1, cat))), List.of(new ItemStack(Items.EXPERIENCE_BOTTLE))),
                new ItemStack(ATSRegistries.GOLEM_CORE_ITEM.get()), stack(Boss.SCULK_GOLEM.activator),
                Component.translatable("jei.allthesculk.renewal.experience", cat, cfg(ATSConfig.GOLEM_EXPERIENCE::get, 550))));
        out.add(new Renewal(Boss.SHADOW_HUNTER, List.of(tagStacks(com.otectus.allthesculk.boss.DormantCoreBlockEntity.TROPHIES, 4)),
                new ItemStack(ATSRegistries.SHADOW_CORE_ITEM.get()), stack(Boss.SHADOW_HUNTER.activator),
                Component.translatable("jei.allthesculk.renewal.vigil", cfg(ATSConfig.HUNTER_TROPHIES::get, 16),
                        cfg(ATSConfig.HUNTER_DISTINCT_TROPHIES::get, 4), cfg(ATSConfig.HUNTER_VIGIL_SECONDS::get, 1200) / 60)));
        out.add(new Renewal(Boss.RADIOACTIVE_WARDEN, List.of(tagStacks(com.otectus.allthesculk.boss.DormantCoreBlockEntity.FUEL, cfg(ATSConfig.RADIOACTIVE_FUEL::get, 8)),
                blockTagStacks(com.otectus.allthesculk.boss.DormantCoreBlockEntity.IRRADIATING, cfg(ATSConfig.RADIOACTIVE_MIN_BLOCKS::get, 8))),
                new ItemStack(ATSRegistries.RADIOACTIVE_CORE_ITEM.get()), stack(Boss.RADIOACTIVE_WARDEN.activator),
                Component.translatable("jei.allthesculk.renewal.irradiation", cfg(ATSConfig.RADIOACTIVE_FUEL::get, 8),
                        cfg(ATSConfig.RADIOACTIVE_MIN_BLOCKS::get, 8), cfg(ATSConfig.RADIOACTIVE_SECONDS::get, 600) / 60)));
        return out;
    }

    private static List<ItemStack> tagStacks(TagKey<Item> tag, int count) {
        List<ItemStack> out = new ArrayList<>();
        for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            ItemStack s = new ItemStack(holder.value());
            s.setCount(Math.max(1, Math.min(count, s.getMaxStackSize())));
            out.add(s);
        }
        return out;
    }

    private static List<ItemStack> blockTagStacks(TagKey<Block> tag, int count) {
        List<ItemStack> out = new ArrayList<>();
        for (var holder : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
            ItemStack s = new ItemStack(holder.value().asItem());
            if (s.isEmpty()) continue;
            s.setCount(Math.max(1, Math.min(count, s.getMaxStackSize())));
            out.add(s);
        }
        return out;
    }

    static List<Material> materials(Map<ResourceLocation, MaterialRecords.Record> records) {
        List<Material> out = new ArrayList<>();
        records.forEach((id, r) -> out.add(new Material(id, r,
                r.sources().stream().map(JeiRecipes::stack).filter(s -> !s.isEmpty()).toList(),
                r.canonical().map(JeiRecipes::stack).orElse(ItemStack.EMPTY),
                r.exceptions().stream().map(JeiRecipes::stack).filter(s -> !s.isEmpty()).toList())));
        return out;
    }

    static ResourceLocation uid(String path) {
        return AllTheSculk.id(path);
    }

    static ResourceLocation blockId(String ns, String path) {
        return rl(ns, path);
    }

    static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, AllTheSculk.id(path));
    }
}
