package com.otectus.allthesculk.test;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.boss.Boss;
import com.otectus.allthesculk.boss.RenewalItem;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import com.otectus.allthesculk.compat.ConditionalPacks;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.compat.ProjectECompat;
import com.otectus.allthesculk.compat.SpellbooksCompat;
import com.otectus.allthesculk.compat.WorldProfileData;
import com.otectus.allthesculk.diag.Status;
import com.otectus.allthesculk.registry.ATSRegistries;
import com.otectus.allthesculk.world.CavernJigsawStructure;
import com.otectus.allthesculk.world.FeatureOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Core integration infrastructure + Priority Group 1 (#1-#7) regression tests. */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatGroup1GameTests {

    private static List<ResourceLocation> oreFeatures(Registry<Biome> biomes, ResourceLocation biomeId) {
        Biome biome = biomes.get(biomeId);
        if (biome == null) return List.of();
        var steps = biome.getGenerationSettings().features();
        int idx = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        if (idx >= steps.size()) return List.of();
        List<ResourceLocation> out = new ArrayList<>();
        for (Holder<PlacedFeature> holder : steps.get(idx)) {
            holder.unwrapKey().map(ResourceKey::location).ifPresent(out::add);
        }
        return out;
    }

    private static BlockPos othersidePocket(ServerLevel otherside, int x) {
        BlockPos base = new BlockPos(x, 60, 9300);
        otherside.setChunkForced(base.getX() >> 4, base.getZ() >> 4, true);
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-3, -2, -3), base.offset(3, 4, 3))) {
            boolean inside = Math.abs(p.getX() - base.getX()) <= 1 && Math.abs(p.getZ() - base.getZ()) <= 1
                    && p.getY() >= base.getY() && p.getY() <= base.getY() + 2;
            otherside.setBlock(p, inside ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), 3);
        }
        return base;
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void coreStatusAndVerboseDiagnostics(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        Status.Report concise = Status.build(server);
        h.assertTrue(concise.problems().isEmpty(), "status problems: " + concise.problems());
        Status.Report verbose = Status.build(server, true);
        h.assertTrue(verbose.problems().isEmpty(), "verbose status problems: " + verbose.problems());
        String joined = String.join("\n", verbose.lines());
        String expectedProfile = WorldProfileData.defaultConfiguredProfile();
        h.assertTrue(joined.contains("world profile: " + expectedProfile),
                "expected " + expectedProfile + " world profile in verbose status");
        h.assertTrue(joined.contains("beyond_deepest_dark: state=MOD_ABSENT")
                        || joined.contains("beyond_deepest_dark: state=OPT_IN_OFF")
                        || joined.contains("beyond_deepest_dark: state=ACTIVE"),
                "expected beyond_deepest_dark status line");
        List<String> selected = List.copyOf(server.getPackRepository().getSelectedIds());
        int self = selected.indexOf("mod:" + AllTheSculk.MOD_ID);
        h.assertTrue(self >= 0, "mod:allthesculk missing from selected packs: " + selected);
        for (String expected : ConditionalPacks.expectedActivePackIds()) {
            int idx = selected.indexOf(expected);
            h.assertTrue(idx > self, "compat pack " + expected + " must be selected above mod:allthesculk: " + selected);
        }
        assertProfileModsLoaded(h, System.getProperty("allthesculk.optionalProfile", ""));
        h.succeed();
    }

    private static void assertProfileModsLoaded(GameTestHelper h, String profile) {
        if (profile.isEmpty()) return;
        List<String> expectedMods = switch (profile) {
            case "dungeons" -> List.of("pv_dav_darker_structures");
            case "resonant_nocreate" -> List.of("resonant_synthesis");
            case "resonant_create6" -> List.of("resonant_synthesis", "create");
            case "spellbooks_a", "spellbooks_b" -> List.of("darkermagic", "irons_spellbooks");
            case "cataclysm" -> List.of("deeper_and_darker_to_cataclysm", "cataclysm");
            case "cataclysm_tools" -> List.of("deeper_and_darker_to_cataclysm", "cataclysm_tools", "cataclysm_weaponery");
            case "delight" -> List.of("deeperdelight", "farmersdelight");
            case "soul_elytra" -> List.of("deeperenderelytra", "cataclysm");
            case "emc" -> List.of("deeperdarker_emc", "projecte");
            case "adventure_set" -> List.of("pv_dav_darker_structures", "resonant_synthesis", "darkermagic", "irons_spellbooks");
            case "full_expedition" -> List.of("pv_dav_darker_structures", "resonant_synthesis", "darkermagic",
                    "irons_spellbooks", "deeper_and_darker_to_cataclysm", "cataclysm", "deeperdelight",
                    "farmersdelight", "deeperenderelytra", "create_deep_dark", "create", "deep_dark_trader");
            case "regrowth" -> List.of("deep_dark_regrowth");
            case "create_dd_05", "create_dd_60" -> List.of("create_deep_dark", "create");
            case "trader" -> List.of("deep_dark_trader");
            case "trader_delight" -> List.of("deep_dark_trader", "deeperdelight", "farmersdelight");
            case "sculk_horde" -> List.of("sculkhorde");
            case "super_warden" -> List.of("super_warden", "epicfight", "epic_fight_avalon");
            case "one_warden" -> List.of("blockwardens");
            case "warden_reborn" -> List.of("wardenreborn");
            case "beyond_unmerged", "beyond_merged" -> List.of("beyond_deepest_dark");
            default -> List.of();
        };
        for (String mod : expectedMods) {
            h.assertTrue(ModList.get().isLoaded(mod),
                    "optionalProfile=" + profile + " expected mod loaded, but absent: " + mod);
        }
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void worldProfilePersistedAsCore(GameTestHelper h) {
        WorldProfileData data = WorldProfileData.get(h.getLevel().getServer());
        String expected = WorldProfileData.defaultConfiguredProfile();
        h.assertTrue(expected.equals(data.profile()), "unexpected profile: " + data.profile() + " (expected " + expected + ")");
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void compatPacksStayInactiveWithoutOptionalMods(GameTestHelper h) {
        List<String> selected = List.copyOf(h.getLevel().getServer().getPackRepository().getSelectedIds());
        List<String> compat = selected.stream().filter(id -> id.startsWith(AllTheSculk.MOD_ID + ":compat_")).toList();
        if (ModList.get().isLoaded(BeyondDeepestDarkCompat.MOD_ID) && !Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            h.assertTrue(!compat.contains(AllTheSculk.MOD_ID + ":compat_beyond_deepest_dark_merged"),
                    "merged Beyond pack must stay inactive when opt-in merge is OFF: " + compat);
        }
        if (!Integrations.activeEntries().isEmpty() || ModList.get().isLoaded(BeyondDeepestDarkCompat.MOD_ID)) {
            h.succeed();
            return;
        }
        h.assertTrue(compat.isEmpty(), "compat packs must stay inactive without optional mods: " + compat);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void dungeonsAndVillagesCompat(GameTestHelper h) {
        if (!Integrations.Entry.DUNGEONS_AND_VILLAGES.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        Registry<Structure> structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String path : List.of("dungeon_deeperdarker_gloom", "dungeon_deeperdarker_hard",
                "dungeon_deeperdarker_sculk", "village_deeperdarker_echoing")) {
            Structure s = structures.get(new ResourceLocation("pv", path));
            h.assertTrue(s instanceof CavernJigsawStructure, "pv:" + path + " must use CavernJigsawStructure, was " + s);
        }
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        TagKey<Biome> gloomTag = TagKey.create(Registries.BIOME, AllTheSculk.id("has_structure/pv/dungeon_deeperdarker_gloom"));
        var gloomBiomes = biomes.getTag(gloomTag).orElseThrow().stream()
                .map(b -> b.unwrapKey().orElseThrow().location()).toList();
        h.assertTrue(gloomBiomes.contains(new ResourceLocation(Upstream.CALL, "deepdepth")),
                "gloom dungeon should include callfromthedepth_:deepdepth: " + gloomBiomes);
        Registry<StructureSet> sets = server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        StructureSet sculkSet = sets.get(new ResourceLocation("pv", "dungeon_deeperdarker_sculk"));
        h.assertTrue(sculkSet != null, "pv:dungeon_deeperdarker_sculk structure_set missing");

        LootTable sculkDungeonLoot = server.getLootData().getLootTable(new ResourceLocation("pv", "dungeon/sculk_dungeon"));
        LootParams params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        try {
            ATSConfig.setDungeonsRegionalSupplyChanceOverride(0.0);
            int marbleAtZero = 0;
            for (int i = 0; i < 40; i++) {
                for (ItemStack st : sculkDungeonLoot.getRandomItems(params)) {
                    if (Upstream.is(st, Upstream.rl(Upstream.CALL, "marble_block"))
                            || Upstream.is(st, Upstream.rl(Upstream.CALL, "jawsappleeat"))) {
                        marbleAtZero += st.getCount();
                    }
                }
            }
            ATSConfig.setDungeonsRegionalSupplyChanceOverride(1.0);
            int supplyAtOne = 0;
            for (int i = 0; i < 60; i++) {
                for (ItemStack st : sculkDungeonLoot.getRandomItems(params)) {
                    ResourceLocation key = ForgeRegistries.ITEMS.getKey(st.getItem());
                    if (key != null && (key.equals(Upstream.rl(Upstream.CALL, "marble_block"))
                            || key.equals(Upstream.rl(Upstream.ARDA, "black_birch_planks"))
                            || key.equals(Upstream.rl(Upstream.CALL, "jawsappleeat")))) {
                        supplyAtOne += st.getCount();
                    }
                }
            }
            h.assertTrue(marbleAtZero == 0, "regional supply leaked at 0.0 chance: " + marbleAtZero);
            h.assertTrue(supplyAtOne > 0, "regional supply produced nothing at 1.0 chance");
        } finally {
            ATSConfig.setDungeonsRegionalSupplyChanceOverride(null);
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void resonantSynthesisCompat(GameTestHelper h) {
        if (!Integrations.Entry.RESONANT_SYNTHESIS.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        ResourceLocation sculkOre = new ResourceLocation("resonant_synthesis", "otherside_sculk_ore");
        ResourceLocation othersideOre = new ResourceLocation("resonant_synthesis", "sculk_stone_otherside_ore");

        for (ResourceLocation host : List.of(
                Upstream.rl(Upstream.CALL, "deepamethistforest"),
                Upstream.rl(Upstream.ARDA, "mushroom_sculk_forest"),
                Upstream.rl(Upstream.ARDA, "sculk_plains"))) {
            List<ResourceLocation> feats = oreFeatures(biomes, host);
            h.assertTrue(feats.contains(sculkOre) && feats.contains(othersideOre),
                    "missing Resonant Synthesis ores in " + host + ": " + feats);
        }
        for (ResourceLocation excluded : List.of(
                Upstream.rl(Upstream.CALL, "deepmagma"),
                Upstream.rl(Upstream.CALL, "forgottenforest"))) {
            List<ResourceLocation> feats = oreFeatures(biomes, excluded);
            h.assertTrue(!feats.contains(sculkOre) && !feats.contains(othersideOre),
                    "Resonant Synthesis ores must stay out of " + excluded + ": " + feats);
        }
        List<ResourceLocation> deeplandsFeats = oreFeatures(biomes, Upstream.rl(Upstream.DD, "deeplands"));
        h.assertTrue(Collections.frequency(deeplandsFeats, sculkOre) == 1,
                "duplicate otherside_sculk_ore in deeplands: " + deeplandsFeats);
        h.assertTrue(Collections.frequency(deeplandsFeats, othersideOre) == 1,
                "duplicate sculk_stone_otherside_ore in deeplands: " + deeplandsFeats);

        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        h.assertTrue(otherside != null, "otherside missing");
        ChunkGenerator gen = otherside.getChunkSource().getGenerator();
        h.assertTrue(((FeatureOrder.Access) gen).allthesculk$relaxedFeatureOrder().isEmpty(),
                "FeatureOrder relaxed cycles detected with Resonant Synthesis");

        boolean createLoaded = ModList.get().isLoaded("create");
        boolean alloyPresent = server.getRecipeManager().byKey(new ResourceLocation("resonant_synthesis", "crafting/deeper_alloy")).isPresent();
        h.assertTrue(alloyPresent == createLoaded,
                "deeper_alloy recipe present=" + alloyPresent + " expected createLoaded=" + createLoaded);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void spellbooksCompat(GameTestHelper h) {
        if (!Integrations.Entry.SPELLBOOKS.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        Registry<Structure> structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure forgottenPortal = structures.get(new ResourceLocation("darkermagic", "forgotten_portal"));
        h.assertTrue(forgottenPortal instanceof CavernJigsawStructure,
                "darkermagic:forgotten_portal should use CavernJigsawStructure, was " + forgottenPortal);
        Structure oldMageHouse = structures.get(new ResourceLocation("darkermagic", "old_mage_house"));
        h.assertTrue(oldMageHouse != null && !(oldMageHouse instanceof CavernJigsawStructure),
                "darkermagic:old_mage_house must remain non-cavern Overworld structure");
        h.assertTrue(server.getAdvancements().getAdvancement(AllTheSculk.id("compat/spellbooks_library_hint")) != null,
                "missing spellbooks_library_hint advancement");

        // All four Darkermagic summon entity types are recognized as player summons even offline/unowned.
        for (String s : List.of("summoned_warden", "summoned_shattered", "summoned_sculk_snapper", "summoned_sculk_centipede")) {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("darkermagic", s));
            h.assertTrue(type != null, "missing summon entity darkermagic:" + s);
            Entity e = type.create(h.getLevel());
            h.assertTrue(e != null && SpellbooksCompat.isPlayerSummon(e), "not recognized as summon: darkermagic:" + s);
        }

        // Summon kill vs summon-credited enemy kill vs Heart-drop prevention on SummonedWarden.
        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        BlockPos pocket = othersidePocket(otherside, 9300);
        ServerPlayer player = TestSupport.player(h, "Caster", BlockPos.ZERO);
        player.teleportTo(otherside, pocket.getX() + 0.5, pocket.getY(), pocket.getZ() + 0.5, 0, 0);
        ItemStack key = new ItemStack(ATSRegistries.HOLLOW_AGONY_KEY.get());
        int need = ((RenewalItem) key.getItem()).needed();
        RenewalItem.setCharge(key, need - 1);
        player.getInventory().setItem(2, key);

        EntityType<?> shatteredSummonType = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("darkermagic", "summoned_shattered"));
        LivingEntity summon = (LivingEntity) shatteredSummonType.create(otherside);
        h.assertTrue(summon != null, "failed to create summoned_shattered");
        try {
            Method setSummoner = summon.getClass().getMethod("setSummoner", LivingEntity.class);
            setSummoner.invoke(summon, player);
        } catch (ReflectiveOperationException ex) {
            h.fail("setSummoner reflection failed: " + ex);
            return;
        }
        summon.moveTo(pocket.getX() + 0.5, pocket.getY(), pocket.getZ() + 0.5);
        otherside.addFreshEntity(summon);

        // Killing player's own summon (or any summon) must never advance Hollow Agony Key.
        summon.hurt(player.damageSources().playerAttack(player), 1000F);
        h.assertTrue(Upstream.is(player.getInventory().getItem(2), ATSRegistries.HOLLOW_AGONY_KEY.getId()),
                "killing a summon charged Hollow Agony Key!");

        // Now recreate live owned summon and let it kill a wild Zombie: owner should get Agony Key kill credit.
        LivingEntity ally = (LivingEntity) shatteredSummonType.create(otherside);
        try {
            ally.getClass().getMethod("setSummoner", LivingEntity.class).invoke(ally, player);
        } catch (ReflectiveOperationException ex) {
            h.fail("setSummoner reflection failed: " + ex);
            return;
        }
        ally.moveTo(pocket.getX() + 0.5, pocket.getY(), pocket.getZ() + 0.5);
        otherside.addFreshEntity(ally);
        Zombie wild = EntityType.ZOMBIE.create(otherside);
        wild.moveTo(pocket.getX() + 0.5, pocket.getY(), pocket.getZ() + 0.5);
        otherside.addFreshEntity(wild);
        wild.hurt(otherside.damageSources().mobAttack(ally), 1000F);
        h.assertTrue(Upstream.is(player.getInventory().getItem(2), Boss.AGONY_SOUL.summonItem),
                "owned summon kill should credit owner's Hollow Agony Key, got " + player.getInventory().getItem(2));

        // SummonedWarden Heart drop defense check via LivingDropsEvent.
        LivingEntity summonedWarden = (LivingEntity) ForgeRegistries.ENTITY_TYPES
                .getValue(new ResourceLocation("darkermagic", "summoned_warden")).create(otherside);
        List<ItemEntity> fakeDrops = new ArrayList<>();
        fakeDrops.add(new ItemEntity(otherside, 0, 64, 0,
                new ItemStack(ForgeRegistries.ITEMS.getValue(Upstream.HEART_OF_THE_DEEP))));
        MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(summonedWarden, otherside.damageSources().generic(), fakeDrops, 0, false));
        h.assertTrue(fakeDrops.isEmpty(), "SummonedWarden must never drop Heart of the Deep");

        ally.discard();
        otherside.setChunkForced(pocket.getX() >> 4, pocket.getZ() >> 4, false);
        TestSupport.remove(player);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void cataclysmProgressionCompat(GameTestHelper h) {
        if (!Integrations.Entry.CATACLYSM_PROGRESSION.isActive()) {
            h.succeed();
            return;
        }
        RecipeManager rm = h.getLevel().getServer().getRecipeManager();
        for (String mat : List.of("cursium", "ignitium")) {
            for (String piece : List.of("boots", "chestplate", "helmet", "leggings")) {
                ResourceLocation bypass = new ResourceLocation("cataclysm", "smithing/" + mat + "_" + piece);
                h.assertTrue(rm.byKey(bypass).isEmpty(), "direct Netherite bypass still active: " + bypass);
                String upId = mat + ("ignitium".equals(mat) ? "_" + piece : piece);
                h.assertTrue(rm.byKey(new ResourceLocation("deeper_and_darker_to_cataclysm", upId)).isPresent(),
                        "missing Warden upgrade recipe: deeper_and_darker_to_cataclysm:" + upId);
            }
        }
        boolean toolsLoaded = ModList.get().isLoaded("cataclysm_tools");
        h.assertTrue(rm.byKey(new ResourceLocation("deeper_and_darker_to_cataclysm", "ignitiumaxe")).isPresent() == toolsLoaded,
                "ignitiumaxe condition mismatch for cataclysm_tools=" + toolsLoaded);
        h.assertTrue(rm.byKey(new ResourceLocation("deeper_and_darker_to_cataclysm", "ignitiumsword")).isEmpty(),
                "ignitiumsword targets absent cataclysm_tools:ignitium_sword and should be suppressed");
        if (toolsLoaded) {
            h.assertTrue(rm.byKey(new ResourceLocation("cataclysm_tools", "ignitium_axe_recipe")).isEmpty(),
                    "cataclysm_tools:ignitium_axe_recipe Netherite bypass still present");
            h.assertTrue(rm.byKey(new ResourceLocation("cataclysm_tools", "cursium_axe_recipe")).isPresent(),
                    "cataclysm_tools:cursium_axe_recipe should remain available");
        }
        boolean weaponeryLoaded = ModList.get().isLoaded("cataclysm_weaponery");
        h.assertTrue(rm.byKey(new ResourceLocation("deeper_and_darker_to_cataclysm", "altignitiumaxe")).isPresent() == weaponeryLoaded,
                "altignitiumaxe condition mismatch for cataclysm_weaponery=" + weaponeryLoaded);
        if (weaponeryLoaded) {
            h.assertTrue(rm.byKey(new ResourceLocation("cataclysm_weaponery", "ignitium_axe_recipe")).isEmpty(),
                    "cataclysm_weaponery:ignitium_axe_recipe bypass still present");
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void delightCompat(GameTestHelper h) {
        if (!Integrations.Entry.DELIGHT.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        OptionalRecipeCheck: {
            Recipe<?> marrow = server.getRecipeManager().byKey(new ResourceLocation("deeperdelight", "cutting/sculk_bone")).orElse(null);
            h.assertTrue(marrow != null, "missing deeperdelight:cutting/sculk_bone recipe");
            boolean acceptsDdBone = marrow.getIngredients().stream().anyMatch(ing -> ing.test(TestSupport.stack("deeperdarker:sculk_bone", 1)));
            boolean acceptsArdaClaws = marrow.getIngredients().stream().anyMatch(ing -> ing.test(TestSupport.stack("sculks_of_arda:warden_claws", 1)));
            h.assertTrue(acceptsDdBone && !acceptsArdaClaws,
                    "sculk_bone cutting must accept deeperdarker:sculk_bone only");
        }
        h.assertTrue(server.getAdvancements().getAdvancement(AllTheSculk.id("compat/delight_marrow_trail")) != null,
                "missing delight_marrow_trail advancement");

        LootTable villageRare = server.getLootData().getLootTable(new ResourceLocation("minecraft", "chests/rare"));
        LootParams params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        Map<String, Integer> delightCounts = new HashMap<>();
        for (int i = 0; i < 120; i++) {
            for (ItemStack st : villageRare.getRandomItems(params)) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(st.getItem());
                if (key != null && "deeperdelight".equals(key.getNamespace())) {
                    delightCounts.merge(key.toString(), st.getCount(), Integer::sum);
                }
            }
        }
        h.assertTrue(!delightCounts.isEmpty(), "expected regional Delight kitchen supplies in Call village chest rolls");
        h.assertTrue(!delightCounts.containsKey("deeperdelight:hush_stew")
                        && !delightCounts.containsKey("deeperdelight:hushed_banquet"),
                "Hushed II feasts must not spawn in ordinary kitchen supply rolls: " + delightCounts);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void soulElytraFusionCompat(GameTestHelper h) {
        if (!Integrations.Entry.SOUL_ELYTRA_FUSION.isActive()) {
            h.succeed();
            return;
        }
        RecipeManager rm = h.getLevel().getServer().getRecipeManager();
        Recipe<?> r = rm.byKey(new ResourceLocation("cataclysm", "weapon_infusion/ignitium_soul_elytra_chestplate_fusion")).orElse(null);
        h.assertTrue(r != null, "missing ignitium_soul_elytra_chestplate_fusion recipe");
        ItemStack out = r.getResultItem(h.getLevel().registryAccess());
        h.assertTrue(Upstream.is(out, new ResourceLocation("deeperenderelytra", "ignitium_soul_elytra_chestplate")),
                "unexpected fusion output: " + out);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group1")
    public static void emcGuardCompat(GameTestHelper h) {
        if (!Integrations.Entry.EMC_GUARD.isActive()) {
            h.succeed();
            return;
        }
        h.assertTrue(ProjectECompat.isProxyAvailable(), "ProjectE IEMCProxy unavailable");
        List<String> bypasses = ProjectECompat.findProtectedBypasses();
        h.assertTrue(bypasses.isEmpty(), "Protected EMC bypasses remain: " + bypasses);
        for (ResourceLocation ordinary : List.of(
                Upstream.DD_SCULK_BONE,
                Upstream.rl(Upstream.DD, "echo_log"),
                Upstream.rl(Upstream.DD, "soul_dust"),
                Upstream.rl(Upstream.DD, "resonarium"),
                Upstream.WARDEN_CARAPACE)) {
            long emc = ProjectECompat.getEmcValue(ordinary);
            h.assertTrue(emc > 0L, "ordinary D&D material lost EMC: " + ordinary + "=" + emc);
        }
        h.succeed();
    }
}
